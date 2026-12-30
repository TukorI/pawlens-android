package com.example.data.privacy

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class AppLanguageMode(val storageKey: String, val languageTag: String?) {
    SYSTEM("SYSTEM", null),
    GERMAN("DE", "de"),
    ENGLISH("EN", "en");

    companion object {
        fun fromKey(key: String?): AppLanguageMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

class AppLanguageStore(private val context: Context) {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var languageMode: AppLanguageMode
        get() = AppLanguageMode.fromKey(prefs.getString(KEY_LANGUAGE_MODE, AppLanguageMode.SYSTEM.storageKey))
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE_MODE, value.storageKey).apply()
            applyProcessLocale(value)
        }

    fun clear() {
        prefs.edit().clear().apply()
        applyProcessLocale(AppLanguageMode.SYSTEM)
    }

    companion object {
        private const val PREFS_NAME = "pawlens_language_prefs"
        private const val KEY_LANGUAGE_MODE = "app_language_mode"

        @Volatile
        private var initialSystemLocale: Locale? = null

        private fun captureSystemLocale(): Locale {
            return initialSystemLocale ?: Locale.getDefault().also { initialSystemLocale = it }
        }

        fun applyProcessLocale(mode: AppLanguageMode) {
            val systemLocale = captureSystemLocale()
            val target = when (mode) {
                AppLanguageMode.SYSTEM -> systemLocale
                AppLanguageMode.GERMAN -> Locale.GERMANY
                AppLanguageMode.ENGLISH -> Locale.US
            }
            Locale.setDefault(target)
        }

        fun resolveLocale(context: Context? = null): Locale {
            if (context != null) {
                val mode = AppLanguageStore(context).languageMode
                when (mode) {
                    AppLanguageMode.GERMAN -> return Locale.GERMANY
                    AppLanguageMode.ENGLISH -> return Locale.US
                    AppLanguageMode.SYSTEM -> {
                        val configLocale = context.resources.configuration.locales.get(0)
                        if (configLocale != null) return configLocale
                    }
                }
            }
            return Locale.getDefault()
        }

        fun isGerman(context: Context? = null): Boolean {
            return resolveLocale(context).language.equals("de", ignoreCase = true)
        }

        fun wrapContext(base: Context): Context {
            captureSystemLocale()
            val prefs = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = AppLanguageMode.fromKey(prefs.getString(KEY_LANGUAGE_MODE, AppLanguageMode.SYSTEM.storageKey))
            if (mode == AppLanguageMode.SYSTEM) {
                return base
            }
            val locale = when (mode) {
                AppLanguageMode.GERMAN -> Locale.GERMANY
                AppLanguageMode.ENGLISH -> Locale.US
                AppLanguageMode.SYSTEM -> return base
            }
            Locale.setDefault(locale)
            val config = Configuration(base.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            return base.createConfigurationContext(config)
        }
    }
}
