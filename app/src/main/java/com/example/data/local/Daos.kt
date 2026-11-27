package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class ShopPurchaseWithItems(
    @Embedded val purchase: ShopPurchaseEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "purchaseId"
    )
    val items: List<ShopPurchaseItemEntity>
)

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY updatedAt DESC, name ASC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people ORDER BY name ASC")
    suspend fun getAllOnce(): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observeById(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getById(id: Long): PersonEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(person: PersonEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(people: List<PersonEntity>)

    @Update
    suspend fun update(person: PersonEntity)

    @Delete
    suspend fun delete(person: PersonEntity)

    @Query("UPDATE people SET balancePoisha = :balancePoisha, updatedAt = :updatedAt WHERE id = :personId")
    suspend fun updateBalance(personId: Long, balancePoisha: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM people")
    suspend fun deleteAll()
}

@Dao
interface PersonTransactionDao {
    @Query("SELECT * FROM person_transactions ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<PersonTransactionEntity>>

    @Query("SELECT * FROM person_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllOnce(): List<PersonTransactionEntity>

    @Query("SELECT * FROM person_transactions WHERE personId = :personId ORDER BY timestamp DESC, id DESC")
    fun observeByPerson(personId: Long): Flow<List<PersonTransactionEntity>>

    @Query("SELECT * FROM person_transactions WHERE id = :id")
    suspend fun getById(id: Long): PersonTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tx: PersonTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<PersonTransactionEntity>)

    @Update
    suspend fun update(tx: PersonTransactionEntity)

    @Delete
    suspend fun delete(tx: PersonTransactionEntity)

    @Query("SELECT COALESCE(SUM(direction * amountPoisha), 0) FROM person_transactions WHERE personId = :personId")
    suspend fun sumNetForPerson(personId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM person_transactions WHERE accountId = :accountId AND direction = 1")
    suspend fun sumAccountOutflow(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM person_transactions WHERE accountId = :accountId AND direction = -1")
    suspend fun sumAccountInflow(accountId: Long): Long

    @Query("SELECT COUNT(*) FROM person_transactions WHERE accountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("DELETE FROM person_transactions")
    suspend fun deleteAll()
}

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops ORDER BY updatedAt DESC, name ASC")
    fun observeAll(): Flow<List<ShopEntity>>

    @Query("SELECT * FROM shops ORDER BY name ASC")
    suspend fun getAllOnce(): List<ShopEntity>

    @Query("SELECT * FROM shops WHERE id = :id")
    fun observeById(id: Long): Flow<ShopEntity?>

    @Query("SELECT * FROM shops WHERE id = :id")
    suspend fun getById(id: Long): ShopEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shop: ShopEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(shops: List<ShopEntity>)

    @Update
    suspend fun update(shop: ShopEntity)

    @Delete
    suspend fun delete(shop: ShopEntity)

    @Query("UPDATE shops SET duePoisha = :duePoisha, updatedAt = :updatedAt WHERE id = :shopId")
    suspend fun updateDue(shopId: Long, duePoisha: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM shops")
    suspend fun deleteAll()
}

@Dao
interface ShopPurchaseDao {
    @Transaction
    @Query("SELECT * FROM shop_purchases ORDER BY timestamp DESC, id DESC")
    fun observeAllWithItems(): Flow<List<ShopPurchaseWithItems>>

    @Transaction
    @Query("SELECT * FROM shop_purchases WHERE shopId = :shopId ORDER BY timestamp DESC, id DESC")
    fun observeByShopWithItems(shopId: Long): Flow<List<ShopPurchaseWithItems>>

    @Query("SELECT * FROM shop_purchases ORDER BY timestamp DESC, id DESC")
    suspend fun getAllPurchasesOnce(): List<ShopPurchaseEntity>

    @Query("SELECT * FROM shop_purchase_items ORDER BY id ASC")
    suspend fun getAllItemsOnce(): List<ShopPurchaseItemEntity>

    @Query("SELECT * FROM shop_purchases WHERE id = :id")
    suspend fun getById(id: Long): ShopPurchaseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchase(purchase: ShopPurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchasesAll(purchases: List<ShopPurchaseEntity>)

    @Update
    suspend fun updatePurchase(purchase: ShopPurchaseEntity)

    @Delete
    suspend fun deletePurchase(purchase: ShopPurchaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ShopPurchaseItemEntity>)

    @Query("DELETE FROM shop_purchase_items WHERE purchaseId = :purchaseId")
    suspend fun deleteItemsForPurchase(purchaseId: Long)

    @Query("SELECT COALESCE(SUM(duePoisha), 0) FROM shop_purchases WHERE shopId = :shopId AND isReturn = 0")
    suspend fun sumNormalPurchaseDue(shopId: Long): Long

    @Query("SELECT COALESCE(SUM(totalPoisha - paidPoisha), 0) FROM shop_purchases WHERE shopId = :shopId AND isReturn = 1")
    suspend fun sumReturnDueCredit(shopId: Long): Long

    @Query("SELECT COALESCE(SUM(paidPoisha), 0) FROM shop_purchases WHERE accountId = :accountId AND isReturn = 0")
    suspend fun sumPaidToShopsFromAccount(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(paidPoisha), 0) FROM shop_purchases WHERE accountId = :accountId AND isReturn = 1")
    suspend fun sumRefundsFromShopsToAccount(accountId: Long): Long

    @Query("SELECT COUNT(*) FROM shop_purchases WHERE accountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("DELETE FROM shop_purchase_items")
    suspend fun deleteAllItems()

    @Query("DELETE FROM shop_purchases")
    suspend fun deleteAllPurchases()
}

@Dao
interface ShopPaymentDao {
    @Query("SELECT * FROM shop_payments ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<ShopPaymentEntity>>

    @Query("SELECT * FROM shop_payments ORDER BY timestamp DESC, id DESC")
    suspend fun getAllOnce(): List<ShopPaymentEntity>

    @Query("SELECT * FROM shop_payments WHERE shopId = :shopId ORDER BY timestamp DESC, id DESC")
    fun observeByShop(shopId: Long): Flow<List<ShopPaymentEntity>>

    @Query("SELECT * FROM shop_payments WHERE id = :id")
    suspend fun getById(id: Long): ShopPaymentEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: ShopPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<ShopPaymentEntity>)

    @Update
    suspend fun update(payment: ShopPaymentEntity)

    @Delete
    suspend fun delete(payment: ShopPaymentEntity)

    @Query("SELECT COALESCE(SUM(amountPoisha + discountPoisha), 0) FROM shop_payments WHERE shopId = :shopId")
    suspend fun sumPaymentsAndDiscountsForShop(shopId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM shop_payments WHERE accountId = :accountId AND paymentType IN ('PARTIAL_PAYMENT', 'FULL_PAYMENT')")
    suspend fun sumAccountOutflow(accountId: Long): Long

    @Query("SELECT COUNT(*) FROM shop_payments WHERE accountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("DELETE FROM shop_payments")
    suspend fun deleteAll()
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY isDefaultCash DESC, id ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY isDefaultCash DESC, id ASC")
    suspend fun getAllOnce(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observeById(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<AccountEntity>)

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("UPDATE accounts SET currentBalancePoisha = :balancePoisha, updatedAt = :updatedAt WHERE id = :accountId")
    suspend fun updateBalance(accountId: Long, balancePoisha: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface AccountTransactionDao {
    @Query("SELECT * FROM account_transactions ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM account_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAllOnce(): List<AccountTransactionEntity>

    @Query("SELECT * FROM account_transactions WHERE accountId = :accountId OR relatedAccountId = :accountId ORDER BY timestamp DESC, id DESC")
    fun observeForAccount(accountId: Long): Flow<List<AccountTransactionEntity>>

    @Query("SELECT * FROM account_transactions WHERE id = :id")
    suspend fun getById(id: Long): AccountTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tx: AccountTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<AccountTransactionEntity>)

    @Update
    suspend fun update(tx: AccountTransactionEntity)

    @Delete
    suspend fun delete(tx: AccountTransactionEntity)

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM account_transactions WHERE accountId = :accountId AND type IN ('DEPOSIT', 'ADD_MONEY')")
    suspend fun sumDepositsAndAdds(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM account_transactions WHERE accountId = :accountId AND type IN ('WITHDRAW', 'REMOVE_MONEY')")
    suspend fun sumWithdrawsAndRemoves(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM account_transactions WHERE accountId = :accountId AND type = 'TRANSFER'")
    suspend fun sumTransfersOut(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM account_transactions WHERE relatedAccountId = :accountId AND type = 'TRANSFER'")
    suspend fun sumTransfersIn(accountId: Long): Long

    @Query("SELECT COUNT(*) FROM account_transactions WHERE accountId = :accountId OR relatedAccountId = :accountId")
    suspend fun countForAccount(accountId: Long): Int

    @Query("DELETE FROM account_transactions")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isCustom ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isCustom ASC, id ASC")
    suspend fun getAllOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface IncomeExpenseDao {
    @Query("SELECT * FROM income_expenses ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<IncomeExpenseEntity>>

    @Query("SELECT * FROM income_expenses ORDER BY timestamp DESC, id DESC")
    suspend fun getAllOnce(): List<IncomeExpenseEntity>

    @Query("SELECT * FROM income_expenses WHERE id = :id")
    suspend fun getById(id: Long): IncomeExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: IncomeExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<IncomeExpenseEntity>)

    @Update
    suspend fun update(item: IncomeExpenseEntity)

    @Delete
    suspend fun delete(item: IncomeExpenseEntity)

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM income_expenses WHERE accountId = :accountId AND type = 'INCOME'")
    suspend fun sumIncomeForAccount(accountId: Long): Long

    @Query("SELECT COALESCE(SUM(amountPoisha), 0) FROM income_expenses WHERE accountId = :accountId AND type = 'EXPENSE'")
    suspend fun sumExpenseForAccount(accountId: Long): Long

    @Query("SELECT COUNT(*) FROM income_expenses WHERE accountId = :accountId")
    suspend fun countByAccount(accountId: Long): Int

    @Query("SELECT COUNT(*) FROM income_expenses WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("DELETE FROM income_expenses")
    suspend fun deleteAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observe(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("DELETE FROM app_settings")
    suspend fun deleteAll()
}
