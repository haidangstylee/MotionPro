package com.example.motionpro

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

class QuoteRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_CURRENT_QUOTE_ID = "current_quote_id"
        const val KEY_FAVORITES = "favorite_ids"
        const val KEY_CUSTOM_QUOTES = "custom_quotes_json"
        const val KEY_ENABLED_CATEGORIES = "enabled_categories"

        // Cài đặt Widget cá nhân hóa
        const val KEY_PINNED_TEXT = "widget_pinned_text"
        const val KEY_IS_PINNED = "widget_is_pinned"
        const val KEY_IMAGE_PATH = "widget_image_path"
        const val KEY_IMAGE_MODE = "widget_image_mode" // "none", "background", "thumbnail"
        const val KEY_OVERLAY_ALPHA = "widget_overlay_alpha" // 0 -> 200 (độ tối lớp phủ)

        val DEFAULT_CATEGORIES = setOf("ca_dao", "ky_luat", "khac_ky", "hoc_tap", "ban_linh", "custom")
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
                list.add(
                    Quote(
                        id = obj.getString("id"),
                        text = obj.getString("text"),
                        author = obj.optString("author", "Bản thân"),
                        category = "custom",
                        isCustom = true
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    // Thêm câu mới của bản thân
    fun addCustomQuote(text: String, author: String = "Bản thân") {
        val list = getCustomQuotes()
        val newQuote = Quote(
            id = "custom_${System.currentTimeMillis()}",
            text = text.trim(),
            author = author.trim().ifEmpty { "Bản thân" },
            category = "custom",
            isCustom = true
        )
        list.add(0, newQuote)
        saveCustomQuotes(list)
    }

    // Xóa câu tự thêm
    fun deleteCustomQuote(id: String) {
        val list = getCustomQuotes().filter { it.id != id }
        saveCustomQuotes(list)
    }

    private fun saveCustomQuotes(list: List<Quote>) {
        val jsonArray = JSONArray()
        for (q in list) {
            val obj = JSONObject().apply {
                put("id", q.id)
                put("text", q.text)
                put("author", q.author)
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
        val list = getFilteredQuotes()
        if (list.isEmpty()) {
            return Quote("fallback", "Có công mài sắt, có ngày nên kim.", "Tục ngữ Việt Nam", "ca_dao")
        }
        val savedId = prefs.getString(KEY_CURRENT_QUOTE_ID, null)
        return list.find { it.id == savedId } ?: list.first()
    }

    // Chọn ngẫu nhiên câu mới (tránh trùng câu hiện tại)
    fun pickNextRandomQuote(): Quote {
        val list = getFilteredQuotes()
        if (list.isEmpty()) return getCurrentQuote()
        if (list.size == 1) {
            prefs.edit().putString(KEY_CURRENT_QUOTE_ID, list[0].id).apply()
            return list[0]
        }
        val currentId = prefs.getString(KEY_CURRENT_QUOTE_ID, null)
        val candidates = list.filter { it.id != currentId }
        val next = candidates[Random.nextInt(candidates.size)]
        prefs.edit().putString(KEY_CURRENT_QUOTE_ID, next.id).apply()
        return next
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
        return (getBuiltInQuotes() + getCustomQuotes()).filter { it.id in favIds }
    }

    // Bộ lọc chủ đề
    fun getEnabledCategories(): Set<String> {
        return prefs.getStringSet(KEY_ENABLED_CATEGORIES, DEFAULT_CATEGORIES) ?: DEFAULT_CATEGORIES
    }

    fun setEnabledCategories(categories: Set<String>) {
        prefs.edit().putStringSet(KEY_ENABLED_CATEGORIES, categories).apply()
    }

    // Cài đặt Widget cá nhân (Ảnh & Chữ ghim)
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
}