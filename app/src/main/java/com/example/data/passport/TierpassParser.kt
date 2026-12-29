package com.example.data.passport

import com.example.data.breed.BreedDatabase
import com.example.model.PetSpecies
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Parses German / EU pet passport & vaccination card text (from offline Tesseract OCR)
 * and merges structured JSON results from optional Vision AI providers.
 */
object TierpassParser {

    private data class VaccinePattern(
        val keywords: List<String>,
        val category: String,
        val defaultTitle: String
    )

    private val vaccinePatterns = listOf(
        VaccinePattern(
            keywords = listOf("tollwut", "rabies", "rabisin", "nobivac r", "versiguard"),
            category = "IMPFUNG",
            defaultTitle = "Tollwut-Impfung"
        ),
        VaccinePattern(
            keywords = listOf("shppi", "shp", "staupe", "parvo", "hepatitis", "virbagen canis"),
            category = "IMPFUNG",
            defaultTitle = "Kombi-Impfung (SHPPi)"
        ),
        VaccinePattern(
            keywords = listOf("leptospirose", "lepto", "nobivac l4", " l4 "),
            category = "IMPFUNG",
            defaultTitle = "Leptospirose-Impfung (L4)"
        ),
        VaccinePattern(
            keywords = listOf("zwingerhusten", "bordetella", "parainfluenza", "bbpi", "nobivac kc"),
            category = "IMPFUNG",
            defaultTitle = "Zwingerhusten-Impfung"
        ),
        VaccinePattern(
            keywords = listOf("katzenschnupfen", "katzenseuche", "rcp", "purevax", "feligen", "versifel"),
            category = "IMPFUNG",
            defaultTitle = "Katzenschnupfen / -seuche (RCP)"
        ),
        VaccinePattern(
            keywords = listOf("felv", "leukose", "leukämie"),
            category = "IMPFUNG",
            defaultTitle = "Leukose-Impfung (FeLV)"
        ),
        VaccinePattern(
            keywords = listOf("wurmkur", "entwurmung", "echinococcus", "bandwurm", "milbemax", "drontal", "panacur"),
            category = "WURMKUR",
            defaultTitle = "Wurmkur / Entwurmung"
        ),
        VaccinePattern(
            keywords = listOf("allgemeinuntersuchung", "gesundheitscheck", "klinische untersuchung", "zahnstein"),
            category = "TIERARZT",
            defaultTitle = "Tierärztliche Untersuchung"
        )
    )

    private val boilerplateNameWords = setOf(
        "eu", "heimtierausweis", "eu-heimtierausweis", "tierpass", "impfpass",
        "pet passport", "passport", "tierhalter", "besitzer", "owner",
        "vorname", "adresse", "anschrift", "tierarzt", "unterschrift",
        "beschreibung", "description", "animal", "tier", "deutschland", "germany"
    )

    private val isoChipRegex = Regex("""(?<!\d)(\d[\d\s\-]{13,20}\d)(?!\d)""")
    private val dateRegex = Regex("""\b(\d{1,2}\s*[./-]\s*\d{1,2}\s*[./-]\s*\d{2,4}|\d{4}-\d{2}-\d{2})\b""")
    private val weightRegex = Regex("""(?i)\b(\d{1,3}(?:[.,]\d{1,2})?)\s*kg\b""")

    fun parseOcrText(
        rawText: String,
        nowMillis: Long = System.currentTimeMillis(),
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): ParsedTierpassResult {
        val cleanedLines = rawText
            .lines()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotBlank() }

        if (cleanedLines.isEmpty()) {
            return ParsedTierpassResult(rawOcrText = rawText.trim(), source = TierpassScanSource.LOCAL_OCR)
        }

