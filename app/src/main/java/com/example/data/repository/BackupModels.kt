package com.example.data.repository

import com.example.data.local.*

data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val appSettings: AppSettingsEntity = AppSettingsEntity(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val people: List<PersonEntity> = emptyList(),
    val personTransactions: List<PersonTransactionEntity> = emptyList(),
    val shops: List<ShopEntity> = emptyList(),
    val shopPurchases: List<ShopPurchaseEntity> = emptyList(),
    val shopPurchaseItems: List<ShopPurchaseItemEntity> = emptyList(),
    val shopPayments: List<ShopPaymentEntity> = emptyList(),
    val accountTransactions: List<AccountTransactionEntity> = emptyList(),
    val incomeExpenses: List<IncomeExpenseEntity> = emptyList()
) {
    val totalTransactionsCount: Int
        get() = personTransactions.size + shopPurchases.size + shopPayments.size +
            accountTransactions.size + incomeExpenses.size
}
