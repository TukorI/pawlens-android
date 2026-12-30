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

    var weatherLocationQuery: String
        get() = preferences.getString(KEY_WEATHER_LOCATION, "").orEmpty()
        set(value) = preferences.edit().putString(KEY_WEATHER_LOCATION, value.trim().take(80)).apply()

    fun clearAll() {
        preferences.edit().clear().apply()
    }

    companion object {
        private const val KEY_LIVE_SEARCH = "live_search_enabled"
        private const val KEY_WEATHER_LOCATION = "weather_location_query"
    }
}
