package com.example.data.reminders

import java.util.Calendar
import java.util.TimeZone

/**
 * Pure date math helpers for recurring health reminders (deworming, tick prevention, vaccinations).
 * Clamps month-end days safely (e.g. Jan 31 + 1 month -> Feb 28 / Feb 29) and normalizes to 09:00 local time.
 */
object RecurringReminderHelper {

    val STANDARD_INTERVAL_MONTHS: List<Int> = listOf(1, 3, 6, 12)

    fun computeNextRecurringDueDate(
        baseMillis: Long,
        intervalMonths: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        require(intervalMonths in 1..60) { "Das Intervall muss zwischen 1 und 60 Monaten liegen." }
        val baseCal = Calendar.getInstance(timeZone).apply { timeInMillis = baseMillis }
        val originalYear = baseCal.get(Calendar.YEAR)
        val originalMonth = baseCal.get(Calendar.MONTH)
        val originalDay = baseCal.get(Calendar.DAY_OF_MONTH)

        val totalMonths = originalMonth + intervalMonths
        val targetYear = originalYear + (totalMonths / 12)
        val targetMonth = totalMonths % 12

        val targetCal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, targetYear)
            set(Calendar.MONTH, targetMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            val maxDayInMonth = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, originalDay.coerceIn(1, maxDayInMonth))
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return targetCal.timeInMillis
    }

    fun formatIntervalLabel(
        months: Int,
        isGerman: Boolean = com.example.data.privacy.AppLanguageStore.isGerman()
    ): String = if (isGerman) {
        when (months) {
            1 -> "+1 Monat"
            12 -> "+1 Jahr"
            else -> "+$months Monate"
        }
    } else {
        when (months) {
            1 -> "+1 month"
            12 -> "+1 year"
            else -> "+$months months"
        }
    }
}
