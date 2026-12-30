package com.example.data.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.privacy.AppLanguageStore

class HealthReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_REMINDER) return
        val localized = AppLanguageStore.wrapContext(context)
        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, 0L)
        val daysBefore = intent.getIntExtra(EXTRA_DAYS_BEFORE, 1)
        val petName = intent.getStringExtra(EXTRA_PET_NAME).orEmpty().ifBlank {
            localized.getString(R.string.reminder_default_pet)
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank {
            localized.getString(R.string.reminder_default_title)
        }

        ensureNotificationChannel(localized)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val notificationId = toAlarmRequestCode(entryId, daysBefore)
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val messageText = when (daysBefore) {
            7 -> localized.getString(R.string.reminder_notification_text_7d, title)
            1 -> localized.getString(R.string.reminder_notification_text_1d, title)
            0 -> localized.getString(R.string.reminder_notification_text_today, title)
            else -> localized.getString(R.string.reminder_notification_text, title)
        }

        val notification = NotificationCompat.Builder(localized, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_paw)
            .setContentTitle(localized.getString(R.string.reminder_notification_title, petName))
            .setContentText(messageText)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "pawlens_health_reminders"
        const val ACTION_SHOW_REMINDER = "com.example.ACTION_SHOW_HEALTH_REMINDER"
        const val EXTRA_ENTRY_ID = "extra_entry_id"
        const val EXTRA_PET_NAME = "extra_pet_name"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"

        fun toPositiveRequestCode(entryId: Long): Int =
            (entryId and 0x7FFFFFFFL).toInt().coerceAtLeast(1)

        /**
         * Derives a strictly positive, collision-free request code for each (entryId, daysBefore) slot.
         */
        fun toAlarmRequestCode(entryId: Long, daysBefore: Int): Int {
            val slot = when (daysBefore) {
                7 -> 1
                1 -> 2
                0 -> 3
                else -> 0
            }
            val safeBase = (entryId and 0x1FFFFFFFL).toInt()
            return (safeBase * 4 + slot).coerceAtLeast(1)
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val localized = AppLanguageStore.wrapContext(context)
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    localized.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = localized.getString(R.string.reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

object HealthReminderScheduler {
    private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
    internal val REMINDER_OFFSETS_DAYS = listOf(7, 1)
    private val ALL_ALARM_SLOTS = listOf(7, 1, 0)

    /**
     * Schedules offline inexact reminders at both 7 days and 1 day before the due date
     * (whichever are still in the future), or on the due date itself if less than 1 day away.
     * No exact-alarm permission required.
     */
    fun scheduleReminder(
        context: Context,
        entryId: Long,
        petName: String,
        title: String,
        dueDateMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (entryId <= 0L) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        cancelReminder(context, entryId)

        val scheduledTargets = mutableListOf<Pair<Int, Long>>()
        REMINDER_OFFSETS_DAYS.forEach { daysBefore ->
            val triggerAt = dueDateMillis - daysBefore * ONE_DAY_MS
            if (triggerAt > nowMillis) {
                scheduledTargets.add(daysBefore to triggerAt)
            }
        }
        if (scheduledTargets.isEmpty() && dueDateMillis > nowMillis) {
            scheduledTargets.add(0 to dueDateMillis)
        }
        if (scheduledTargets.isEmpty()) return

        HealthReminderReceiver.ensureNotificationChannel(context)
        scheduledTargets.forEach { (daysBefore, triggerAt) ->
            val pendingIntent = buildPendingIntent(context, entryId, petName, title, daysBefore) ?: return@forEach
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        }
    }

    suspend fun rescheduleAllPendingReminders(
        context: Context,
        database: AppDatabase = AppDatabase.getInstance(context),
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val petNamesById = database.petDao().getAllProfilesOnce().associate { it.id to it.name }
        val pendingEntries = database.healthEntryDao().getAllEntriesOnce()
            .filter { entry ->
                val due = entry.nextDueDate
                due != null && due > nowMillis
            }
        val localizedContext = AppLanguageStore.wrapContext(context)
        pendingEntries.forEach { entry ->
            val due = entry.nextDueDate ?: return@forEach
            val petName = petNamesById[entry.petId].orEmpty().ifBlank {
                localizedContext.getString(R.string.reminder_default_pet)
            }
            scheduleReminder(
                context = context,
                entryId = entry.id,
                petName = petName,
                title = entry.title,
                dueDateMillis = due,
                nowMillis = nowMillis
            )
        }
        return pendingEntries.size
    }

    fun cancelReminder(context: Context, entryId: Long) {
        if (entryId <= 0L) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        ALL_ALARM_SLOTS.forEach { daysBefore ->
            val pendingIntent = buildPendingIntent(context, entryId, "", "", daysBefore) ?: return@forEach
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        context: Context,
        entryId: Long,
        petName: String,
        title: String,
        daysBefore: Int
    ): PendingIntent? {
        val intent = Intent(context, HealthReminderReceiver::class.java).apply {
            action = HealthReminderReceiver.ACTION_SHOW_REMINDER
            putExtra(HealthReminderReceiver.EXTRA_ENTRY_ID, entryId)
            putExtra(HealthReminderReceiver.EXTRA_PET_NAME, petName.take(80))
            putExtra(HealthReminderReceiver.EXTRA_TITLE, title.take(120))
            putExtra(HealthReminderReceiver.EXTRA_DAYS_BEFORE, daysBefore)
        }
        return PendingIntent.getBroadcast(
            context,
            HealthReminderReceiver.toAlarmRequestCode(entryId, daysBefore),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
