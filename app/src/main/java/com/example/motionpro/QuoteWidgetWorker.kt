package com.example.motionpro

import android.content.Context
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
        // Chỉ tự đổi câu nếu người dùng không bật chế độ Ghim cố định
        if (!repo.isPinnedMode()) {
            repo.pickNextRandomQuote()
        }
        QuoteWidgetProvider.updateAllWidgets(context)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hourly_quote_widget_work"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<QuoteWidgetWorker>(1, TimeUnit.HOURS)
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
