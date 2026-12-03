package io.appfactory.keepbill.platform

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.appfactory.keepbill.MainActivity
import io.appfactory.keepbill.R
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.data.repository.VaultMapper
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.PendingAlertCandidate
import java.util.concurrent.TimeUnit

/**
 * Offline WorkManager worker that checks return deadlines and warranty expiries
 * and emits local 30-day & 7-day reminders with zero network requirement.
 */
class WarrantyAlertWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        val dao = KeepBillDatabase.getInstance(applicationContext).keepBillDao()
        val settings = UserPreferencesRepository(applicationContext).getSettingsSync()
        val items = dao.getAllWithLinesSync().map { VaultMapper.toDomain(it) }
        val alerts =
            WarrantyDeadlineCalculator.findPendingAlerts(
                items = items,
                enable30d = settings.alerts30dEnabled,
                enable7d = settings.alerts7dEnabled,
            )
        if (alerts.isNotEmpty()) {
            postGroupedAlerts(applicationContext, alerts)
        }
        Result.success()
    }.getOrElse { Result.retry() }

    companion object {
        const val CHANNEL_ID = "keepbill_warranty_alerts"
        private const val PERIODIC_WORK_NAME = "keepbill_daily_warranty_radar"
        private const val IMMEDIATE_WORK_NAME = "keepbill_immediate_warranty_radar"

        fun schedulePeriodicAlerts(context: Context) {
            runCatching {
                val request =
                    PeriodicWorkRequestBuilder<WarrantyAlertWorker>(24, TimeUnit.HOURS)
                        .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
            }
        }

        fun runImmediateRadarCheck(context: Context) {
            runCatching {
                val request = OneTimeWorkRequestBuilder<WarrantyAlertWorker>().build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    IMMEDIATE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
            }
        }

        fun ensureChannel(context: Context) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel =
                    NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.notif_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ).apply {
                        description = context.getString(R.string.notif_channel_desc)
                    }
                mgr.createNotificationChannel(channel)
            }
        }

        fun canPostNotifications(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }

        fun postGroupedAlerts(
            context: Context,
            alerts: List<PendingAlertCandidate>,
        ) {
            if (alerts.isEmpty() || !canPostNotifications(context)) return
            ensureChannel(context)
            val intent =
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_LAUNCH_MODE, MainActivity.MODE_EXPIRY_RADAR)
                }
            val pendingIntent =
                PendingIntent.getActivity(
                    context,
                    701,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            val top = alerts.first()
            val body =
                if (alerts.size == 1) {
                    context.getString(
                        R.string.notif_body_single,
                        top.merchant,
                        top.title,
                        context.getString(top.windowKind.labelRes),
                        top.daysRemaining,
                    )
                } else {
                    context.getString(
                        R.string.notif_body_multi,
                        top.title,
                        top.daysRemaining,
                        alerts.size - 1,
                    )
                }
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification_vault)
                    .setContentTitle(context.getString(R.string.notif_title))
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(pendingIntent)
                    .setAutoCancel(true)
                    .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            try {
                NotificationManagerCompat.from(context).notify(701, notification)
            } catch (_: SecurityException) {
                // Notification permission may be revoked concurrently.
            }
        }
    }
}
