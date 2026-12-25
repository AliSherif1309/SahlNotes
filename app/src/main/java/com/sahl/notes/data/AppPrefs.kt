package com.sahl.notes.data

import android.content.Context
import android.content.res.Configuration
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

object AppPrefs {
    private const val PREFS_NAME = "sahl_notes_prefs"
    private const val KEY_GENTLE_REMEMBRANCE = "gentle_remembrance"
    private const val KEY_STICKY_QUICK_ADD = "sticky_quick_add_shade"
    private const val KEY_GRID_VIEW = "grid_view"
    private const val KEY_LANGUAGE = "language"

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
