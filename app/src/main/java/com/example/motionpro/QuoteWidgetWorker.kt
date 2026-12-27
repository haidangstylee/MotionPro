package com.example.motionpro

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class QuoteWidgetWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val repo = QuoteRepository(context)
        if (repo.tryAutoRefresh()) {
            QuoteWidgetProvider.updateAllWidgets(context)
        }
        // Đảm bảo AlarmManager luôn được hẹn lại cho lần tiếp theo
        scheduleNextAlarmFromPrefs(context)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hourly_quote_widget_work"
        private const val ALARM_REQUEST_CODE = 3001
        const val ACTION_AUTO_REFRESH = "com.example.motionpro.ACTION_AUTO_REFRESH_QUOTE"

        /**
         * Lên lịch mới ngay lập tức khi người dùng đổi tần suất (30p / 1h / 3h / 24h).
         * Kết hợp AlarmManager (chạy ổn định hơn trong Doze) + WorkManager dự phòng.
         */
        fun schedule(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalMinutes = repo.getRefreshIntervalMinutes().coerceAtLeast(15).toLong()
            val now = System.currentTimeMillis()
            repo.setLastAutoRefreshAt(now)

            // 1. Hẹn AlarmManager chạy sau đúng intervalMinutes
            scheduleAlarmAt(appContext, now + intervalMinutes * 60_000L)

            // 2. Xóa lịch WorkManager cũ và đặt lịch dự phòng mới (tránh bug giữ lịch cũ của UPDATE)
            val request = PeriodicWorkRequestBuilder<QuoteWidgetWorker>(
                intervalMinutes,
                TimeUnit.MINUTES
            )
                .setInitialDelay(intervalMinutes, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request
            )
        }

        /**
         * Đảm bảo cả AlarmManager và WorkManager đang hoạt động mà không reset bộ đếm hiện tại.
         */
        fun ensureScheduled(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalMinutes = repo.getRefreshIntervalMinutes().coerceAtLeast(15).toLong()
            val intervalMillis = intervalMinutes * 60_000L
            val now = System.currentTimeMillis()

            val last = repo.getLastAutoRefreshAt()
            if (last <= 0L) {
                repo.setLastAutoRefreshAt(now)
            }

            // Hẹn lại AlarmManager cho mốc tiếp theo
            scheduleNextAlarmFromPrefs(appContext)

            // Giữ lịch dự phòng WorkManager (tính delay phần còn lại để tránh chạy ngay lập tức)
            val remainingMillis = ((repo.getLastAutoRefreshAt() + intervalMillis) - now)
                .coerceIn(60_000L, intervalMillis)
            val request = PeriodicWorkRequestBuilder<QuoteWidgetWorker>(
                intervalMinutes,
                TimeUnit.MINUTES
            )
                .setInitialDelay(remainingMillis, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /**
         * Tính thời điểm chạy Alarm tiếp theo dựa trên lastAutoRefreshAt và tần suất đã lưu.
         */
        fun scheduleNextAlarmFromPrefs(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalMillis = repo.getRefreshIntervalMinutes().coerceAtLeast(15).toLong() * 60_000L
            val now = System.currentTimeMillis()
            val last = repo.getLastAutoRefreshAt().let { if (it <= 0L) now else it }
            val nextTriggerAt = (last + intervalMillis).coerceAtLeast(now + 60_000L)
            scheduleAlarmAt(appContext, nextTriggerAt)
        }

        private fun scheduleAlarmAt(context: Context, triggerAtMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = getAlarmPendingIntent(context)
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        }

        fun cancel(context: Context) {
            val appContext = context.applicationContext
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.cancel(getAlarmPendingIntent(appContext))
            WorkManager.getInstance(appContext).cancelUniqueWork(WORK_NAME)
        }

        private fun getAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, QuoteWidgetProvider::class.java).apply {
                action = ACTION_AUTO_REFRESH
            }
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
