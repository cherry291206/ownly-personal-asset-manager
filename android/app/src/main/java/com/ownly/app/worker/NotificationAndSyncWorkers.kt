package com.ownly.app.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.ownly.app.MainActivity
import com.ownly.app.OwnlyApplication
import com.ownly.app.R
import com.ownly.app.data.repository.ApiResult
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_REMINDERS = "ownly_reminders"

    fun ensureChannels(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Asset & Document Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for warranty expirations, insurance renewals, document expiries, and maintenance."
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    fun showReminderNotification(context: Context, id: Int, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_ownly_brand)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? OwnlyApplication ?: return Result.failure()
        val repo = app.container.repository
        val user = repo.currentUserFlow.first() ?: return Result.success()

        repo.flushPendingSyncQueue(user.id)
        repo.getDashboard(user.id)
        repo.listAssets(user.id)
        repo.listAssetDocuments(user.id)
        repo.listPersonalDocuments(user.id)
        repo.listReminders(user.id)
        return Result.success()
    }

    companion object {
        private const val UNIQUE_PERIODIC_SYNC = "ownly_periodic_sync"
        private const val UNIQUE_IMMEDIATE_SYNC = "ownly_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_SYNC, ExistingPeriodicWorkPolicy.KEEP, req
            )
        }

        fun enqueueNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_SYNC, ExistingWorkPolicy.REPLACE, req
            )
        }
    }
}

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? OwnlyApplication ?: return Result.failure()
        val repo = app.container.repository
        repo.currentUserFlow.first() ?: return Result.success()

        when (val result = repo.listNotifications()) {
            is ApiResult.Success -> {
                result.data.filter { !it.read }.take(3).forEachIndexed { idx, notif ->
                    NotificationHelper.showReminderNotification(
                        applicationContext,
                        2000 + idx,
                        notif.title,
                        notif.message
                    )
                }
            }
            else -> {}
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_REMINDER_WORK = "ownly_reminder_check"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_REMINDER_WORK, ExistingPeriodicWorkPolicy.KEEP, req
            )
        }
    }
}
