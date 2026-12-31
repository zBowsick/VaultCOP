package com.vaultcop.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.vaultcop.app.data.local.VaultDatabase
import com.vaultcop.app.domain.VaultConstants
import java.util.Calendar

class RecurringExpenseWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(applicationContext, VaultDatabase::class.java, "vaultcop.db")
            .addMigrations(VaultDatabase.MIGRATION_1_2, VaultDatabase.MIGRATION_2_3)
            .build()
        val currentMonth = VaultConstants.currentMonthKey()
        val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val activeRecurring = db.planningDao().getActiveRecurringExpenses()
        val upcoming = activeRecurring.filter { item ->
            item.lastPaidMonthKey != currentMonth && (item.dayOfMonth - todayDay) in -31..3
        }
        if (upcoming.isNotEmpty()) {
            val previewNames = upcoming.take(2).joinToString(", ") { it.name }
            showNotification(
                title = "VaultCOP · Próximos pagos fijos",
                body = "Tienes ${upcoming.size} pago(s) fijo(s) pendiente(s) este mes: $previewNames."
            )
        }
        db.close()
        return Result.success()
    }

    private fun showNotification(title: String, body: String) {
        val channelId = "vaultcop_recurring"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(channelId, "Pagos fijos y suscripciones", NotificationManager.IMPORTANCE_DEFAULT)
        manager.createNotificationChannel(channel)

        val notif = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        manager.notify(1002, notif)
    }
}
