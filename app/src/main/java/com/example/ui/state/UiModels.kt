package com.example.ui.state

import com.example.data.local.*

enum class DateFilterPreset {
    TODAY, THIS_WEEK, THIS_MONTH, THIS_YEAR, CUSTOM
}

enum class ReportType {
    SUMMARY, PEOPLE, SHOP, ACCOUNT, INCOME, EXPENSE, RECEIVABLE, PAYABLE
}

enum class LedgerKind {
    INCOME, EXPENSE, PEOPLE, SHOP_PURCHASE, SHOP_PAYMENT, ACCOUNT_TX
}

data class UnifiedLedgerItem(
    val uid: String,
    val kind: LedgerKind,
    val timestamp: Long,
    val title: String,
    val subtitle: String,
    val amountPoisha: Long,
    val isPositiveEffect: Boolean?, // true = green +, false = red -, null = neutral transfer
    val accountName: String = ""
)

data class AccountTypeSlice(
    val typeCode: String,
    val totalPoisha: Long
)

data class ChartPeriodBar(
    val label: String,
    val incomePoisha: Long,
    val expensePoisha: Long
)

data class DashboardSummary(
    val totalCashPoisha: Long = 0L,
    val totalBankPoisha: Long = 0L,
    val totalBkashPoisha: Long = 0L,
    val totalNagadPoisha: Long = 0L,
    val totalOtherAccountsPoisha: Long = 0L,
    val totalReceivablePoisha: Long = 0L,
    val totalPayablePoisha: Long = 0L,
    val totalShopDuePoisha: Long = 0L,
    val todayIncomePoisha: Long = 0L,
    val todayExpensePoisha: Long = 0L,
    val monthlyIncomePoisha: Long = 0L,
    val monthlyExpensePoisha: Long = 0L,
    val filteredIncomePoisha: Long = 0L,
    val filteredExpensePoisha: Long = 0L,
    val totalAssetsPoisha: Long = 0L,
    val totalLiabilitiesPoisha: Long = 0L,
    val accountSlices: List<AccountTypeSlice> = emptyList(),
    val incomeExpenseBars: List<ChartPeriodBar> = emptyList()
)

data class MainAppState(
    val isInitialized: Boolean = false,
    val settings: AppSettingsEntity = AppSettingsEntity(),
    val isUnlocked: Boolean = false,
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val people: List<PersonEntity> = emptyList(),
    val personTransactions: List<PersonTransactionEntity> = emptyList(),
    val shops: List<ShopEntity> = emptyList(),
    val shopPurchases: List<ShopPurchaseWithItems> = emptyList(),
    val shopPayments: List<ShopPaymentEntity> = emptyList(),
    val accountTransactions: List<AccountTransactionEntity> = emptyList(),
    val incomeExpenses: List<IncomeExpenseEntity> = emptyList(),
    val dashboardFilter: DateFilterPreset = DateFilterPreset.THIS_MONTH,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

sealed interface UiFeedback {
    data class Success(val messageResId: Int) : UiFeedback
    data class Error(val messageResId: Int) : UiFeedback
}
