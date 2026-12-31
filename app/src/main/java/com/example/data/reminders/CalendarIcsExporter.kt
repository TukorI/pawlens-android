package com.example.data.reminders

import android.content.Context
import android.net.Uri
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Generates RFC 5545 compliant iCalendar (.ics) files for pet vaccinations, deworming,
 * and vet appointments so users can import them into any local or self-hosted calendar app
 * (e.g. Etar, DAVx5, Nextcloud, Fossify Calendar) without cloud permissions.
 */
object CalendarIcsExporter {

    private const val EXPORTS_DIR_NAME = "exports"
    private const val CRLF = "\r\n"

    fun buildIcsForEntries(
        pet: PetProfileEntity,
        entries: List<HealthEntryEntity>,
        isGerman: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val utcStampFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val localDateFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dtStamp = utcStampFmt.format(Date(nowMillis))
        val calName = "PawLens – ${pet.name}"

        val sb = StringBuilder()
        appendFoldedLine(sb, "BEGIN:VCALENDAR")
        appendFoldedLine(sb, "VERSION:2.0")
        appendFoldedLine(sb, "PRODID:-//PawLens//Pet Health Calendar//EN")
        appendFoldedLine(sb, "CALSCALE:GREGORIAN")
        appendFoldedLine(sb, "METHOD:PUBLISH")
        appendFoldedLine(sb, "X-WR-CALNAME:${escapeText(calName)}")

        entries.forEach { entry ->
            val targetMillis = entry.nextDueDate ?: entry.timestamp
            val startCal = Calendar.getInstance().apply {
                timeInMillis = targetMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }

            val startDateStr = localDateFmt.format(startCal.time)
            val endDateStr = localDateFmt.format(endCal.time)
            val categoryLabel = localizedCategory(entry.category, isGerman)
            val summary = "${pet.name}: ${entry.title}"

            val descriptionParts = mutableListOf<String>()
            descriptionParts.add(
                if (isGerman) "Tier: ${pet.name} ($categoryLabel)"
                else "Pet: ${pet.name} ($categoryLabel)"
            )
            if (entry.notes.isNotBlank()) {
                descriptionParts.add(entry.notes.trim())
            }
            if (entry.weightValue != null) {
                val loc = if (isGerman) Locale.GERMANY else Locale.US
                val formattedW = String.format(loc, "%.1f kg", entry.weightValue)
                descriptionParts.add(if (isGerman) "Gewicht: $formattedW" else "Weight: $formattedW")
            }
            descriptionParts.add(if (isGerman) "Exportiert aus PawLens" else "Exported from PawLens")

            appendFoldedLine(sb, "BEGIN:VEVENT")
            appendFoldedLine(sb, "UID:pawlens-pet${pet.id}-entry${entry.id}@pawlens.local")
            appendFoldedLine(sb, "DTSTAMP:$dtStamp")
            appendFoldedLine(sb, "DTSTART;VALUE=DATE:$startDateStr")
            appendFoldedLine(sb, "DTEND;VALUE=DATE:$endDateStr")
            appendFoldedLine(sb, "SUMMARY:${escapeText(summary)}")
            appendFoldedLine(sb, "DESCRIPTION:${escapeText(descriptionParts.joinToString("\n"))}")
            appendFoldedLine(sb, "CATEGORIES:${escapeText(categoryLabel)}")
            if (entry.nextDueDate != null) {
                appendFoldedLine(sb, "BEGIN:VALARM")
                appendFoldedLine(sb, "ACTION:DISPLAY")
                appendFoldedLine(sb, "TRIGGER:-P1D")
                appendFoldedLine(
                    sb,
                    "DESCRIPTION:${
                        escapeText(
                            if (isGerman) "Morgen fällig: $summary" else "Due tomorrow: $summary"
                        )
                    }"
                )
                appendFoldedLine(sb, "END:VALARM")
            }
            appendFoldedLine(sb, "END:VEVENT")
        }

        appendFoldedLine(sb, "END:VCALENDAR")
        return sb.toString()
    }

    suspend fun writeIcsToShareCache(
        context: Context,
        fileName: String,
        icsContent: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "pawlens_calendar.ics" }
                .let { if (it.endsWith(".ics", ignoreCase = true)) it else "$it.ics" }
            val outFile = File(exportsDir, safeName)
            outFile.writeText(icsContent, Charsets.UTF_8)
            outFile
        }
    }

    suspend fun writeIcsToUri(
        context: Context,
        targetUri: Uri,
        icsContent: String,
        isGerman: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException(
                    if (isGerman) "Kalenderdatei konnte nicht geschrieben werden."
                    else "Could not write calendar file."
                )
            out.use { stream ->
                stream.write(icsContent.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
        }
    }

    internal fun escapeText(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("\r\n", "\n")
        .replace("\r", "\n")
        .replace("\n", "\\n")
        .replace(";", "\\;")
        .replace(",", "\\,")

    /**
     * RFC 5545 Section 3.1 line folding at max 75 UTF-8 octets per line.
     */
    internal fun appendFoldedLine(sb: StringBuilder, line: String) {
        val bytes = line.toByteArray(Charsets.UTF_8)
        if (bytes.size <= 75) {
            sb.append(line).append(CRLF)
            return
        }
        var currentLine = StringBuilder()
        var currentBytes = 0
        var maxBytes = 75
        var i = 0
        while (i < line.length) {
            val codePoint = line.codePointAt(i)
            val charCount = Character.charCount(codePoint)
            val cpStr = line.substring(i, i + charCount)
            val cpBytes = cpStr.toByteArray(Charsets.UTF_8).size
            if (currentBytes + cpBytes > maxBytes && currentLine.isNotEmpty()) {
                sb.append(currentLine).append(CRLF).append(' ')
                currentLine = StringBuilder()
                currentBytes = 1 // account for leading folding space
                maxBytes = 75
            }
            currentLine.append(cpStr)
            currentBytes += cpBytes
            i += charCount
        }
        if (currentLine.isNotEmpty()) {
            sb.append(currentLine).append(CRLF)
        }
    }

    private fun localizedCategory(category: String, isGerman: Boolean): String =
        when (category.uppercase(Locale.ROOT)) {
            "IMPFUNG" -> if (isGerman) "Impfung" else "Vaccination"
            "WURMKUR" -> if (isGerman) "Wurmkur" else "Deworming"
            "GEWICHT" -> if (isGerman) "Gewicht" else "Weight"
            "MEDIKAMENT" -> if (isGerman) "Medikament" else "Medication"
            else -> if (isGerman) "Tierarzt" else "Vet visit"
        }
}
