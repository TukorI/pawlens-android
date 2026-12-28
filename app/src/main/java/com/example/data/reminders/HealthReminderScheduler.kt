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

class HealthReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SHOW_REMINDER) return
        val entryId = intent.getLongExtra(EXTRA_ENTRY_ID, 0L)
        val petName = intent.getStringExtra(EXTRA_PET_NAME).orEmpty().ifBlank {
            context.getString(R.string.reminder_default_pet)
        }
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank {
            context.getString(R.string.reminder_default_title)
        }

        ensureNotificationChannel(context)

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
        val notificationId = toPositiveRequestCode(entryId)
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_paw)
            .setContentTitle(context.getString(R.string.reminder_notification_title, petName))
            .setContentText(context.getString(R.string.reminder_notification_text, title))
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

        fun toPositiveRequestCode(entryId: Long): Int =
            (entryId and 0x7FFFFFFFL).toInt().coerceAtLeast(1)

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

object HealthReminderScheduler {
    private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

    /**
     * Schedules an offline inexact reminder (one day before due date if in the future,
     * otherwise on the due date itself). No exact-alarm permission required.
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
        val triggerAt = when {
            dueDateMillis - ONE_DAY_MS > nowMillis -> dueDateMillis - ONE_DAY_MS
            dueDateMillis > nowMillis -> dueDateMillis
            else -> return
        }

        HealthReminderReceiver.ensureNotificationChannel(context)
        val pendingIntent = buildPendingIntent(context, entryId, petName, title) ?: return
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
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
        pendingEntries.forEach { entry ->
            val due = entry.nextDueDate ?: return@forEach
            val petName = petNamesById[entry.petId].orEmpty().ifBlank {
                context.getString(R.string.reminder_default_pet)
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
        val pendingIntent = buildPendingIntent(context, entryId, "", "") ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun buildPendingIntent(
        context: Context,
        entryId: Long,
        petName: String,
        title: String
    ): PendingIntent? {
        val intent = Intent(context, HealthReminderReceiver::class.java).apply {
            action = HealthReminderReceiver.ACTION_SHOW_REMINDER
            putExtra(HealthReminderReceiver.EXTRA_ENTRY_ID, entryId)
            putExtra(HealthReminderReceiver.EXTRA_PET_NAME, petName.take(80))
            putExtra(HealthReminderReceiver.EXTRA_TITLE, title.take(120))
        }
        return PendingIntent.getBroadcast(
            context,
            HealthReminderReceiver.toPositiveRequestCode(entryId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
