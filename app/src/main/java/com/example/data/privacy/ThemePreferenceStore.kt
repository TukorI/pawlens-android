package com.example.data.privacy

import android.content.Context

enum class AppThemeMode(val storageKey: String, val labelGerman: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Hell"),
    DARK("DARK", "Dunkel");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

class ThemePreferenceStore(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.storageKey))
        set(value) {
            prefs.edit().putString(KEY_THEME_MODE, value.storageKey).apply()
        }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "pawlens_theme_prefs"
        private const val KEY_THEME_MODE = "app_theme_mode"
    }
}
