package com.example.data.backup

import android.content.Context

/**
 * Stores metadata about the user's most recent local backup export (no cloud sync)
 * so Settings can surface a calm reminder when no backup exists or the last one is older than 30 days.
 */
class BackupPreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var lastBackupTimestampMillis: Long
        get() = prefs.getLong(KEY_LAST_BACKUP_TS, 0L)
        private set(value) = prefs.edit().putLong(KEY_LAST_BACKUP_TS, value).apply()

    var lastBackupFormat: String
        get() = prefs.getString(KEY_LAST_BACKUP_FORMAT, "").orEmpty()
        private set(value) = prefs.edit().putString(KEY_LAST_BACKUP_FORMAT, value).apply()

    fun recordBackup(format: String, timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_TS, timestampMillis)
            .putString(KEY_LAST_BACKUP_FORMAT, format.uppercase())
            .apply()
    }

    fun isBackupOverdue(
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeDays: Int = REMINDER_THRESHOLD_DAYS
    ): Boolean {
        val last = lastBackupTimestampMillis
        if (last <= 0L) return true
        val ageMillis = (nowMillis - last).coerceAtLeast(0L)
        return ageMillis >= maxAgeDays.toLong() * MS_PER_DAY
    }

    fun daysSinceLastBackup(nowMillis: Long = System.currentTimeMillis()): Int? {
        val last = lastBackupTimestampMillis
        if (last <= 0L) return null
        return ((nowMillis - last).coerceAtLeast(0L) / MS_PER_DAY).toInt()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val REMINDER_THRESHOLD_DAYS = 30
        private const val MS_PER_DAY = 86_400_000L
        private const val PREFS_NAME = "pawlens_backup_meta"
        private const val KEY_LAST_BACKUP_TS = "last_backup_timestamp_ms"
        private const val KEY_LAST_BACKUP_FORMAT = "last_backup_format"
    }
}
