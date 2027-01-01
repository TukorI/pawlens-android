package com.example.data.reminders

import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class VetCostSummary(
    val year: Int,
    val yearTotalEuro: Double,
    val allTimeTotalEuro: Double,
    val yearEntryCount: Int,
    val allTimeEntryCount: Int,
    val categoryTotalsForYear: Map<String, Double>
) {
    val hasAnyCosts: Boolean
        get() = allTimeEntryCount > 0 && allTimeTotalEuro > 0.0
}

object MedicationPlannerHelper {
    const val SCHEDULE_MORNING = "MORNING"
    const val SCHEDULE_EVENING = "EVENING"
    const val SCHEDULE_TWICE_DAILY = "TWICE_DAILY"
    const val SCHEDULE_WEEKLY = "WEEKLY"
    const val SCHEDULE_AS_NEEDED = "AS_NEEDED"

    const val SLOT_MORNING = "MORNING"
    const val SLOT_EVENING = "EVENING"
    const val SLOT_DONE = "DONE"

    val VALID_SCHEDULES: Set<String> = setOf(
        SCHEDULE_MORNING,
        SCHEDULE_EVENING,
        SCHEDULE_TWICE_DAILY,
        SCHEDULE_WEEKLY,
        SCHEDULE_AS_NEEDED
    )

    fun todayIsoDate(nowMillis: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        return fmt.format(Date(nowMillis))
    }

    fun normalizeSchedule(raw: String): String {
        val upper = raw.trim().uppercase(Locale.ROOT)
        return if (upper in VALID_SCHEDULES) upper else SCHEDULE_MORNING
    }

    fun scheduleLabel(schedule: String, isGerman: Boolean): String = when (normalizeSchedule(schedule)) {
        SCHEDULE_MORNING -> if (isGerman) "Morgens" else "Morning"
        SCHEDULE_EVENING -> if (isGerman) "Abends" else "Evening"
        SCHEDULE_TWICE_DAILY -> if (isGerman) "Morgens & Abends" else "Morning & Evening"
        SCHEDULE_WEEKLY -> if (isGerman) "Wöchentlich" else "Weekly"
        SCHEDULE_AS_NEEDED -> if (isGerman) "Bei Bedarf" else "As needed"
        else -> if (isGerman) "Morgens" else "Morning"
    }

    fun givenSlotsForDate(medication: MedicationEntity, isoDate: String): Set<String> {
        if (medication.lastGivenDate != isoDate) return emptySet()
        return medication.lastGivenSlots
            .split(",")
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun isSlotGivenOnDate(medication: MedicationEntity, slot: String, isoDate: String): Boolean {
        return slot.uppercase(Locale.ROOT) in givenSlotsForDate(medication, isoDate)
    }

    fun isMedicationCompleteForDate(medication: MedicationEntity, isoDate: String): Boolean {
        val slots = givenSlotsForDate(medication, isoDate)
        return when (normalizeSchedule(medication.schedule)) {
            SCHEDULE_TWICE_DAILY -> SLOT_MORNING in slots && SLOT_EVENING in slots
            else -> SLOT_DONE in slots || slots.isNotEmpty()
        }
    }

    fun toggleMedicationSlot(
        medication: MedicationEntity,
        slot: String,
        isoDate: String
    ): MedicationEntity {
        val normalizedSlot = slot.trim().uppercase(Locale.ROOT).ifEmpty { SLOT_DONE }
        val current = givenSlotsForDate(medication, isoDate).toMutableSet()
        if (normalizedSlot in current) {
            current.remove(normalizedSlot)
        } else {
            current.add(normalizedSlot)
        }
        return if (current.isEmpty()) {
            medication.copy(lastGivenDate = null, lastGivenSlots = "")
        } else {
            medication.copy(
                lastGivenDate = isoDate,
                lastGivenSlots = current.sorted().joinToString(",")
            )
        }
    }

    fun countScheduledProgress(
        medications: List<MedicationEntity>,
        isoDate: String
    ): Pair<Int, Int> {
        val scheduled = medications.filter { it.isActive && normalizeSchedule(it.schedule) != SCHEDULE_AS_NEEDED }
        val done = scheduled.count { isMedicationCompleteForDate(it, isoDate) }
        return done to scheduled.size
    }

    fun computeVetCostSummary(
        entries: List<HealthEntryEntity>,
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): VetCostSummary {
        val cal = Calendar.getInstance()
        var yearTotal = 0.0
        var allTimeTotal = 0.0
        var yearCount = 0
        var allTimeCount = 0
        val byCategory = mutableMapOf<String, Double>()

        for (entry in entries) {
            val cost = entry.costEuro ?: continue
            if (!cost.isFinite() || cost <= 0.0) continue
            allTimeTotal += cost
            allTimeCount++

            cal.timeInMillis = entry.timestamp
            if (cal.get(Calendar.YEAR) == currentYear) {
                yearTotal += cost
                yearCount++
                byCategory[entry.category] = (byCategory[entry.category] ?: 0.0) + cost
            }
        }

        val sortedByCategory = byCategory.entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }

        return VetCostSummary(
            year = currentYear,
            yearTotalEuro = yearTotal,
            allTimeTotalEuro = allTimeTotal,
            yearEntryCount = yearCount,
            allTimeEntryCount = allTimeCount,
            categoryTotalsForYear = sortedByCategory
        )
    }

    fun formatEuro(amount: Double, isGerman: Boolean, locale: Locale): String {
        val safe = if (amount.isFinite()) amount.coerceAtLeast(0.0) else 0.0
        return if (isGerman) {
            String.format(locale, "%.2f €", safe)
        } else {
            String.format(locale, "€%.2f", safe)
        }
    }
}
