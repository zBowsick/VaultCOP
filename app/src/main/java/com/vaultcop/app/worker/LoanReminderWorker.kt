package com.vaultcop.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vaultcop.app.data.local.VaultDatabase
import java.util.concurrent.TimeUnit

class LoanReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(applicationContext, VaultDatabase::class.java, "vaultcop.db")
            .addMigrations(VaultDatabase.MIGRATION_1_2, VaultDatabase.MIGRATION_2_3)
            .build()
        val activeLoans = db.loanDao().getActiveLoans()
        val dueCount = activeLoans.count { loan ->
            val days = TimeUnit.MILLISECONDS.toDays(loan.dueDateEpochMillis - System.currentTimeMillis())
            days <= 3
        }
        if (dueCount > 0) {
            showNotification(
                title = "VaultCOP · Vencimientos de préstamos",
                body = "Tienes $dueCount préstamo(s) por cobrar o pagar en los próximos días."
            )
        }
        db.close()
        return Result.success()
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "vaultcop_loans"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(channelId, "Recordatorios de Préstamos", NotificationManager.IMPORTANCE_DEFAULT)
        manager.createNotificationChannel(channel)

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        manager.notify(1001, notif)
    }
}
