package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.*
import com.example.data.repository.AmarHisabRepository
import com.example.data.repository.BackupPayload
import com.example.data.repository.PurchaseItemDraft
import com.example.ui.state.*
import com.example.util.Formatters
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AmarHisabViewModel(
    private val repository: AmarHisabRepository
) : ViewModel() {

    private val _dashboardFilter = MutableStateFlow(DateFilterPreset.THIS_MONTH)
    private val _customRange = MutableStateFlow<Pair<Long?, Long?>>(null to null)
    private val _isUnlocked = MutableStateFlow(false)
    private val _isInitialized = MutableStateFlow(false)

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 16)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isInitialized.value = true
        }
    }

    private val coreDataFlow = combine(
        repository.settingsFlow,
        repository.accountsFlow,
        repository.categoriesFlow,
        repository.peopleFlow,
        repository.personTransactionsFlow
    ) { settings, accounts, categories, people, personTxs ->
        CoreSlice(settings, accounts, categories, people, personTxs)
    }

    private val shopDataFlow = combine(
        repository.shopsFlow,
        repository.shopPurchasesWithItemsFlow,
        repository.shopPaymentsFlow,
        repository.accountTransactionsFlow,
        repository.incomeExpensesFlow
    ) { shops, purchases, payments, accountTxs, incomeExpenses ->
        ShopAndTxSlice(shops, purchases, payments, accountTxs, incomeExpenses)
    }

    val appState: StateFlow<MainAppState> = combine(
        coreDataFlow,
        shopDataFlow,
        _dashboardFilter,
        _customRange,
        combine(_isUnlocked, _isInitialized) { unlocked, initialized -> unlocked to initialized }
    ) { core, shopTx, filter, customRange, lockInit ->
        val (unlocked, initialized) = lockInit
        val needsLock = core.settings.pinEnabled || core.settings.biometricEnabled
        MainAppState(
            isInitialized = initialized,
            settings = core.settings,
            isUnlocked = if (!needsLock) true else unlocked,
            accounts = core.accounts,
            categories = core.categories,
            people = core.people,
            personTransactions = core.personTxs,
            shops = shopTx.shops,
            shopPurchases = shopTx.purchases,
            shopPayments = shopTx.payments,
            accountTransactions = shopTx.accountTxs,
            incomeExpenses = shopTx.incomeExpenses,
            dashboardFilter = filter,
            customStartMillis = customRange.first,
            customEndMillis = customRange.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainAppState()
    )

    fun observePerson(personId: Long): Flow<PersonEntity?> = repository.observePerson(personId)
    fun observePersonTransactions(personId: Long): Flow<List<PersonTransactionEntity>> =
        repository.observePersonTransactions(personId)

    fun observeShop(shopId: Long): Flow<ShopEntity?> = repository.observeShop(shopId)
    fun observeShopPurchases(shopId: Long): Flow<List<ShopPurchaseWithItems>> =
        repository.observeShopPurchases(shopId)
    fun observeShopPayments(shopId: Long): Flow<List<ShopPaymentEntity>> =
        repository.observeShopPayments(shopId)

    fun observeAccount(accountId: Long): Flow<AccountEntity?> = repository.observeAccount(accountId)
    fun observeAccountTransactions(accountId: Long): Flow<List<AccountTransactionEntity>> =
        repository.observeAccountTransactions(accountId)

    fun setDashboardFilter(preset: DateFilterPreset, start: Long? = null, end: Long? = null) {
        _dashboardFilter.value = preset
        if (preset == DateFilterPreset.CUSTOM) {
            _customRange.value = start to end
        }
    }

    fun unlockWithPin(pin: String): Boolean {
        val currentHash = appState.value.settings.pinHash
        val ok = Formatters.hashPin(pin) == currentHash
        if (ok) {
            _isUnlocked.value = true
        }
        return ok
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun selectLanguage(language: String, markSelected: Boolean = true) {
        viewModelScope.launch {
            repository.updateLanguage(language, markSelected)
        }
    }

    fun updateDarkMode(mode: String) {
        viewModelScope.launch {
            repository.updateDarkMode(mode)
        }
    }

    fun setAppPin(pin: String) {
        viewModelScope.launch {
            repository.setPin(pin)
            _isUnlocked.value = true
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_saved_successfully))
        }
    }

    fun disableAppPin() {
        viewModelScope.launch {
            repository.disablePin()
            _isUnlocked.value = true
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_updated_successfully))
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_updated_successfully))
        }
    }

    // People
    fun savePerson(person: PersonEntity) {
        viewModelScope.launch {
            val isEdit = person.id != 0L
            repository.savePerson(person)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deletePerson(person: PersonEntity) {
        viewModelScope.launch {
            repository.deletePerson(person)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    fun savePersonTransaction(tx: PersonTransactionEntity) {
        viewModelScope.launch {
            val isEdit = tx.id != 0L
            repository.savePersonTransaction(tx)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deletePersonTransaction(tx: PersonTransactionEntity) {
        viewModelScope.launch {
            repository.deletePersonTransaction(tx)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    // Shops
    fun saveShop(shop: ShopEntity) {
        viewModelScope.launch {
            val isEdit = shop.id != 0L
            repository.saveShop(shop)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deleteShop(shop: ShopEntity) {
        viewModelScope.launch {
            repository.deleteShop(shop)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    fun saveShopPurchase(
        purchaseId: Long = 0L,
        shopId: Long,
        items: List<PurchaseItemDraft>,
        discountPoisha: Long,
        paidPoisha: Long,
        accountId: Long?,
        isReturn: Boolean,
        description: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            repository.saveShopPurchase(
                purchaseId = purchaseId,
                shopId = shopId,
                items = items,
                discountPoisha = discountPoisha,
                paidPoisha = paidPoisha,
                accountId = accountId,
                isReturn = isReturn,
                description = description,
                timestamp = timestamp
            )
            _feedback.tryEmit(
                UiFeedback.Success(
                    if (purchaseId != 0L) R.string.msg_updated_successfully else R.string.msg_saved_successfully
                )
            )
        }
    }

    fun deleteShopPurchase(purchase: ShopPurchaseEntity) {
        viewModelScope.launch {
            repository.deleteShopPurchase(purchase)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    fun saveShopPayment(payment: ShopPaymentEntity) {
        viewModelScope.launch {
            val isEdit = payment.id != 0L
            repository.saveShopPayment(payment)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deleteShopPayment(payment: ShopPaymentEntity) {
        viewModelScope.launch {
            repository.deleteShopPayment(payment)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    // Accounts
    fun saveAccount(account: AccountEntity) {
        viewModelScope.launch {
            val isEdit = account.id != 0L
            repository.saveAccount(account)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            val deleted = repository.deleteAccount(account)
            if (deleted) {
                _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
            } else {
                _feedback.tryEmit(UiFeedback.Error(R.string.err_account_has_tx))
            }
        }
    }

    fun saveAccountTransaction(tx: AccountTransactionEntity) {
        viewModelScope.launch {
            val isEdit = tx.id != 0L
            repository.saveAccountTransaction(tx)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deleteAccountTransaction(tx: AccountTransactionEntity) {
        viewModelScope.launch {
            repository.deleteAccountTransaction(tx)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    // Categories & Income/Expense
    fun addCustomCategory(name: String, type: String) {
        viewModelScope.launch {
            repository.addCustomCategory(name, type)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_saved_successfully))
        }
    }

    fun saveIncomeExpense(item: IncomeExpenseEntity) {
        viewModelScope.launch {
            val isEdit = item.id != 0L
            repository.saveIncomeExpense(item)
            _feedback.tryEmit(UiFeedback.Success(if (isEdit) R.string.msg_updated_successfully else R.string.msg_saved_successfully))
        }
    }

    fun deleteIncomeExpense(item: IncomeExpenseEntity) {
        viewModelScope.launch {
            repository.deleteIncomeExpense(item)
            _feedback.tryEmit(UiFeedback.Success(R.string.msg_deleted_successfully))
        }
    }

    // Backup & Restore
    suspend fun createBackupSnapshot(): BackupPayload = repository.createBackupSnapshot()

    fun restoreBackup(payload: BackupPayload) {
        viewModelScope.launch {
            repository.restoreFromBackup(payload)
            _feedback.tryEmit(UiFeedback.Success(R.string.restore_success))
        }
    }

    fun emitSuccess(resId: Int) {
        _feedback.tryEmit(UiFeedback.Success(resId))
    }

    fun emitError(resId: Int) {
        _feedback.tryEmit(UiFeedback.Error(resId))
    }

    private data class CoreSlice(
        val settings: AppSettingsEntity,
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val people: List<PersonEntity>,
        val personTxs: List<PersonTransactionEntity>
    )

    private data class ShopAndTxSlice(
        val shops: List<ShopEntity>,
        val purchases: List<ShopPurchaseWithItems>,
        val payments: List<ShopPaymentEntity>,
        val accountTxs: List<AccountTransactionEntity>,
        val incomeExpenses: List<IncomeExpenseEntity>
    )

    class Factory(private val repository: AmarHisabRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AmarHisabViewModel(repository) as T
        }
    }
}
