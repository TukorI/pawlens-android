package com.example.data.privacy

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class AppLanguageStore(private val context: Context) {

    private val prefs by lazy {
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var languageMode: AppLanguageMode
        get() = AppLanguageMode.fromKey(prefs.getString(KEY_LANGUAGE_MODE, AppLanguageMode.SYSTEM.storageKey))
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE_MODE, value.storageKey).apply()
            applyProcessLocale(value, context)
        }

    fun clear() {
        prefs.edit().clear().apply()
        applyProcessLocale(AppLanguageMode.SYSTEM, context)
    }

    companion object {
        private const val PREFS_NAME = "pawlens_language_prefs"
        private const val KEY_LANGUAGE_MODE = "app_language_mode"

        @Volatile
        private var initialSystemLocale: Locale? = null

        private fun captureSystemLocale(context: Context? = null): Locale {
            val existing = initialSystemLocale
            if (existing != null) return existing
            val detected = context?.resources?.configuration?.locales?.get(0) ?: Locale.getDefault()
            initialSystemLocale = detected
            return detected
        }

        /**
         * Resolves any device locale to the app's supported locales:
         * - English ("en*") stays English
         * - German ("de*") stays German
         * - Any other unsupported language falls back to German (Locale.GERMANY)
         */
        fun resolveSupportedLocale(locale: Locale?): Locale {
            val lang = locale?.language?.lowercase(Locale.ROOT).orEmpty()
            return when (lang) {
                "en" -> locale ?: Locale.US
                "de" -> locale ?: Locale.GERMANY
                else -> Locale.GERMANY
            }
        }

        fun applyProcessLocale(mode: AppLanguageMode, context: Context? = null) {
            val systemLocale = captureSystemLocale(context)
            val target = when (mode) {
                AppLanguageMode.SYSTEM -> resolveSupportedLocale(systemLocale)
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
                        return resolveSupportedLocale(configLocale)
                    }
                }
            }
            return resolveSupportedLocale(Locale.getDefault())
        }

        fun isGerman(context: Context? = null): Boolean {
            return resolveLocale(context).language.equals("de", ignoreCase = true)
        }

        fun wrapContext(base: Context): Context {
            val configLocale = base.resources.configuration.locales.get(0)
            captureSystemLocale(base)
            val prefs = (base.applicationContext ?: base).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = AppLanguageMode.fromKey(prefs.getString(KEY_LANGUAGE_MODE, AppLanguageMode.SYSTEM.storageKey))
            val targetLocale = when (mode) {
                AppLanguageMode.GERMAN -> Locale.GERMANY
                AppLanguageMode.ENGLISH -> Locale.US
                AppLanguageMode.SYSTEM -> resolveSupportedLocale(configLocale)
            }
            Locale.setDefault(targetLocale)
            if (mode == AppLanguageMode.SYSTEM &&
                configLocale != null &&
                configLocale.language.equals(targetLocale.language, ignoreCase = true)
            ) {
                return base
            }
            val config = Configuration(base.resources.configuration)
            config.setLocale(targetLocale)
            config.setLayoutDirection(targetLocale)
            return base.createConfigurationContext(config)
        }
    }
}