        val fullLower = cleanedLines.joinToString("\n").lowercase(Locale.GERMANY)
        val species = detectSpecies(fullLower)
        val chipNumber = extractChipNumber(cleanedLines)
        val petName = extractPetName(cleanedLines)
        val breed = extractBreed(cleanedLines, fullLower, species)
        val birthYear = extractBirthYear(cleanedLines, currentYear)
        val weightKg = extractWeight(cleanedLines)
        val entries = extractHealthEntries(cleanedLines, nowMillis, currentYear)

        return ParsedTierpassResult(
            petName = petName,
            species = species,
            breed = breed,
            birthYear = birthYear,
            chipNumber = chipNumber,
            weightKg = weightKg,
            notes = if (rawText.isNotBlank()) "Aus Tierpass-Foto eingelesen" else "",
            entries = entries,
            rawOcrText = rawText.trim(),
            source = TierpassScanSource.LOCAL_OCR
        )
    }

    fun parseVisionPassportJson(
        modelText: String,
        ocrFallback: ParsedTierpassResult,
        providerLabel: String,
        nowMillis: Long = System.currentTimeMillis(),
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): ParsedTierpassResult {
        val jsonObj = extractJsonObject(modelText) ?: return ocrFallback.copy(
            source = TierpassScanSource.LOCAL_OCR_FALLBACK,
            providerLabel = providerLabel,
            warningMessage = "$providerLabel lieferte kein lesbares JSON – Offline-OCR-Daten werden verwendet."
        )

        val visionName = jsonObj.optString("petName").trim()
            .ifBlank { jsonObj.optString("name").trim() }
        val rawSpecies = jsonObj.optString("species").trim().lowercase(Locale.GERMANY)
        val visionSpecies = when {
            rawSpecies.contains("katz") || rawSpecies.contains("cat") || rawSpecies.contains("felis") -> "CAT"
            rawSpecies.contains("hund") || rawSpecies.contains("dog") || rawSpecies.contains("canis") -> "DOG"
            else -> ocrFallback.species
        }
        val visionBreed = jsonObj.optString("breed").trim()
        val parsedBirthYear = jsonObj.optInt("birthYear", -1).takeIf { it in 1990..currentYear }
            ?: extractYearFromIsoOrDisplay(jsonObj.optString("birthDate"), currentYear)
        val visionChip = normalizeChipDigits(jsonObj.optString("chipNumber").trim())
        val visionWeight = jsonObj.optDouble("weightKg", Double.NaN)
            .takeIf { !it.isNaN() && it.isFinite() && it in 0.1..150.0 }

        val parsedEntries = parseVisionEntries(jsonObj.optJSONArray("entries"), nowMillis, currentYear)
        val mergedEntries = mergeHealthEntries(primary = parsedEntries, secondary = ocrFallback.entries)

        val resolvedName = visionName.ifBlank { ocrFallback.petName }
        val resolvedBreed = visionBreed.ifBlank { ocrFallback.breed }
        val resolvedBirthYear = parsedBirthYear ?: ocrFallback.birthYear
        val resolvedChip = when {
            visionChip.length == 15 -> visionChip
            ocrFallback.chipNumber.length == 15 -> ocrFallback.chipNumber
            else -> visionChip.ifBlank { ocrFallback.chipNumber }
        }
        val resolvedWeight = visionWeight ?: ocrFallback.weightKg

        return ParsedTierpassResult(
            petName = resolvedName,
            species = visionSpecies,
            breed = resolvedBreed,
            birthYear = resolvedBirthYear,
            chipNumber = resolvedChip,
            weightKg = resolvedWeight,
            notes = jsonObj.optString("notes").trim().ifBlank { ocrFallback.notes },
            entries = mergedEntries,
            rawOcrText = ocrFallback.rawOcrText,
            source = TierpassScanSource.COMBINED_OCR_AND_VISION,
            providerLabel = providerLabel
        )
    }

    private fun detectSpecies(fullLower: String): String {
        val catSignals = listOf("katze", "felis", "cat", "kater", "kätzin", "europäisch kurzhaar", "bkh", "maine coon")
        val dogSignals = listOf("hund", "canis", "dog", "rüde", "hündin", "retriever", "schäferhund", "dackel", "pudel")
        val catScore = catSignals.count { fullLower.contains(it) }
        val dogScore = dogSignals.count { fullLower.contains(it) }
        return if (catScore > dogScore) "CAT" else "DOG"
    }

    private fun extractChipNumber(lines: List<String>): String {
        // Prioritize lines explicitly mentioning transponder/chip/mikrochip
        val prioritized = lines.sortedByDescending { line ->
            val l = line.lowercase(Locale.GERMANY)
            if (l.contains("chip") || l.contains("transponder") || l.contains("mikro")) 1 else 0
        }
        for (line in prioritized) {
            for (match in isoChipRegex.findAll(line)) {
                val digits = match.value.filter { it.isDigit() }
                if (digits.length == 15) return digits
            }
        }
        // Fallback: accept 14-16 digit transponder fragments cleanly
        for (line in prioritized) {
            for (match in isoChipRegex.findAll(line)) {
                val digits = match.value.filter { it.isDigit() }
                if (digits.length in 14..16) return digits
            }
        }
        return ""
    }

    private fun normalizeChipDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length in 10..16) digits else raw.trim()
    }

    private fun extractPetName(lines: List<String>): String {
        val labelRegex = Regex("""(?i)^(?:ii\.?\s*)?(?:rufname|tiername|name\s+des\s+tieres|name)\s*[:.\-]?\s*(.*)$""")
        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.GERMANY)
            if (lower.contains("tierhalter") || lower.contains("owner") || lower.contains("tierarzt") || lower.contains("praxis")) {
                continue
            }
            val match = labelRegex.find(line) ?: continue
            val inlineVal = cleanCandidateValue(match.groupValues[1])
            if (inlineVal.isNotBlank() && !isBoilerplate(inlineVal)) {
                return inlineVal
            }
            // Look at next line if label stood alone
            val nextLine = lines.getOrNull(i + 1)?.let(::cleanCandidateValue).orEmpty()
            if (nextLine.isNotBlank() && !isBoilerplate(nextLine) && nextLine.length <= 28) {
                return nextLine
            }
        }
        return ""
    }

    private fun extractBreed(lines: List<String>, fullLower: String, species: String): String {
        val breedLabelRegex = Regex("""(?i)^(?:rasse|breed)\s*[:.\-]?\s*(.+)$""")
        for (line in lines) {
            val m = breedLabelRegex.find(line)
            if (m != null) {
                val candidate = cleanCandidateValue(m.groupValues[1])
                if (candidate.isNotBlank() && !isBoilerplate(candidate)) {
                    val matched = BreedDatabase.findBreedByName(candidate)
                    return matched?.nameGerman ?: candidate
                }
            }
        }
        // Fuzzy search against built-in breed catalog
        val targetEnum = if (species == "CAT") PetSpecies.CAT else PetSpecies.DOG
        val catalogMatch = BreedDatabase.breeds
            .filter { it.species == targetEnum }
            .firstOrNull { breed ->
                val nameLower = breed.nameGerman.lowercase(Locale.GERMANY)
                nameLower.length >= 4 && fullLower.contains(nameLower)
            }
        return catalogMatch?.nameGerman.orEmpty()
    }

    private fun extractBirthYear(lines: List<String>, currentYear: Int): Int? {
        val birthKeywords = listOf("geburt", "geb.", "geboren", "wurfdatum", "birth")
        for (i in lines.indices) {
            val lower = lines[i].lowercase(Locale.GERMANY)
            if (birthKeywords.any { lower.contains(it) }) {
                val window = listOfNotNull(lines[i], lines.getOrNull(i + 1)).joinToString(" ")
                val dates = extractDatesFromText(window, currentYear)
                if (dates.isNotEmpty()) {
                    val cal = Calendar.getInstance().apply { timeInMillis = dates.first() }
                    val year = cal.get(Calendar.YEAR)
                    if (year in 1990..currentYear) return year
                }
                val yearOnly = Regex("""\b(199\d|20[0-3]\d)\b""").find(window)?.groupValues?.get(1)?.toIntOrNull()
                if (yearOnly != null && yearOnly in 1990..currentYear) return yearOnly
            }
        }
        return null
    }

    private fun extractWeight(lines: List<String>): Double? {
        for (line in lines) {
            val match = weightRegex.find(line) ?: continue
            val parsed = match.groupValues[1].replace(',', '.').toDoubleOrNull()
            if (parsed != null && parsed in 0.2..150.0) return parsed
        }
        return null
    }

    private fun extractHealthEntries(
        lines: List<String>,
        nowMillis: Long,
        currentYear: Int
    ): List<ParsedPassportEntry> {
        val results = mutableListOf<ParsedPassportEntry>()
        val seenKeys = mutableSetOf<String>()
        var nextTempId = 1L

        for (i in lines.indices) {
            val line = lines[i]
            val lower = " ${line.lowercase(Locale.GERMANY)} "
            val matchedPattern = vaccinePatterns.firstOrNull { pattern ->
                pattern.keywords.any { kw -> lower.contains(kw) }
            } ?: continue

            val windowText = listOfNotNull(
                line,
                lines.getOrNull(i + 1),
                lines.getOrNull(i + 2)
            ).joinToString(" | ")

            val extractedDates = extractDatesFromText(windowText, currentYear)
            val windowLower = windowText.lowercase(Locale.GERMANY)
            val hasFutureValidityHint = windowLower.contains("gültig") ||
                windowLower.contains("valid") ||
                windowLower.contains("nächst") ||
                windowLower.contains("bis ")
            val isSingleFutureDueDate = extractedDates.size == 1 &&
                extractedDates.first() > nowMillis &&
                hasFutureValidityHint
            val recordedMillis = if (isSingleFutureDueDate) {
                nowMillis
            } else {
                extractedDates.firstOrNull() ?: nowMillis
            }
            val dueMillis = if (isSingleFutureDueDate) {
                extractedDates.first()
            } else {
                extractedDates.drop(1).firstOrNull { it > recordedMillis }
                    ?: extractedDates.firstOrNull { it > nowMillis && hasFutureValidityHint }
            }

            val dayKey = formatIsoDay(recordedMillis)
            val dedupeKey = "${matchedPattern.category}:${matchedPattern.defaultTitle}:$dayKey"
            if (!seenKeys.add(dedupeKey)) continue

            val cleanNote = line.take(120)
            results += ParsedPassportEntry(
                tempId = nextTempId++,
                selected = true,
                category = matchedPattern.category,
                title = matchedPattern.defaultTitle,
                recordedDateMillis = recordedMillis,
                nextDueDateMillis = dueMillis?.let(::normalizeMorningReminderTime),
                notes = cleanNote
            )
        }
        return results
    }

    private fun parseVisionEntries(
        array: JSONArray?,
        nowMillis: Long,
        currentYear: Int
    ): List<ParsedPassportEntry> {
        if (array == null) return emptyList()
        val validCategories = setOf("IMPFUNG", "WURMKUR", "GEWICHT", "TIERARZT")
        val list = mutableListOf<ParsedPassportEntry>()
        var tempId = 1000L
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val rawCat = item.optString("category", "IMPFUNG").trim().uppercase(Locale.ROOT)
            val category = if (rawCat in validCategories) rawCat else "IMPFUNG"
            val title = item.optString("title").trim()
            if (title.isBlank()) continue

            val recordedMillis = parseFlexibleDate(item.optString("date"), currentYear) ?: nowMillis
            val dueMillis = parseFlexibleDate(item.optString("nextDueDate"), currentYear)
                ?.takeIf { it > recordedMillis }
                ?.let(::normalizeMorningReminderTime)
            val notes = item.optString("notes").trim().take(160)

            list += ParsedPassportEntry(
                tempId = tempId++,
                selected = true,
                category = category,
                title = title,
                recordedDateMillis = recordedMillis,
                nextDueDateMillis = dueMillis,
                notes = notes
            )
        }
        return list
    }

    private fun mergeHealthEntries(
        primary: List<ParsedPassportEntry>,
        secondary: List<ParsedPassportEntry>
    ): List<ParsedPassportEntry> {
        if (primary.isEmpty()) return secondary
        if (secondary.isEmpty()) return primary
        val combined = primary.toMutableList()
        val existingKeys = primary.map { "${it.category}:${it.title.lowercase(Locale.GERMANY)}:${formatIsoDay(it.recordedDateMillis)}" }.toMutableSet()
        for (item in secondary) {
            val key = "${item.category}:${item.title.lowercase(Locale.GERMANY)}:${formatIsoDay(item.recordedDateMillis)}"
            val firstWord = item.title.substringBefore(" ").trim()
            val similarTitleAlreadyPresent = combined.any {
                it.category == item.category &&
                    (it.title.equals(item.title, ignoreCase = true) ||
                        (firstWord.length >= 4 && it.title.contains(firstWord, ignoreCase = true))) &&
                    kotlin.math.abs(it.recordedDateMillis - item.recordedDateMillis) <= 3 * 86_400_000L
            }
            if (!similarTitleAlreadyPresent && existingKeys.add(key)) {
                combined += item
            }
        }
        return combined
    }

    internal fun extractDatesFromText(text: String, currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)): List<Long> {
        return dateRegex.findAll(text)
            .mapNotNull { parseFlexibleDate(it.value, currentYear) }
            .distinct()
            .toList()
    }

    internal fun parseFlexibleDate(
        raw: String,
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): Long? {
        val cleaned = raw.trim().replace(Regex("""\s*([./-])\s*"""), "$1")
        if (cleaned.isEmpty()) return null

        val patterns = listOf("dd.MM.yyyy", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd", "dd.MM.yy", "dd/MM/yy")
        for (pattern in patterns) {
            val parser = SimpleDateFormat(pattern, Locale.GERMANY).apply { isLenient = false }
            val parsed = runCatching { parser.parse(cleaned) }.getOrNull() ?: continue
            val cal = Calendar.getInstance().apply { time = parsed }
            var year = cal.get(Calendar.YEAR)
            if (pattern.endsWith("yy") && year < 100) {
                val century = (currentYear / 100) * 100
                year = century + year
                if (year > currentYear + 10) year -= 100
                cal.set(Calendar.YEAR, year)
            }
            if (year in 1990..(currentYear + 15)) {
                cal.set(Calendar.HOUR_OF_DAY, 9)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                return cal.timeInMillis
            }
        }
        return null
    }

    private fun extractYearFromIsoOrDisplay(raw: String, currentYear: Int): Int? {
        val millis = parseFlexibleDate(raw, currentYear) ?: return null
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.YEAR).takeIf { it in 1990..currentYear }
    }

    private fun normalizeMorningReminderTime(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun formatIsoDay(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(millis)
    }

    private fun cleanCandidateValue(raw: String): String {
        return raw.trim()
            .trim(':', '-', '/', '|', '.', ',')
            .replace(Regex("\\s+"), " ")
            .take(40)
    }

    private fun isBoilerplate(value: String): Boolean {
        val lower = value.lowercase(Locale.GERMANY)
        return boilerplateNameWords.any { lower == it || lower.startsWith("$it ") }
    }

    private fun extractJsonObject(modelText: String): JSONObject? {
        val cleaned = modelText
            .trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(cleaned.substring(start, end + 1)) }.getOrNull()
    }
}
