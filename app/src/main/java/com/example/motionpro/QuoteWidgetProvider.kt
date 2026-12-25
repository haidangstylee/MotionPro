package com.example.motionpro

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import java.io.File

class QuoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
        QuoteWidgetWorker.ensureScheduled(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        QuoteWidgetWorker.ensureScheduled(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        QuoteWidgetWorker.cancel(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH_QUOTE -> {
                val repo = QuoteRepository(context)
                if (!repo.isPinnedMode()) {
                    repo.pickNextRandomQuote()
                }
                updateAllWidgets(context)
            }

            ACTION_UNDO_QUOTE -> {
                val repo = QuoteRepository(context)
                if (!repo.isPinnedMode()) {
                    repo.goToPreviousQuote()
                }
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_QUOTE = "com.example.motionpro.ACTION_REFRESH_QUOTE"
        const val ACTION_UNDO_QUOTE = "com.example.motionpro.ACTION_UNDO_QUOTE"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, QuoteWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val repo = QuoteRepository(context)
            val views = RemoteViews(context.packageName, R.layout.widget_quote)

            // 1. Hiển thị nội dung chữ (Ghim cố định hoặc Câu hiện tại)
            val isPinnedActive = repo.isPinnedMode() && repo.getPinnedText().isNotEmpty()
            if (isPinnedActive) {
                views.setTextViewText(R.id.tvWidgetQuote, repo.getPinnedText())
                views.setTextViewText(R.id.tvWidgetAuthor, "— Đã ghim")
                views.setViewVisibility(R.id.btnWidgetRefresh, View.GONE)
                views.setViewVisibility(R.id.btnWidgetUndo, View.GONE)
            } else {
                val quote = repo.getCurrentQuote()
                views.setTextViewText(R.id.tvWidgetQuote, quote.text)
                val authorText = if (quote.author.isNotEmpty()) "— ${quote.author}" else ""
                views.setTextViewText(R.id.tvWidgetAuthor, authorText)
                views.setViewVisibility(R.id.btnWidgetRefresh, View.VISIBLE)
                views.setViewVisibility(
                    R.id.btnWidgetUndo,
                    if (repo.canGoBack()) View.VISIBLE else View.GONE
                )
            }

            // 2. Xử lý ảnh cá nhân (Background / Thumbnail / None)
            val imagePath = repo.getWidgetImagePath()
            val imageMode = repo.getWidgetImageMode()
            val imageFile = if (!imagePath.isNullOrEmpty()) File(imagePath) else null
            val bitmap = if (imageFile != null && imageFile.exists()) {
                BitmapFactory.decodeFile(imageFile.absolutePath)
            } else null

            views.setViewVisibility(R.id.ivWidgetBg, View.GONE)
            views.setViewVisibility(R.id.vWidgetOverlay, View.GONE)
            views.setViewVisibility(R.id.ivWidgetThumb, View.GONE)

            if (bitmap != null) {
                when (imageMode) {
                    "background" -> {
                        views.setImageViewBitmap(R.id.ivWidgetBg, bitmap)
                        views.setViewVisibility(R.id.ivWidgetBg, View.VISIBLE)
                        val alpha = repo.getWidgetOverlayAlpha().coerceIn(0, 220)
                        views.setInt(
                            R.id.vWidgetOverlay,
                            "setBackgroundColor",
                            Color.argb(alpha, 0, 0, 0)
                        )
                        views.setViewVisibility(R.id.vWidgetOverlay, View.VISIBLE)
                    }
                    "thumbnail" -> {
                        views.setImageViewBitmap(R.id.ivWidgetThumb, bitmap)
                        views.setViewVisibility(R.id.ivWidgetThumb, View.VISIBLE)
                    }
                }
            }

            // 3. Gắn sự kiện bấm nút Đổi câu trên Widget
            val refreshIntent = Intent(context, QuoteWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_QUOTE
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btnWidgetRefresh, refreshPendingIntent)

            // 4. Gắn sự kiện bấm nút Undo (Quay lại câu trước)
            val undoIntent = Intent(context, QuoteWidgetProvider::class.java).apply {
                action = ACTION_UNDO_QUOTE
            }
            val undoPendingIntent = PendingIntent.getBroadcast(
                context,
                2,
                undoIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btnWidgetUndo, undoPendingIntent)

            // 5. Bấm vào phần chữ để mở ứng dụng
            val openAppIntent = Intent(context, MainActivity::class.java)
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                1,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tvWidgetQuote, openAppPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
