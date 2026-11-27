package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "people",
    indices = [Index("name")]
)
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mobile: String = "",
    val address: String = "",
    val notes: String = "",
    /** Positive = Receivable from person; Negative = Payable to person (in poisha) */
    val balancePoisha: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "person_transactions",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["transactionUid"], unique = true),
        Index("personId"),
        Index("accountId"),
        Index("timestamp")
    ]
)
data class PersonTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionUid: String = UUID.randomUUID().toString(),
    val personId: Long,
    /** MONEY_GIVEN, MONEY_RECEIVED, LENT_MONEY, BORROWED_MONEY, PARTIAL_PAYMENT, FULL_PAYMENT, ADJUSTMENT */
    val type: String,
    /** +1 increases receivable / reduces payable (money out); -1 reduces receivable / increases payable (money in) */
    val direction: Int,
    val amountPoisha: Long,
    val accountId: Long? = null,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shops",
    indices = [Index("name")]
)
data class ShopEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val mobile: String = "",
    val notes: String = "",
    /** Positive = outstanding due owed to this shop (in poisha) */
    val duePoisha: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shop_purchases",
    foreignKeys = [
        ForeignKey(
            entity = ShopEntity::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["transactionUid"], unique = true),
        Index("shopId"),
        Index("accountId"),
        Index("timestamp")
    ]
)
data class ShopPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionUid: String = UUID.randomUUID().toString(),
    val shopId: Long,
    val subtotalPoisha: Long,
    val discountPoisha: Long = 0,
    val totalPoisha: Long,
    val paidPoisha: Long = 0,
    val duePoisha: Long,
    val accountId: Long? = null,
    val isReturn: Boolean = false,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "shop_purchase_items",
    foreignKeys = [
        ForeignKey(
            entity = ShopPurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("purchaseId"),
        Index("productName")
    ]
)
data class ShopPurchaseItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val purchaseId: Long,
    val productName: String,
    /** Quantity scaled by 1000 (e.g., 1.5 kg = 1500) */
    val quantityMilli: Long,
    val unit: String,
    val unitPricePoisha: Long,
    val totalPricePoisha: Long
)

@Entity(
    tableName = "shop_payments",
    foreignKeys = [
        ForeignKey(
            entity = ShopEntity::class,
            parentColumns = ["id"],
            childColumns = ["shopId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["transactionUid"], unique = true),
        Index("shopId"),
        Index("accountId"),
        Index("timestamp")
    ]
)
data class ShopPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionUid: String = UUID.randomUUID().toString(),
    val shopId: Long,
    /** PARTIAL_PAYMENT, FULL_PAYMENT, DISCOUNT, RETURN_ADJUSTMENT */
    val paymentType: String,
    val amountPoisha: Long,
    val discountPoisha: Long = 0,
    val accountId: Long? = null,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "accounts",
    indices = [Index("type")]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** CASH, BANK, BKASH, NAGAD, ROCKET, OTHER */
    val type: String,
    val providerName: String = "",
    val accountNumber: String = "",
    val openingBalancePoisha: Long = 0,
    val currentBalancePoisha: Long = 0,
    val isDefaultCash: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "account_transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["relatedAccountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["transactionUid"], unique = true),
        Index("accountId"),
        Index("relatedAccountId"),
        Index("timestamp")
    ]
)
data class AccountTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionUid: String = UUID.randomUUID().toString(),
    val accountId: Long,
    val relatedAccountId: Long? = null,
    /** DEPOSIT, WITHDRAW, TRANSFER, ADD_MONEY, REMOVE_MONEY */
    val type: String,
    val amountPoisha: Long,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["code", "type"], unique = true),
        Index("type")
    ]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val customName: String = "",
    /** INCOME or EXPENSE */
    val type: String,
    val iconName: String = "category",
    val isCustom: Boolean = false
)

@Entity(
    tableName = "income_expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["transactionUid"], unique = true),
        Index("categoryId"),
        Index("accountId"),
        Index("type"),
        Index("timestamp")
    ]
)
data class IncomeExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionUid: String = UUID.randomUUID().toString(),
    /** INCOME or EXPENSE */
    val type: String,
    val categoryId: Long,
    val accountId: Long,
    val amountPoisha: Long,
    val description: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val language: String = "bn",
    val hasSelectedLanguage: Boolean = false,
    /** SYSTEM, LIGHT, DARK */
    val darkMode: String = "SYSTEM",
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
