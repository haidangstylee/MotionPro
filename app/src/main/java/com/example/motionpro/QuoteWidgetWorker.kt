package com.example.motionpro

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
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
        ensureFastTickerIfNeeded(context)
        scheduleNextAlarmFromPrefs(context)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hourly_quote_widget_work"
        private const val ALARM_REQUEST_CODE = 3001
        const val ACTION_AUTO_REFRESH = "com.example.motionpro.ACTION_AUTO_REFRESH_QUOTE"

        private val mainHandler = Handler(Looper.getMainLooper())
        private var fastTickerRunnable: Runnable? = null

        /**
         * Lên lịch mới ngay lập tức khi người dùng đổi tần suất (10s / 30p / 1h / 3h / 24h).
         * - Với chu kỳ nhanh (10s): dùng Handler ticker trong process + AlarmManager (exact nếu được phép) + WorkManager 15p dự phòng.
         * - Với chu kỳ dài (30p+): dùng AlarmManager (setAndAllowWhileIdle) + WorkManager CANCEL_AND_REENQUEUE.
         */
        fun schedule(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalSeconds = repo.getRefreshIntervalSeconds().toLong()
            val intervalMillis = intervalSeconds * 1_000L
            val now = System.currentTimeMillis()
            repo.setLastAutoRefreshAt(now)

            // 1. Hẹn AlarmManager
            scheduleAlarmAt(appContext, now + intervalMillis, isFastMode = intervalSeconds < 60L)

            // 2. Bật/tắt fast ticker cho chế độ 10 giây
            if (intervalSeconds < 60L) {
                startFastTicker(appContext, intervalMillis)
            } else {
                stopFastTicker()
            }

            // 3. WorkManager dự phòng (tối thiểu 15 phút theo giới hạn Android)
            val workMinutes = (intervalSeconds / 60L).coerceAtLeast(15L)
            val request = PeriodicWorkRequestBuilder<QuoteWidgetWorker>(
                workMinutes,
                TimeUnit.MINUTES
            )
                .setInitialDelay(workMinutes, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                request
            )
        }

        /**
         * Đảm bảo lịch hoạt động mà không reset bộ đếm hiện tại.
         */
        fun ensureScheduled(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalSeconds = repo.getRefreshIntervalSeconds().toLong()
            val now = System.currentTimeMillis()

            if (repo.getLastAutoRefreshAt() <= 0L) {
                repo.setLastAutoRefreshAt(now)
            }

            ensureFastTickerIfNeeded(appContext)
            scheduleNextAlarmFromPrefs(appContext)

            val workMinutes = (intervalSeconds / 60L).coerceAtLeast(15L)
            val workIntervalMillis = workMinutes * 60_000L
            val remainingMillis = ((repo.getLastAutoRefreshAt() + workIntervalMillis) - now)
                .coerceIn(60_000L, workIntervalMillis)
            val request = PeriodicWorkRequestBuilder<QuoteWidgetWorker>(
                workMinutes,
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

        fun ensureFastTickerIfNeeded(context: Context) {
            val appContext = context.applicationContext
            val intervalSeconds = QuoteRepository(appContext).getRefreshIntervalSeconds().toLong()
            if (intervalSeconds < 60L) {
                startFastTicker(appContext, intervalSeconds * 1_000L)
            } else {
                stopFastTicker()
            }
        }

        private fun startFastTicker(appContext: Context, intervalMillis: Long) {
            stopFastTicker()
            val runnable = object : Runnable {
                override fun run() {
                    val repo = QuoteRepository(appContext)
                    val currentIntervalMillis = repo.getRefreshIntervalSeconds().toLong() * 1_000L
                    if (currentIntervalMillis >= 60_000L) {
                        stopFastTicker()
                        return
                    }
                    if (repo.tryAutoRefresh()) {
                        QuoteWidgetProvider.updateAllWidgets(appContext)
                    }
                    mainHandler.postDelayed(this, currentIntervalMillis)
                }
            }
            fastTickerRunnable = runnable
            mainHandler.postDelayed(runnable, intervalMillis)
        }

        fun stopFastTicker() {
            fastTickerRunnable?.let { mainHandler.removeCallbacks(it) }
            fastTickerRunnable = null
        }

        /**
         * Tính thời điểm chạy Alarm tiếp theo dựa trên lastAutoRefreshAt và tần suất đã lưu.
         */
        fun scheduleNextAlarmFromPrefs(context: Context) {
            val appContext = context.applicationContext
            val repo = QuoteRepository(appContext)
            val intervalSeconds = repo.getRefreshIntervalSeconds().toLong()
            val intervalMillis = intervalSeconds * 1_000L
            val isFast = intervalSeconds < 60L
            val minDelayMillis = if (isFast) intervalMillis else 60_000L
            val now = System.currentTimeMillis()
            val last = repo.getLastAutoRefreshAt().let { if (it <= 0L) now else it }
            val nextTriggerAt = (last + intervalMillis).coerceAtLeast(now + minDelayMillis)
            scheduleAlarmAt(appContext, nextTriggerAt, isFastMode = isFast)
        }

        private fun scheduleAlarmAt(context: Context, triggerAtMillis: Long, isFastMode: Boolean) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = getAlarmPendingIntent(context)
            try {
                if (isFastMode) {
                    val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        alarmManager.canScheduleExactAlarms()
                    } else {
                        true
                    }
                    if (canExact) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAtMillis,
                            pendingIntent
                        )
                        return
                    }
                }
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
            stopFastTicker()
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
