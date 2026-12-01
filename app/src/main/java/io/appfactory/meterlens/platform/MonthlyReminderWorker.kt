package io.appfactory.meterlens.platform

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
import io.appfactory.meterlens.MainActivity
import io.appfactory.meterlens.R
import io.appfactory.meterlens.data.local.MeterLensDatabase
import io.appfactory.meterlens.data.preferences.UserPreferencesRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Offline WorkManager worker that posts the scheduled "Log 1st-of-Month Meter Reading"
 * notification with quick inline actions ("Scan OCR" and "Quick Log").
 */
class MonthlyReminderWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = runCatching {
        val prefs = UserPreferencesRepository(applicationContext).getSettingsSync()
        val forceTest = inputData.getBoolean(KEY_FORCE_TEST, false)
        if (!forceTest && !prefs.reminderEnabled) return@runCatching Result.success()

        val db = MeterLensDatabase.getInstance(applicationContext)
        val meters = db.meterDao().getMetersSync().filter { !it.archived }
        if (!forceTest && meters.isEmpty()) return@runCatching Result.success()

        val now = LocalDate.now()
        val isDueDay = now.dayOfMonth == prefs.reminderDayOfMonth
        val latestReadingMs = db.readingDao().getReadingsSync().maxOfOrNull { it.recordedAtMs } ?: 0L
        val loggedRecently = System.currentTimeMillis() - latestReadingMs < 36 * 3_600_000L

        if (forceTest || (isDueDay && !loggedRecently)) {
            val meterNames = meters.take(3).joinToString(", ") { it.name }.ifEmpty { "your utility meters" }
            val monthTag =
                Instant.now().atZone(ZoneId.systemDefault()).month.name
                    .lowercase()
                    .replaceFirstChar { it.uppercase() }
            postReadingReminder(
                context = applicationContext,
                title = "Log $monthTag Meter Readings",
                body = "Monthly cycle checkpoint for $meterNames. Capture a timestamped reading now.",
            )
        }
        Result.success()
    }.getOrElse { Result.retry() }

    companion object {
        const val CHANNEL_ID = "meterlens_monthly_reminders"
        private const val PERIODIC_WORK_NAME = "meterlens_monthly_check"
        private const val TEST_WORK_NAME = "meterlens_test_reminder"
        private const val KEY_FORCE_TEST = "force_test"
        private const val NOTIF_ID = 1401

        fun schedulePeriodicReminder(context: Context, enabled: Boolean) {
            runCatching {
                val wm = WorkManager.getInstance(context.applicationContext)
                if (!enabled) {
                    wm.cancelUniqueWork(PERIODIC_WORK_NAME)
                    return
                }
                val request =
                    PeriodicWorkRequestBuilder<MonthlyReminderWorker>(12, TimeUnit.HOURS)
                        .build()
                wm.enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
            }
        }

        fun triggerTestReminder(context: Context) {
            runCatching {
                val request =
                    OneTimeWorkRequestBuilder<MonthlyReminderWorker>()
                        .setInputData(androidx.work.workDataOf(KEY_FORCE_TEST to true))
                        .build()
                WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                    TEST_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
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

        fun ensureChannel(context: Context) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val channel =
                    NotificationChannel(
                        CHANNEL_ID,
                        "Monthly Meter Reminders",
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ).apply {
                        description = "Scheduled reminders to log 1st-of-month utility meter readings."
                    }
                mgr.createNotificationChannel(channel)
            }
        }

        fun postReadingReminder(context: Context, title: String, body: String) {
            if (!canPostNotifications(context)) return
            ensureChannel(context)

            val contentPi = buildActionPendingIntent(context, MainActivity.ACTION_LOG_READING, 1410)
            val scanPi = buildActionPendingIntent(context, MainActivity.ACTION_SCAN_OCR, 1411)
            val logPi = buildActionPendingIntent(context, MainActivity.ACTION_LOG_READING, 1412)

            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_meterlens_notif)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setContentIntent(contentPi)
                    .setAutoCancel(true)
                    .addAction(0, "Scan OCR", scanPi)
                    .addAction(0, "Quick Log", logPi)
                    .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            try {
                NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
            } catch (_: SecurityException) {
                // Notification permission may be revoked concurrently.
            }
        }

        private fun buildActionPendingIntent(context: Context, actionName: String, requestCode: Int): PendingIntent {
            val intent =
                Intent(context, MainActivity::class.java).apply {
                    action = actionName
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
