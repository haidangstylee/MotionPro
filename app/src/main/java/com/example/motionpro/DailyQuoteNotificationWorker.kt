package com.example.motionpro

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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class DailyQuoteNotificationWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val repo = QuoteRepository(context)
        if (!repo.isDailyNotifEnabled()) return Result.success()

        if (!hasNotificationPermission(context)) return Result.success()

        createNotificationChannel(context)

        val candidates = repo.getFilteredQuotes()
        val quote = if (candidates.isNotEmpty()) {
            candidates[Random.nextInt(candidates.size)]
        } else {
            repo.getCurrentQuote()
        }

        val contentText = if (quote.author.isNotEmpty()) {
            "\"${quote.text}\" — ${quote.author}"
        } else {
            quote.text
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            100,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_quote)
            .setContentTitle("Câu nói truyền động lực hôm nay")
            .setContentText(quote.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Người dùng đã thu hồi quyền thông báo
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "daily_quote_channel"
        private const val NOTIFICATION_ID = 1001
        private const val WORK_NAME = "daily_morning_quote_notification"

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc nhở mỗi sáng",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Gửi một câu nói truyền động lực vào khung giờ bạn chọn mỗi ngày"
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }

        fun computeInitialDelayMillis(hour: Int, minute: Int): Long {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!target.after(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return (target.timeInMillis - now.timeInMillis).coerceAtLeast(1000L)
        }

        fun schedule(context: Context) {
            createNotificationChannel(context)
            val repo = QuoteRepository(context)
            val delay = computeInitialDelayMillis(
                repo.getDailyNotifHour(),
                repo.getDailyNotifMinute()
            )
            val request = PeriodicWorkRequestBuilder<DailyQuoteNotificationWorker>(
                24,
                TimeUnit.HOURS
            )
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun ensureScheduled(context: Context) {
            createNotificationChannel(context)
            val repo = QuoteRepository(context)
            if (!repo.isDailyNotifEnabled()) return
            val delay = computeInitialDelayMillis(
                repo.getDailyNotifHour(),
                repo.getDailyNotifMinute()
            )
            val request = PeriodicWorkRequestBuilder<DailyQuoteNotificationWorker>(
                24,
                TimeUnit.HOURS
            )
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
