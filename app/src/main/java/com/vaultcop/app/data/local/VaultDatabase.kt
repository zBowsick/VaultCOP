package com.vaultcop.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.vaultcop.app.data.local.dao.AccountDao
import com.vaultcop.app.data.local.dao.CategoryDao
import com.vaultcop.app.data.local.dao.LoanDao
import com.vaultcop.app.data.local.dao.PlanningDao
import com.vaultcop.app.data.local.dao.TransactionDao
import com.vaultcop.app.data.local.entity.AccountEntity
import com.vaultcop.app.data.local.entity.BudgetEntity
import com.vaultcop.app.data.local.entity.CategoryEntity
import com.vaultcop.app.data.local.entity.LoanEntity
import com.vaultcop.app.data.local.entity.LoanPaymentEntity
import com.vaultcop.app.data.local.entity.RecurringExpenseEntity
import com.vaultcop.app.data.local.entity.SavingsGoalEntity
import com.vaultcop.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        LoanEntity::class,
        LoanPaymentEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        RecurringExpenseEntity::class,
        CategoryEntity::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(VaultConverters::class)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun loanDao(): LoanDao
    abstract fun planningDao(): PlanningDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN colorHex TEXT NOT NULL DEFAULT '#38BDF8'")
                db.execSQL("ALTER TABLE accounts ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE accounts ADD COLUMN isTax4x1000Eligible INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE transactions ADD COLUMN category TEXT NOT NULL DEFAULT 'General'")
                db.execSQL("ALTER TABLE transactions ADD COLUMN destinationAccountId INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN receiptUri TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS budgets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        category TEXT NOT NULL,
                        limitCop INTEGER NOT NULL,
                        rolloverEnabled INTEGER NOT NULL DEFAULT 0,
                        carryOverCop INTEGER NOT NULL DEFAULT 0,
                        lastResetMonthKey TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS savings_goals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        targetCop INTEGER NOT NULL,
                        savedCop INTEGER NOT NULL DEFAULT 0,
                        deadlineEpochMillis INTEGER,
                        createdAtEpochMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recurring_expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        amountCop INTEGER NOT NULL,
                        category TEXT NOT NULL DEFAULT 'Servicios',
                        accountId INTEGER,
                        dayOfMonth INTEGER NOT NULL DEFAULT 1,
                        isActive INTEGER NOT NULL DEFAULT 1,
                        lastPaidMonthKey TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        type TEXT NOT NULL DEFAULT 'EXPENSE',
                        iconName TEXT NOT NULL DEFAULT 'label',
                        colorHex TEXT NOT NULL DEFAULT '#94A3B8',
                        isArchived INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
