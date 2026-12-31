package com.vaultcop.app

import android.app.Application
import androidx.room.Room
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.vaultcop.app.data.backup.BackupManager
import com.vaultcop.app.data.local.ThemePreferences
import com.vaultcop.app.data.local.VaultDatabase
import com.vaultcop.app.data.repository.VaultRepositoryImpl
import com.vaultcop.app.worker.LoanReminderWorker
import com.vaultcop.app.worker.RecurringExpenseWorker
import java.util.concurrent.TimeUnit

class VaultCopApp : Application() {
    lateinit var database: VaultDatabase
        private set
    lateinit var repository: VaultRepositoryImpl
        private set
    lateinit var themePreferences: ThemePreferences
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = Room.databaseBuilder(this, VaultDatabase::class.java, "vaultcop.db")
            .addMigrations(VaultDatabase.MIGRATION_1_2, VaultDatabase.MIGRATION_2_3)
            .build()
        repository = VaultRepositoryImpl(database)
        themePreferences = ThemePreferences(this)
        backupManager = BackupManager(this)

        val workManager = WorkManager.getInstance(this)
        val loanWork = PeriodicWorkRequestBuilder<LoanReminderWorker>(12, TimeUnit.HOURS).build()
        workManager.enqueueUniquePeriodicWork(
            "vaultcop_loan_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            loanWork
        )

        val recurringWork = PeriodicWorkRequestBuilder<RecurringExpenseWorker>(12, TimeUnit.HOURS).build()
        workManager.enqueueUniquePeriodicWork(
            "vaultcop_recurring_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            recurringWork
        )
    }
}
