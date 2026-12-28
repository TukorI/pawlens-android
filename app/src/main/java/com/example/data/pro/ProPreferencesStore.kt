package com.example.data.pro

import android.content.Context
import java.util.concurrent.TimeUnit

class ProPreferencesStore(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    var licenseToken: String?
        get() = preferences.getString(KEY_LICENSE_TOKEN, null)?.takeIf { it.isNotBlank() }
        set(value) {
            preferences.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_LICENSE_TOKEN) else putString(KEY_LICENSE_TOKEN, value)
            }.apply()
        }

    var licenseLabel: String?
        get() = preferences.getString(KEY_LICENSE_LABEL, null)?.takeIf { it.isNotBlank() }
        set(value) {
            preferences.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_LICENSE_LABEL) else putString(KEY_LICENSE_LABEL, value)
            }.apply()
        }

    var isDebugOverrideEnabled: Boolean
        get() = preferences.getBoolean(KEY_DEBUG_PRO, false)
        set(value) {
            preferences.edit().putBoolean(KEY_DEBUG_PRO, value).apply()
        }

    fun getCurrentWeeklyScanCount(): Int {
        refreshWeeklyWindowIfExpired()
        return preferences.getInt(KEY_WEEKLY_SCANS_USED, 0).coerceAtLeast(0)
    }

    fun incrementWeeklyScanCount(): Int {
        refreshWeeklyWindowIfExpired()
        val now = clock()
        val start = preferences.getLong(KEY_WEEKLY_WINDOW_START, 0L)
        val nextCount = preferences.getInt(KEY_WEEKLY_SCANS_USED, 0).coerceAtLeast(0) + 1
        preferences.edit().apply {
            if (start <= 0L) putLong(KEY_WEEKLY_WINDOW_START, now)
            putInt(KEY_WEEKLY_SCANS_USED, nextCount)
        }.apply()
        return nextCount
    }

    fun resetWeeklyScanCount() {
        preferences.edit()
            .putInt(KEY_WEEKLY_SCANS_USED, 0)
            .putLong(KEY_WEEKLY_WINDOW_START, clock())
            .apply()
    }

    fun clearAll() {
        preferences.edit().clear().apply()
    }

    private fun refreshWeeklyWindowIfExpired() {
        val now = clock()
        val windowStart = preferences.getLong(KEY_WEEKLY_WINDOW_START, 0L)
        if (windowStart <= 0L) {
            preferences.edit()
                .putLong(KEY_WEEKLY_WINDOW_START, now)
                .putInt(KEY_WEEKLY_SCANS_USED, 0)
                .apply()
            return
        }
        if (now - windowStart >= WEEK_WINDOW_MILLIS) {
            preferences.edit()
                .putLong(KEY_WEEKLY_WINDOW_START, now)
                .putInt(KEY_WEEKLY_SCANS_USED, 0)
                .apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "pawlens_pro"
        private const val KEY_LICENSE_TOKEN = "license_token"
        private const val KEY_LICENSE_LABEL = "license_label"
        private const val KEY_WEEKLY_SCANS_USED = "weekly_scans_used"
        private const val KEY_WEEKLY_WINDOW_START = "weekly_window_start_ms"
        private const val KEY_DEBUG_PRO = "debug_pro_override"
        val WEEK_WINDOW_MILLIS: Long = TimeUnit.DAYS.toMillis(7)
    }
}
