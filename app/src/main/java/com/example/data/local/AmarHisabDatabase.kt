package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PersonEntity::class,
        PersonTransactionEntity::class,
        ShopEntity::class,
        ShopPurchaseEntity::class,
        ShopPurchaseItemEntity::class,
        ShopPaymentEntity::class,
        AccountEntity::class,
        AccountTransactionEntity::class,
        CategoryEntity::class,
        IncomeExpenseEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AmarHisabDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun personTransactionDao(): PersonTransactionDao
    abstract fun shopDao(): ShopDao
    abstract fun shopPurchaseDao(): ShopPurchaseDao
    abstract fun shopPaymentDao(): ShopPaymentDao
    abstract fun accountDao(): AccountDao
    abstract fun accountTransactionDao(): AccountTransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun incomeExpenseDao(): IncomeExpenseDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        const val DATABASE_NAME = "amar_hisab.db"

        /** Placeholder migration chain for future schema upgrades without losing user data */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for non-destructive future upgrades
            }
        }

        @Volatile
        private var INSTANCE: AmarHisabDatabase? = null

        fun getInstance(context: Context): AmarHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AmarHisabDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
