package com.example.motionpro

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

class QuoteRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_CURRENT_QUOTE_ID = "current_quote_id"
        const val KEY_QUOTE_HISTORY = "quote_history_json"
        const val KEY_SEEN_QUOTE_IDS = "seen_quote_ids"
        const val KEY_FAVORITES = "favorite_ids"
        const val KEY_CUSTOM_QUOTES = "custom_quotes_json"
        const val KEY_ENABLED_CATEGORIES = "enabled_categories"

        // Cài đặt Widget cá nhân hóa
        const val KEY_PINNED_TEXT = "widget_pinned_text"
        const val KEY_IS_PINNED = "widget_is_pinned"
        const val KEY_IMAGE_PATH = "widget_image_path"
        const val KEY_IMAGE_MODE = "widget_image_mode" // "none", "background", "thumbnail"
        const val KEY_OVERLAY_ALPHA = "widget_overlay_alpha" // 0 -> 220 (độ tối lớp phủ)
        const val KEY_REFRESH_INTERVAL_MINUTES = "widget_refresh_interval_minutes"

        // Cài đặt thông báo mỗi sáng
        const val KEY_DAILY_NOTIF_ENABLED = "daily_notif_enabled"
        const val KEY_DAILY_NOTIF_HOUR = "daily_notif_hour"
        const val KEY_DAILY_NOTIF_MINUTE = "daily_notif_minute"
        const val KEY_LIBRARY_SORT_MODE = "library_sort_mode" // "newest", "oldest", "alpha_asc", "alpha_desc"

        const val MAX_HISTORY_SIZE = 10
        val ALLOWED_REFRESH_MINUTES = setOf(30, 60, 180, 1440)
        val DEFAULT_CATEGORIES = setOf("ca_dao", "ky_luat", "khac_ky", "hoc_tap", "ban_linh", "english", "custom")
    }

    // Đọc danh sách câu mặc định từ assets/quotes.json
    fun getBuiltInQuotes(): List<Quote> {
        val list = mutableListOf<Quote>()
        try {
            val jsonString = context.assets.open("quotes.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Quote(
                        id = obj.getString("id"),
                        text = obj.getString("text"),
                        author = obj.optString("author", ""),
                        category = obj.optString("category", "ca_dao"),
                        isCustom = false
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    // Đọc danh sách câu tự thêm của người dùng
    fun getCustomQuotes(): MutableList<Quote> {
        val list = mutableListOf<Quote>()
        val raw = prefs.getString(KEY_CUSTOM_QUOTES, "[]") ?: "[]"
        try {
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val id = obj.getString("id")
                val fallbackCreatedAt = parseTimestampFromCustomId(id)
                list.add(
                    Quote(
                        id = id,
                        text = obj.getString("text"),
                        author = obj.optString("author", "Bản thân"),
                        category = "custom",
                        isCustom = true,
                        createdAt = obj.optLong("created_at", fallbackCreatedAt)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun parseTimestampFromCustomId(id: String): Long {
        if (!id.startsWith("custom_")) return 0L
        val parts = id.removePrefix("custom_").split("_")
        return parts.firstOrNull()?.toLongOrNull() ?: 0L
    }

    // Lấy toàn bộ câu (câu tự thêm đứng trước để dễ thấy)
    fun getAllQuotes(): List<Quote> = getCustomQuotes() + getBuiltInQuotes()

    // Thêm câu mới của bản thân
    fun addCustomQuote(text: String, author: String = "Bản thân") {
        val list = getCustomQuotes()
        val now = System.currentTimeMillis()
        val newQuote = Quote(
            id = "custom_$now",
            text = text.trim(),
            author = author.trim().ifEmpty { "Bản thân" },
            category = "custom",
            isCustom = true,
            createdAt = now
        )
        list.add(0, newQuote)
        saveCustomQuotes(list)
    }

    // Xóa câu tự thêm
    fun deleteCustomQuote(id: String) {
        val list = getCustomQuotes().filter { it.id != id }
        saveCustomQuotes(list)
        val favs = getFavoriteIds()
        if (favs.remove(id)) {
            prefs.edit().putStringSet(KEY_FAVORITES, favs).apply()
        }
        val history = getQuoteHistory()
        if (history.removeAll { it == id }) {
            saveQuoteHistory(history)
        }
        val seen = getSeenQuoteIds()
        if (seen.remove(id)) {
            saveSeenQuoteIds(seen)
        }
    }

    private fun saveCustomQuotes(list: List<Quote>) {
        val jsonArray = JSONArray()
        for (q in list) {
            val obj = JSONObject().apply {
                put("id", q.id)
                put("text", q.text)
                put("author", q.author)
                put("created_at", q.createdAt)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString(KEY_CUSTOM_QUOTES, jsonArray.toString()).apply()
    }

    // Lấy toàn bộ câu theo các chủ đề đang bật
    fun getFilteredQuotes(): List<Quote> {
        val enabled = getEnabledCategories()
        val all = getBuiltInQuotes() + getCustomQuotes()
        val filtered = all.filter { it.category in enabled }
        return filtered.ifEmpty { all }
    }

    // Lấy câu hiện tại đang hiển thị
    fun getCurrentQuote(): Quote {
        val all = getBuiltInQuotes() + getCustomQuotes()
        val savedId = prefs.getString(KEY_CURRENT_QUOTE_ID, null)
        // Ưu tiên câu hiện tại nếu vẫn tồn tại trong kho (kể cả khi chọn thủ công từ Kho dữ liệu)
        if (savedId != null) {
            val exact = all.find { it.id == savedId }
            if (exact != null) return exact
        }
        val list = getFilteredQuotes()
        if (list.isEmpty()) {
            return Quote("fallback", "Có công mài sắt, có ngày nên kim.", "Tục ngữ Việt Nam", "ca_dao")
        }
        return list.first()
    }

    // Đưa một câu cụ thể lên Widget (có lưu lịch sử Undo & đánh dấu đã xem)
    fun setCurrentQuote(id: String): Quote? {
        val target = getAllQuotes().find { it.id == id } ?: return null
        val previousId = prefs.getString(KEY_CURRENT_QUOTE_ID, null) ?: getCurrentQuote().id
        if (previousId != id) {
            pushToHistory(previousId)
        }
        val seen = getSeenQuoteIds()
        if (previousId.isNotEmpty() && previousId != "fallback") seen.add(previousId)
        seen.add(id)
        saveSeenQuoteIds(seen)
        prefs.edit().putString(KEY_CURRENT_QUOTE_ID, id).apply()
        return target
    }

    // Smart Shuffle: xáo trộn theo vòng (hiển thị hết câu đang bật rồi mới trộn vòng mới)
    fun pickNextRandomQuote(): Quote {
        val list = getFilteredQuotes()
        if (list.isEmpty()) return getCurrentQuote()
        if (list.size == 1) {
            val only = list[0]
            val seen = getSeenQuoteIds()
            seen.add(only.id)
            saveSeenQuoteIds(seen)
            prefs.edit().putString(KEY_CURRENT_QUOTE_ID, only.id).apply()
            return only
        }
        val currentId = prefs.getString(KEY_CURRENT_QUOTE_ID, null) ?: getCurrentQuote().id
        val next = drawNextUnseenQuote(list, currentId)
        pushToHistory(currentId)
        prefs.edit().putString(KEY_CURRENT_QUOTE_ID, next.id).apply()
        return next
    }

    // Chọn câu thông minh cho thông báo mỗi sáng (không làm thay đổi câu hiện tại / lịch sử Undo Widget)
    fun pickNextNotificationQuote(): Quote {
        val list = getFilteredQuotes()
        if (list.isEmpty()) return getCurrentQuote()
        if (list.size == 1) return list[0]
        val currentId = prefs.getString(KEY_CURRENT_QUOTE_ID, null) ?: getCurrentQuote().id
        return drawNextUnseenQuote(list, currentId)
    }

    private fun drawNextUnseenQuote(list: List<Quote>, avoidId: String): Quote {
        val seen = getSeenQuoteIds()
        if (avoidId.isNotEmpty() && avoidId != "fallback") {
            seen.add(avoidId)
        }

        var candidates = list.filter { it.id !in seen }
        if (candidates.isEmpty()) {
            // Đã hiển thị hết 100% câu trong các chủ đề đang bật -> reset vòng mới cho nhóm này
            val activeIds = list.map { it.id }.toSet()
            seen.removeAll(activeIds)
            if (avoidId in activeIds) {
                seen.add(avoidId)
            }
            candidates = list.filter { it.id != avoidId }.ifEmpty { list }
        }

        val picked = candidates[Random.nextInt(candidates.size)]
        seen.add(picked.id)
        saveSeenQuoteIds(seen)
        return picked
    }

    private fun getSeenQuoteIds(): MutableSet<String> {
        return prefs.getStringSet(KEY_SEEN_QUOTE_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    private fun saveSeenQuoteIds(seen: Set<String>) {
        prefs.edit().putStringSet(KEY_SEEN_QUOTE_IDS, seen.toSet()).apply()
    }

    // Lịch sử Undo (tối đa 10 câu gần nhất)
    private fun getQuoteHistory(): MutableList<String> {
        val list = mutableListOf<String>()
        val raw = prefs.getString(KEY_QUOTE_HISTORY, "[]") ?: "[]"
        try {
            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val id = jsonArray.optString(i)
                if (id.isNotEmpty()) list.add(id)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun saveQuoteHistory(history: List<String>) {
        val trimmed = history.takeLast(MAX_HISTORY_SIZE)
        val jsonArray = JSONArray()
        for (id in trimmed) {
            jsonArray.put(id)
        }
        prefs.edit().putString(KEY_QUOTE_HISTORY, jsonArray.toString()).apply()
    }

    private fun pushToHistory(quoteId: String) {
        if (quoteId.isEmpty() || quoteId == "fallback") return
        val history = getQuoteHistory()
        if (history.lastOrNull() == quoteId) return
        history.add(quoteId)
        saveQuoteHistory(history)
    }

    fun canGoBack(): Boolean {
        val history = getQuoteHistory()
        if (history.isEmpty()) return false
        val validIds = getAllQuotes().map { it.id }.toSet()
        val currentId = prefs.getString(KEY_CURRENT_QUOTE_ID, null)
        return history.any { it in validIds && it != currentId }
    }

    fun goToPreviousQuote(): Quote? {
        val history = getQuoteHistory()
        if (history.isEmpty()) return null
        val allMap = getAllQuotes().associateBy { it.id }
        val currentId = prefs.getString(KEY_CURRENT_QUOTE_ID, null)

        while (history.isNotEmpty()) {
            val prevId = history.removeAt(history.lastIndex)
            val prevQuote = allMap[prevId]
            if (prevQuote != null && prevId != currentId) {
                saveQuoteHistory(history)
                prefs.edit().putString(KEY_CURRENT_QUOTE_ID, prevId).apply()
                return prevQuote
            }
        }
        saveQuoteHistory(history)
        return null
    }

    // Quản lý yêu thích
    fun getFavoriteIds(): MutableSet<String> {
        return prefs.getStringSet(KEY_FAVORITES, emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun isFavorite(id: String): Boolean = id in getFavoriteIds()

    fun toggleFavorite(id: String): Boolean {
        val favs = getFavoriteIds()
        val added = if (id in favs) {
            favs.remove(id)
            false
        } else {
            favs.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_FAVORITES, favs).apply()
        return added
    }

    fun getFavoriteQuotes(): List<Quote> {
        val favIds = getFavoriteIds()
        return getAllQuotes().filter { it.id in favIds }
    }

    // Sao lưu / Khôi phục JSON (Yêu thích & Câu tự thêm)
    fun exportBackupJson(): String {
        val root = JSONObject().apply {
            put("version", 1)
            put("exported_at", System.currentTimeMillis())

            val favArray = JSONArray()
            getFavoriteIds().sorted().forEach { favArray.put(it) }
            put("favorites", favArray)

            val customArray = JSONArray()
            getCustomQuotes().forEach { q ->
                customArray.put(
                    JSONObject().apply {
                        put("id", q.id)
                        put("text", q.text)
                        put("author", q.author)
                        put("created_at", q.createdAt)
                    }
                )
            }
            put("custom_quotes", customArray)
        }
        return root.toString(2)
    }

    /**
     * Khôi phục từ file JSON sao lưu (gộp không trùng lặp).
     * Trả về Pair(số câu tự thêm mới, số mục yêu thích mới).
     */
    fun importBackupJson(jsonContent: String): Pair<Int, Int> {
        val root = JSONObject(jsonContent)

        val currentCustom = getCustomQuotes()
        val existingIds = currentCustom.map { it.id }.toMutableSet()
        val existingKeys = currentCustom.map { "${it.text.trim()}|${it.author.trim()}" }.toMutableSet()
        var addedCustom = 0

        val customArray = root.optJSONArray("custom_quotes")
        if (customArray != null) {
            for (i in 0 until customArray.length()) {
                val obj = customArray.optJSONObject(i) ?: continue
                val text = obj.optString("text", "").trim()
                if (text.isEmpty()) continue
                val author = obj.optString("author", "Bản thân").trim().ifEmpty { "Bản thân" }
                val rawId = obj.optString("id", "").trim()
                val key = "$text|$author"
                if (key in existingKeys) continue

                val id = if (rawId.isNotEmpty() && rawId !in existingIds) {
                    rawId
                } else {
                    "custom_${System.currentTimeMillis()}_$i"
                }
                val createdAt = obj.optLong("created_at", 0L).let {
                    if (it > 0L) it else parseTimestampFromCustomId(id).takeIf { ts -> ts > 0L }
                        ?: System.currentTimeMillis()
                }
                existingIds.add(id)
                existingKeys.add(key)
                currentCustom.add(
                    0,
                    Quote(
                        id = id,
                        text = text,
                        author = author,
                        category = "custom",
                        isCustom = true,
                        createdAt = createdAt
                    )
                )
                addedCustom++
            }
            saveCustomQuotes(currentCustom)
        }

        val favs = getFavoriteIds()
        var addedFav = 0
        val favArray = root.optJSONArray("favorites")
        if (favArray != null) {
            val validIds = getAllQuotes().map { it.id }.toSet()
            for (i in 0 until favArray.length()) {
                val id = favArray.optString(i, "").trim()
                if (id.isNotEmpty() && id in validIds && favs.add(id)) {
                    addedFav++
                }
            }
            prefs.edit().putStringSet(KEY_FAVORITES, favs).apply()
        }

        return Pair(addedCustom, addedFav)
    }

    // Bộ lọc chủ đề
    fun getEnabledCategories(): Set<String> {
        return prefs.getStringSet(KEY_ENABLED_CATEGORIES, DEFAULT_CATEGORIES) ?: DEFAULT_CATEGORIES
    }

    fun setEnabledCategories(categories: Set<String>) {
        prefs.edit().putStringSet(KEY_ENABLED_CATEGORIES, categories).apply()
    }

    // Cài đặt Widget cá nhân (Ảnh, Chữ ghim & Tần suất đổi câu)
    fun isPinnedMode(): Boolean = prefs.getBoolean(KEY_IS_PINNED, false)
    fun getPinnedText(): String = prefs.getString(KEY_PINNED_TEXT, "") ?: ""
    fun setPinnedConfig(isPinned: Boolean, text: String) {
        prefs.edit()
            .putBoolean(KEY_IS_PINNED, isPinned)
            .putString(KEY_PINNED_TEXT, text.trim())
            .apply()
    }

    fun getWidgetImagePath(): String? = prefs.getString(KEY_IMAGE_PATH, null)
    fun getWidgetImageMode(): String = prefs.getString(KEY_IMAGE_MODE, "none") ?: "none"
    fun getWidgetOverlayAlpha(): Int = prefs.getInt(KEY_OVERLAY_ALPHA, 110)

    fun setWidgetImageConfig(path: String?, mode: String, overlayAlpha: Int = getWidgetOverlayAlpha()) {
        prefs.edit()
            .putString(KEY_IMAGE_PATH, path)
            .putString(KEY_IMAGE_MODE, mode)
            .putInt(KEY_OVERLAY_ALPHA, overlayAlpha)
            .apply()
    }

    fun getRefreshIntervalMinutes(): Int {
        val value = prefs.getInt(KEY_REFRESH_INTERVAL_MINUTES, 60)
        return if (value in ALLOWED_REFRESH_MINUTES) value else 60
    }

    fun setRefreshIntervalMinutes(minutes: Int) {
        val safe = if (minutes in ALLOWED_REFRESH_MINUTES) minutes else 60
        prefs.edit().putInt(KEY_REFRESH_INTERVAL_MINUTES, safe).apply()
    }

    // Cài đặt thông báo buổi sáng
    fun isDailyNotifEnabled(): Boolean = prefs.getBoolean(KEY_DAILY_NOTIF_ENABLED, false)
    fun getDailyNotifHour(): Int = prefs.getInt(KEY_DAILY_NOTIF_HOUR, 7).coerceIn(0, 23)
    fun getDailyNotifMinute(): Int = prefs.getInt(KEY_DAILY_NOTIF_MINUTE, 0).coerceIn(0, 59)

    fun setDailyNotifConfig(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_DAILY_NOTIF_ENABLED, enabled)
            .putInt(KEY_DAILY_NOTIF_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_DAILY_NOTIF_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    // Kiểu sắp xếp tab Kho dữ liệu
    fun getLibrarySortMode(): String {
        val mode = prefs.getString(KEY_LIBRARY_SORT_MODE, "newest") ?: "newest"
        return when (mode) {
            "newest", "oldest", "alpha_asc", "alpha_desc" -> mode
            else -> "newest"
        }
    }

    fun setLibrarySortMode(mode: String) {
        prefs.edit().putString(KEY_LIBRARY_SORT_MODE, mode).apply()
    }
}
