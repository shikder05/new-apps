package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.*
import com.example.util.Formatters
import com.example.util.LocaleHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class PurchaseItemDraft(
    val productName: String,
    val quantityMilli: Long,
    val unit: String,
    val unitPricePoisha: Long
) {
    val totalPricePoisha: Long
        get() = (quantityMilli * unitPricePoisha) / 1000L
}

class AmarHisabRepository(
    private val db: AmarHisabDatabase
) {
    private val personDao = db.personDao()
    private val personTxDao = db.personTransactionDao()
    private val shopDao = db.shopDao()
    private val shopPurchaseDao = db.shopPurchaseDao()
    private val shopPaymentDao = db.shopPaymentDao()
    private val accountDao = db.accountDao()
    private val accountTxDao = db.accountTransactionDao()
    private val categoryDao = db.categoryDao()
    private val incomeExpenseDao = db.incomeExpenseDao()
    private val settingsDao = db.appSettingsDao()

    // Reactive Streams
    val settingsFlow: Flow<AppSettingsEntity> = settingsDao.observe().map { it ?: AppSettingsEntity() }
    val peopleFlow: Flow<List<PersonEntity>> = personDao.observeAll()
    val personTransactionsFlow: Flow<List<PersonTransactionEntity>> = personTxDao.observeAll()
    val shopsFlow: Flow<List<ShopEntity>> = shopDao.observeAll()
    val shopPurchasesWithItemsFlow: Flow<List<ShopPurchaseWithItems>> = shopPurchaseDao.observeAllWithItems()
    val shopPaymentsFlow: Flow<List<ShopPaymentEntity>> = shopPaymentDao.observeAll()
    val accountsFlow: Flow<List<AccountEntity>> = accountDao.observeAll()
    val accountTransactionsFlow: Flow<List<AccountTransactionEntity>> = accountTxDao.observeAll()
    val categoriesFlow: Flow<List<CategoryEntity>> = categoryDao.observeAll()
    val incomeExpensesFlow: Flow<List<IncomeExpenseEntity>> = incomeExpenseDao.observeAll()

    fun observePerson(personId: Long): Flow<PersonEntity?> = personDao.observeById(personId)
    fun observePersonTransactions(personId: Long): Flow<List<PersonTransactionEntity>> =
        personTxDao.observeByPerson(personId)

    fun observeShop(shopId: Long): Flow<ShopEntity?> = shopDao.observeById(shopId)
    fun observeShopPurchases(shopId: Long): Flow<List<ShopPurchaseWithItems>> =
        shopPurchaseDao.observeByShopWithItems(shopId)
    fun observeShopPayments(shopId: Long): Flow<List<ShopPaymentEntity>> =
        shopPaymentDao.observeByShop(shopId)

    fun observeAccount(accountId: Long): Flow<AccountEntity?> = accountDao.observeById(accountId)
    fun observeAccountTransactions(accountId: Long): Flow<List<AccountTransactionEntity>> =
        accountTxDao.observeForAccount(accountId)

    suspend fun ensureSeeded() {
        db.withTransaction {
            if (settingsDao.getOnce() == null) {
                settingsDao.upsert(
                    AppSettingsEntity(
                        id = 1,
                        language = "bn",
                        hasSelectedLanguage = false,
                        darkMode = "SYSTEM"
                    )
                )
            }
            if (categoryDao.count() == 0) {
                val defaults = listOf(
                    // Income
                    CategoryEntity(code = "SALARY", type = "INCOME", iconName = "payments"),
                    CategoryEntity(code = "BUSINESS", type = "INCOME", iconName = "storefront"),
                    CategoryEntity(code = "PERSONAL", type = "INCOME", iconName = "person"),
                    CategoryEntity(code = "RECEIVED_MONEY", type = "INCOME", iconName = "call_received"),
                    CategoryEntity(code = "OTHER_INCOME", type = "INCOME", iconName = "add_circle"),
                    // Expense
                    CategoryEntity(code = "FOOD", type = "EXPENSE", iconName = "restaurant"),
                    CategoryEntity(code = "SHOPPING", type = "EXPENSE", iconName = "shopping_bag"),
                    CategoryEntity(code = "TRANSPORT", type = "EXPENSE", iconName = "directions_bus"),
                    CategoryEntity(code = "RENT", type = "EXPENSE", iconName = "home"),
                    CategoryEntity(code = "ELECTRICITY", type = "EXPENSE", iconName = "bolt"),
                    CategoryEntity(code = "INTERNET", type = "EXPENSE", iconName = "wifi"),
                    CategoryEntity(code = "MEDICAL", type = "EXPENSE", iconName = "medical_services"),
                    CategoryEntity(code = "FAMILY", type = "EXPENSE", iconName = "family_restroom"),
                    CategoryEntity(code = "EDUCATION", type = "EXPENSE", iconName = "school"),
                    CategoryEntity(code = "ENTERTAINMENT", type = "EXPENSE", iconName = "movie"),
                    CategoryEntity(code = "OTHER_EXPENSE", type = "EXPENSE", iconName = "more_horiz")
                )
                categoryDao.insertAll(defaults)
            }
            if (accountDao.count() == 0) {
                accountDao.insert(
                    AccountEntity(
                        name = LocaleHelper.DEFAULT_CASH_SENTINEL,
                        type = "CASH",
                        providerName = "",
                        openingBalancePoisha = 0L,
                        currentBalancePoisha = 0L,
                        isDefaultCash = true
                    )
                )
            }
        }
    }

    // Settings
    suspend fun updateLanguage(language: String, markSelected: Boolean = true) {
        db.withTransaction {
            val current = settingsDao.getOnce() ?: AppSettingsEntity()
            settingsDao.upsert(
                current.copy(
                    language = language,
                    hasSelectedLanguage = markSelected || current.hasSelectedLanguage,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun updateDarkMode(darkMode: String) {
        db.withTransaction {
            val current = settingsDao.getOnce() ?: AppSettingsEntity()
            settingsDao.upsert(current.copy(darkMode = darkMode, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun setPin(pin: String) {
        db.withTransaction {
            val current = settingsDao.getOnce() ?: AppSettingsEntity()
            settingsDao.upsert(
                current.copy(
                    pinEnabled = true,
                    pinHash = Formatters.hashPin(pin),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun disablePin() {
        db.withTransaction {
            val current = settingsDao.getOnce() ?: AppSettingsEntity()
            settingsDao.upsert(
                current.copy(
                    pinEnabled = false,
                    pinHash = "",
                    biometricEnabled = false,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        db.withTransaction {
            val current = settingsDao.getOnce() ?: AppSettingsEntity()
            settingsDao.upsert(
                current.copy(
                    biometricEnabled = enabled,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    // Recalculation Helpers (MUST be called inside db.withTransaction)
    private suspend fun recalculateAccountBalance(accountId: Long?) {
        if (accountId == null) return
        val account = accountDao.getById(accountId) ?: return
        val deposits = accountTxDao.sumDepositsAndAdds(accountId)
        val withdraws = accountTxDao.sumWithdrawsAndRemoves(accountId)
        val transfersOut = accountTxDao.sumTransfersOut(accountId)
        val transfersIn = accountTxDao.sumTransfersIn(accountId)
        val income = incomeExpenseDao.sumIncomeForAccount(accountId)
        val expense = incomeExpenseDao.sumExpenseForAccount(accountId)
        val personOut = personTxDao.sumAccountOutflow(accountId)
        val personIn = personTxDao.sumAccountInflow(accountId)
        val shopPaid = shopPurchaseDao.sumPaidToShopsFromAccount(accountId)
        val shopReturnRefund = shopPurchaseDao.sumRefundsFromShopsToAccount(accountId)
        val shopPay = shopPaymentDao.sumAccountOutflow(accountId)

        val computed = account.openingBalancePoisha +
            deposits - withdraws - transfersOut + transfersIn +
            income - expense - personOut + personIn - shopPaid + shopReturnRefund - shopPay

        accountDao.updateBalance(accountId, computed)
    }

    private suspend fun recalculatePersonBalance(personId: Long) {
        val net = personTxDao.sumNetForPerson(personId)
        personDao.updateBalance(personId, net)
    }

    private suspend fun recalculateShopDue(shopId: Long) {
        val normalDue = shopPurchaseDao.sumNormalPurchaseDue(shopId)
        val returnCredit = shopPurchaseDao.sumReturnDueCredit(shopId)
        val paidOrDiscount = shopPaymentDao.sumPaymentsAndDiscountsForShop(shopId)
        val computed = normalDue - returnCredit - paidOrDiscount
        shopDao.updateDue(shopId, computed)
    }

    // People CRUD & Transactions
    suspend fun savePerson(person: PersonEntity): Long {
        return db.withTransaction {
            if (person.id == 0L) {
                personDao.insert(person)
            } else {
                val existing = personDao.getById(person.id)
                personDao.update(
                    person.copy(
                        balancePoisha = existing?.balancePoisha ?: person.balancePoisha,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                person.id
            }
        }
    }

    suspend fun deletePerson(person: PersonEntity) {
        db.withTransaction {
            val txs = personTxDao.getAllOnce().filter { it.personId == person.id }
            val affectedAccounts = txs.mapNotNull { it.accountId }.distinct()
            personDao.delete(person)
            affectedAccounts.forEach { recalculateAccountBalance(it) }
        }
    }

    suspend fun savePersonTransaction(tx: PersonTransactionEntity): Long {
        return db.withTransaction {
            val affectedAccounts = mutableSetOf<Long>()
            tx.accountId?.let { affectedAccounts.add(it) }

            val id = if (tx.id == 0L) {
                personTxDao.insert(tx)
            } else {
                val old = personTxDao.getById(tx.id)
                old?.accountId?.let { affectedAccounts.add(it) }
                personTxDao.update(tx)
                if (old != null && old.personId != tx.personId) {
                    recalculatePersonBalance(old.personId)
                }
                tx.id
            }

            recalculatePersonBalance(tx.personId)
            affectedAccounts.forEach { recalculateAccountBalance(it) }
            id
        }
    }

    suspend fun deletePersonTransaction(tx: PersonTransactionEntity) {
        db.withTransaction {
            personTxDao.delete(tx)
            recalculatePersonBalance(tx.personId)
            recalculateAccountBalance(tx.accountId)
        }
    }

    // Shop CRUD, Purchases & Payments
    suspend fun saveShop(shop: ShopEntity): Long {
        return db.withTransaction {
            if (shop.id == 0L) {
                shopDao.insert(shop)
            } else {
                val existing = shopDao.getById(shop.id)
                shopDao.update(
                    shop.copy(
                        duePoisha = existing?.duePoisha ?: shop.duePoisha,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                shop.id
            }
        }
    }

    suspend fun deleteShop(shop: ShopEntity) {
        db.withTransaction {
            val purchases = shopPurchaseDao.getAllPurchasesOnce().filter { it.shopId == shop.id }
            val payments = shopPaymentDao.getAllOnce().filter { it.shopId == shop.id }
            val affectedAccounts = (purchases.mapNotNull { it.accountId } + payments.mapNotNull { it.accountId }).distinct()
            shopDao.delete(shop)
            affectedAccounts.forEach { recalculateAccountBalance(it) }
        }
    }

    suspend fun saveShopPurchase(
        purchaseId: Long = 0L,
        transactionUid: String = UUID.randomUUID().toString(),
        shopId: Long,
        items: List<PurchaseItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        accountId: Long?,
        isReturn: Boolean,
        description: String,
        timestamp: Long
    ): Long {
        return db.withTransaction {
            val subtotal = items.sumOf { it.totalPricePoisha }
            val netTotal = (subtotal - discountPoisha).coerceAtLeast(0L)
            val effectivePaid = paidPoisha.coerceIn(0L, netTotal)
            val remainingDue = netTotal - effectivePaid
            val effectiveAccountId = if (effectivePaid > 0L) accountId else null

            val affectedAccounts = mutableSetOf<Long>()
            effectiveAccountId?.let { affectedAccounts.add(it) }

            val savedId = if (purchaseId == 0L) {
                val newId = shopPurchaseDao.insertPurchase(
                    ShopPurchaseEntity(
                        transactionUid = transactionUid,
                        shopId = shopId,
                        subtotalPoisha = subtotal,
                        discountPoisha = discountPoisha,
                        totalPoisha = netTotal,
                        paidPoisha = effectivePaid,
                        duePoisha = remainingDue,
                        accountId = effectiveAccountId,
                        isReturn = isReturn,
                        description = description,
                        timestamp = timestamp
                    )
                )
                shopPurchaseDao.insertItems(
                    items.map {
                        ShopPurchaseItemEntity(
                            purchaseId = newId,
                            productName = it.productName.trim(),
                            quantityMilli = it.quantityMilli,
                            unit = it.unit,
                            unitPricePoisha = it.unitPricePoisha,
                            totalPricePoisha = it.totalPricePoisha
                        )
                    }
                )
                newId
            } else {
                val old = shopPurchaseDao.getById(purchaseId)
                old?.accountId?.let { affectedAccounts.add(it) }
                shopPurchaseDao.updatePurchase(
                    ShopPurchaseEntity(
                        id = purchaseId,
                        transactionUid = old?.transactionUid ?: transactionUid,
                        shopId = shopId,
                        subtotalPoisha = subtotal,
                        discountPoisha = discountPoisha,
                        totalPoisha = netTotal,
                        paidPoisha = effectivePaid,
                        duePoisha = remainingDue,
                        accountId = effectiveAccountId,
                        isReturn = isReturn,
                        description = description,
                        timestamp = timestamp,
                        createdAt = old?.createdAt ?: System.currentTimeMillis()
                    )
                )
                shopPurchaseDao.deleteItemsForPurchase(purchaseId)
                shopPurchaseDao.insertItems(
                    items.map {
                        ShopPurchaseItemEntity(
                            purchaseId = purchaseId,
                            productName = it.productName.trim(),
                            quantityMilli = it.quantityMilli,
                            unit = it.unit,
                            unitPricePoisha = it.unitPricePoisha,
                            totalPricePoisha = it.totalPricePoisha
                        )
                    }
                )
                if (old != null && old.shopId != shopId) {
                    recalculateShopDue(old.shopId)
                }
                purchaseId
            }

            recalculateShopDue(shopId)
            affectedAccounts.forEach { recalculateAccountBalance(it) }
            savedId
        }
    }

    suspend fun deleteShopPurchase(purchase: ShopPurchaseEntity) {
        db.withTransaction {
            shopPurchaseDao.deletePurchase(purchase)
            recalculateShopDue(purchase.shopId)
            recalculateAccountBalance(purchase.accountId)
        }
    }

    suspend fun saveShopPayment(payment: ShopPaymentEntity): Long {
        return db.withTransaction {
            val affectedAccounts = mutableSetOf<Long>()
            payment.accountId?.let { affectedAccounts.add(it) }

            val id = if (payment.id == 0L) {
                shopPaymentDao.insert(payment)
            } else {
                val old = shopPaymentDao.getById(payment.id)
                old?.accountId?.let { affectedAccounts.add(it) }
                shopPaymentDao.update(payment)
                if (old != null && old.shopId != payment.shopId) {
                    recalculateShopDue(old.shopId)
                }
                payment.id
            }

            recalculateShopDue(payment.shopId)
            affectedAccounts.forEach { recalculateAccountBalance(it) }
            id
        }
    }

    suspend fun deleteShopPayment(payment: ShopPaymentEntity) {
        db.withTransaction {
            shopPaymentDao.delete(payment)
            recalculateShopDue(payment.shopId)
            recalculateAccountBalance(payment.accountId)
        }
    }

    // Accounts & Account Transactions
    suspend fun saveAccount(account: AccountEntity): Long {
        return db.withTransaction {
            if (account.id == 0L) {
                accountDao.insert(account.copy(currentBalancePoisha = account.openingBalancePoisha))
            } else {
                accountDao.update(account.copy(updatedAt = System.currentTimeMillis()))
                recalculateAccountBalance(account.id)
                account.id
            }
        }
    }

    suspend fun deleteAccount(account: AccountEntity): Boolean {
        return db.withTransaction {
            val usageCount = accountTxDao.countForAccount(account.id) +
                incomeExpenseDao.countByAccount(account.id) +
                personTxDao.countByAccount(account.id) +
                shopPurchaseDao.countByAccount(account.id) +
                shopPaymentDao.countByAccount(account.id)
            if (usageCount > 0 || account.isDefaultCash) {
                false
            } else {
                accountDao.delete(account)
                true
            }
        }
    }

    suspend fun saveAccountTransaction(tx: AccountTransactionEntity): Long {
        return db.withTransaction {
            val affectedAccounts = mutableSetOf(tx.accountId)
            tx.relatedAccountId?.let { affectedAccounts.add(it) }

            val id = if (tx.id == 0L) {
                accountTxDao.insert(tx)
            } else {
                val old = accountTxDao.getById(tx.id)
                old?.let {
                    affectedAccounts.add(it.accountId)
                    it.relatedAccountId?.let { rel -> affectedAccounts.add(rel) }
                }
                accountTxDao.update(tx)
                tx.id
            }
            affectedAccounts.forEach { recalculateAccountBalance(it) }
            id
        }
    }

    suspend fun deleteAccountTransaction(tx: AccountTransactionEntity) {
        db.withTransaction {
            accountTxDao.delete(tx)
            recalculateAccountBalance(tx.accountId)
            recalculateAccountBalance(tx.relatedAccountId)
        }
    }

    // Categories & Income/Expense
    suspend fun addCustomCategory(name: String, type: String): Long {
        return db.withTransaction {
            val clean = name.trim()
            val code = "CUSTOM_${UUID.randomUUID().toString().take(8)}"
            categoryDao.insert(
                CategoryEntity(
                    code = code,
                    customName = clean,
                    type = type,
                    iconName = if (type == "INCOME") "add_circle" else "category",
                    isCustom = true
                )
            )
        }
    }

    suspend fun saveIncomeExpense(item: IncomeExpenseEntity): Long {
        return db.withTransaction {
            val affectedAccounts = mutableSetOf(item.accountId)
            val id = if (item.id == 0L) {
                incomeExpenseDao.insert(item)
            } else {
                val old = incomeExpenseDao.getById(item.id)
                old?.let { affectedAccounts.add(it.accountId) }
                incomeExpenseDao.update(item)
                item.id
            }
            affectedAccounts.forEach { recalculateAccountBalance(it) }
            id
        }
    }

    suspend fun deleteIncomeExpense(item: IncomeExpenseEntity) {
        db.withTransaction {
            incomeExpenseDao.delete(item)
            recalculateAccountBalance(item.accountId)
        }
    }

    // Backup & Restore Snapshots
    suspend fun createBackupSnapshot(): BackupPayload {
        return db.withTransaction {
            BackupPayload(
                schemaVersion = 1,
                exportedAt = System.currentTimeMillis(),
                appSettings = settingsDao.getOnce() ?: AppSettingsEntity(),
                accounts = accountDao.getAllOnce(),
                categories = categoryDao.getAllOnce(),
                people = personDao.getAllOnce(),
                personTransactions = personTxDao.getAllOnce(),
                shops = shopDao.getAllOnce(),
                shopPurchases = shopPurchaseDao.getAllPurchasesOnce(),
                shopPurchaseItems = shopPurchaseDao.getAllItemsOnce(),
                shopPayments = shopPaymentDao.getAllOnce(),
                accountTransactions = accountTxDao.getAllOnce(),
                incomeExpenses = incomeExpenseDao.getAllOnce()
            )
        }
    }

    suspend fun restoreFromBackup(payload: BackupPayload) {
        db.withTransaction {
            // Delete in child-to-parent order
            shopPurchaseDao.deleteAllItems()
            shopPurchaseDao.deleteAllPurchases()
            shopPaymentDao.deleteAll()
            personTxDao.deleteAll()
            accountTxDao.deleteAll()
            incomeExpenseDao.deleteAll()
            peopleDaoDeleteAll()
            shopDao.deleteAll()
            accountDao.deleteAll()
            categoryDao.deleteAll()
            settingsDao.deleteAll()

            // Insert in parent-to-child order
            settingsDao.upsert(payload.appSettings.copy(id = 1))
            if (payload.categories.isNotEmpty()) categoryDao.insertAll(payload.categories)
            if (payload.accounts.isNotEmpty()) accountDao.insertAll(payload.accounts)
            if (payload.people.isNotEmpty()) personDao.insertAll(payload.people)
            if (payload.shops.isNotEmpty()) shopDao.insertAll(payload.shops)
            if (payload.personTransactions.isNotEmpty()) personTxDao.insertAll(payload.personTransactions)
            if (payload.shopPurchases.isNotEmpty()) shopPurchaseDao.insertPurchasesAll(payload.shopPurchases)
            if (payload.shopPurchaseItems.isNotEmpty()) shopPurchaseDao.insertItems(payload.shopPurchaseItems)
            if (payload.shopPayments.isNotEmpty()) shopPaymentDao.insertAll(payload.shopPayments)
            if (payload.accountTransactions.isNotEmpty()) accountTxDao.insertAll(payload.accountTransactions)
            if (payload.incomeExpenses.isNotEmpty()) incomeExpenseDao.insertAll(payload.incomeExpenses)

            // Guarantee defaults exist if backup was minimal
            ensureSeeded()

            // Recalculate all balances deterministically
            accountDao.getAllOnce().forEach { recalculateAccountBalance(it.id) }
            personDao.getAllOnce().forEach { recalculatePersonBalance(it.id) }
            shopDao.getAllOnce().forEach { recalculateShopDue(it.id) }
        }
    }

    private suspend fun peopleDaoDeleteAll() {
        personDao.deleteAll()
    }
}
