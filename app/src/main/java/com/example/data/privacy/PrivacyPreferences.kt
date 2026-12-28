package com.example.data.privacy

import android.content.Context

class PrivacyPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "pawlens_privacy",
        Context.MODE_PRIVATE
    )

    var liveSearchEnabled: Boolean
        get() = preferences.getBoolean(KEY_LIVE_SEARCH, false)
        set(value) = preferences.edit().putBoolean(KEY_LIVE_SEARCH, value).apply()

    companion object {
        private const val KEY_LIVE_SEARCH = "live_search_enabled"
    }
}
