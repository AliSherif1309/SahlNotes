package com.sahl.notes.data

import android.content.Context
import android.content.res.Configuration
import org.json.JSONArray
import java.util.Locale

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    ARABIC("ar");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class NoteSortOrder(val code: String) {
    EDITED_DESC("edited_desc"),
    CREATED_DESC("created_desc"),
    TITLE_ASC("title_asc"),
    REMINDER_ASC("reminder_asc");

    companion object {
        fun fromCode(code: String?): NoteSortOrder =
            entries.firstOrNull { it.code == code } ?: EDITED_DESC
    }
}

enum class CardDensity(val code: String) {
    COMFORTABLE("comfortable"),
    COMPACT("compact");

    companion object {
        fun fromCode(code: String?): CardDensity =
            entries.firstOrNull { it.code == code } ?: COMFORTABLE
    }
}

object AppPrefs {
    private const val PREFS_NAME = "sahl_notes_prefs"
    private const val KEY_GENTLE_REMEMBRANCE = "gentle_remembrance"
    private const val KEY_STICKY_QUICK_ADD = "sticky_quick_add_shade"
    private const val KEY_GRID_VIEW = "grid_view"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_SORT_ORDER = "sort_order"
    private const val KEY_CARD_DENSITY = "card_density"
    private const val KEY_INLINE_QUICK_CAPTURE = "inline_quick_capture"
    private const val KEY_SINGLE_WIDGET_NOTE_PREFIX = "single_widget_note_"
    private const val KEY_RECENT_SEARCHES = "recent_searches_json"
    private const val KEY_OBSIDIAN_FOLDER_URI = "obsidian_folder_uri"
    private const val KEY_OBSIDIAN_FOLDER_LABEL = "obsidian_folder_label"
    private const val MAX_RECENT_SEARCHES = 6

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isGentleRemembranceEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GENTLE_REMEMBRANCE, true)

    fun setGentleRemembranceEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_GENTLE_REMEMBRANCE, enabled).apply()
    }

    fun isStickyQuickAddEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_STICKY_QUICK_ADD, false)

    fun setStickyQuickAddEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_STICKY_QUICK_ADD, enabled).apply()
    }

    fun isGridView(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRID_VIEW, true)

    fun setGridView(context: Context, isGrid: Boolean) {
        prefs(context).edit().putBoolean(KEY_GRID_VIEW, isGrid).apply()
    }

    fun getLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANGUAGE, AppLanguage.SYSTEM.code))

    fun setLanguage(context: Context, language: AppLanguage) {
        prefs(context).edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun getThemeMode(context: Context): AppThemeMode =
        AppThemeMode.fromCode(prefs(context).getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.code))

    fun setThemeMode(context: Context, mode: AppThemeMode) {
        prefs(context).edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun isDarkTheme(context: Context): Boolean = when (getThemeMode(context)) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun getSortOrder(context: Context): NoteSortOrder =
        NoteSortOrder.fromCode(prefs(context).getString(KEY_SORT_ORDER, NoteSortOrder.EDITED_DESC.code))

    fun setSortOrder(context: Context, order: NoteSortOrder) {
        prefs(context).edit().putString(KEY_SORT_ORDER, order.code).apply()
    }

    fun getCardDensity(context: Context): CardDensity =
        CardDensity.fromCode(prefs(context).getString(KEY_CARD_DENSITY, CardDensity.COMFORTABLE.code))

    fun setCardDensity(context: Context, density: CardDensity) {
        prefs(context).edit().putString(KEY_CARD_DENSITY, density.code).apply()
    }

    fun isInlineQuickCaptureEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_INLINE_QUICK_CAPTURE, false)

    fun setInlineQuickCaptureEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_INLINE_QUICK_CAPTURE, enabled).apply()
    }

    fun getSingleWidgetNoteId(context: Context, widgetId: Int): String? =
        prefs(context).getString("$KEY_SINGLE_WIDGET_NOTE_PREFIX$widgetId", null)?.takeIf { it.isNotBlank() }

    fun setSingleWidgetNoteId(context: Context, widgetId: Int, noteId: String) {
        prefs(context).edit().putString("$KEY_SINGLE_WIDGET_NOTE_PREFIX$widgetId", noteId).apply()
    }

    fun clearSingleWidgetNoteId(context: Context, widgetId: Int) {
        prefs(context).edit().remove("$KEY_SINGLE_WIDGET_NOTE_PREFIX$widgetId").apply()
    }

    fun getRecentSearches(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_SEARCHES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRecentSearches(context: Context, items: List<String>) {
        val arr = JSONArray()
        items.take(MAX_RECENT_SEARCHES).forEach { arr.put(it) }
        prefs(context).edit().putString(KEY_RECENT_SEARCHES, arr.toString()).apply()
    }

    fun addRecentSearch(context: Context, query: String): List<String> {
        val cleaned = query.trim()
        if (cleaned.length < 2) return getRecentSearches(context)
        val updated = buildList {
            add(cleaned)
            getRecentSearches(context).forEach { existing ->
                if (!existing.equals(cleaned, ignoreCase = true)) add(existing)
            }
        }.take(MAX_RECENT_SEARCHES)
        saveRecentSearches(context, updated)
        return updated
    }

    fun removeRecentSearch(context: Context, query: String): List<String> {
        val updated = getRecentSearches(context).filterNot { it.equals(query.trim(), ignoreCase = true) }
        saveRecentSearches(context, updated)
        return updated
    }

    fun clearRecentSearches(context: Context) {
        prefs(context).edit().remove(KEY_RECENT_SEARCHES).apply()
    }

    fun getObsidianFolderUri(context: Context): String? =
        prefs(context).getString(KEY_OBSIDIAN_FOLDER_URI, null)?.takeIf { it.isNotBlank() }

    fun getObsidianFolderLabel(context: Context): String =
        prefs(context).getString(KEY_OBSIDIAN_FOLDER_LABEL, "").orEmpty()

    fun setObsidianFolder(context: Context, uri: String, label: String) {
        prefs(context).edit()
            .putString(KEY_OBSIDIAN_FOLDER_URI, uri)
            .putString(KEY_OBSIDIAN_FOLDER_LABEL, label)
            .apply()
    }

    fun wrapContext(base: Context): Context {
        val lang = getLanguage(base)
        if (lang == AppLanguage.SYSTEM) return base
        val locale = Locale(lang.code)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
