package com.example.data.passport

import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedDatabaseEnglishData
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
        val defaultTitle: String,
        val defaultTitleEn: String
    ) {
        val matchers: List<Regex> = keywords.map { kw ->
            val escaped = Regex.escape(kw.trim())
            if (kw.trim().length <= 5 && kw.trim().all { it.isLetterOrDigit() }) {
                Regex("""(?i)\b$escaped\b""")
            } else {
                Regex("""(?i)$escaped""")
            }
        }

        fun title(isGerman: Boolean): String = if (isGerman) defaultTitle else defaultTitleEn
    }

    private val vaccinePatterns = listOf(
        VaccinePattern(
            keywords = listOf("tollwut", "rabies", "rabisin", "nobivac r", "nobivac rl", "versiguard"),
            category = "IMPFUNG",
            defaultTitle = "Tollwut-Impfung",
            defaultTitleEn = "Rabies vaccination"
        ),
        VaccinePattern(
            keywords = listOf(
                "shppi", "dhppi", "dhpp", "shp", "staupe", "parvo", "hepatitis",
                "virbagen canis", "eurican", "versican", "vanguard", "biocan", "nobivac dhppi"
            ),
            category = "IMPFUNG",
            defaultTitle = "Kombi-Impfung (SHPPi)",
            defaultTitleEn = "Combination vaccine (DHPPi)"
        ),
        VaccinePattern(
            keywords = listOf("leptospirose", "lepto", "nobivac l4", "l4"),
            category = "IMPFUNG",
            defaultTitle = "Leptospirose-Impfung (L4)",
            defaultTitleEn = "Leptospirosis vaccine (L4)"
        ),
        VaccinePattern(
            keywords = listOf("zwingerhusten", "bordetella", "parainfluenza", "bbpi", "nobivac kc"),
            category = "IMPFUNG",
            defaultTitle = "Zwingerhusten-Impfung",
            defaultTitleEn = "Kennel cough vaccine"
        ),
        VaccinePattern(
            keywords = listOf("katzenschnupfen", "katzenseuche", "rcp", "purevax", "feligen", "versifel", "felocell"),
            category = "IMPFUNG",
            defaultTitle = "Katzenschnupfen / -seuche (RCP)",
            defaultTitleEn = "Cat flu / enteritis (RCP)"
        ),
        VaccinePattern(
            keywords = listOf("felv", "leukose", "leukämie", "leucogen"),
            category = "IMPFUNG",
            defaultTitle = "Leukose-Impfung (FeLV)",
            defaultTitleEn = "Feline leukemia (FeLV)"
        ),
        VaccinePattern(
            keywords = listOf("wurmkur", "entwurmung", "echinococcus", "bandwurm", "milbemax", "drontal", "panacur"),
            category = "WURMKUR",
            defaultTitle = "Wurmkur / Entwurmung",
            defaultTitleEn = "Deworming"
        ),
        VaccinePattern(
            keywords = listOf("allgemeinuntersuchung", "gesundheitscheck", "klinische untersuchung", "zahnstein"),
            category = "TIERARZT",
            defaultTitle = "Tierärztliche Untersuchung",
            defaultTitleEn = "Veterinary exam"
        )
    )

    private val catSignalRegexes = listOf(
        "katze", "felis", "cat", "kater", "kätzin", "europäisch kurzhaar", "bkh", "maine coon"
    ).map { Regex("""(?i)\b${Regex.escape(it)}\b""") }

    private val dogSignalRegexes = listOf(
        "hund", "canis", "dog", "rüde", "hündin", "retriever", "schäferhund", "dackel", "pudel"
    ).map { Regex("""(?i)\b${Regex.escape(it)}\b""") }

    private val boilerplateNameWords = setOf(
        "eu", "heimtierausweis", "eu-heimtierausweis", "tierpass", "impfpass",
        "pet passport", "passport", "tierhalter", "besitzer", "owner",
        "vorname", "adresse", "anschrift", "tierarzt", "unterschrift",
        "beschreibung", "description", "animal", "tier", "deutschland", "germany",
        "name", "nom", "geschlecht", "sex", "rasse", "breed"
    )

    private val isoChipRegex = Regex("""(?<!\d)(\d[\d\s\-]{13,20}\d)(?!\d)""")
    private val ocrChipCandidateRegex = Regex("""(?<![A-Za-z0-9])([0-9OoIl|BSZ][0-9OoIl|BSZ\s\-]{13,22}[0-9OoIl|BSZ])(?![A-Za-z0-9])""")
    private val dateRegex = Regex("""\b(\d{1,2}\s*[./,\-]\s*\d{1,2}\s*[./,\-]\s*\d{2,4}|\d{4}-\d{2}-\d{2})\b""")
    private val weightRegex = Regex("""(?i)\b(\d{1,3}(?:[.,]\d{1,2})?)\s*kg\b""")

    fun parseOcrText(
        rawText: String,
        nowMillis: Long = System.currentTimeMillis(),
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        isGerman: Boolean = true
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
        val breed = extractBreed(cleanedLines, fullLower, species, isGerman)
        val birthYear = extractBirthYear(cleanedLines, currentYear)
        val weightKg = extractWeight(cleanedLines)
        val entries = extractHealthEntries(cleanedLines, nowMillis, currentYear, isGerman)

        return ParsedTierpassResult(
            petName = petName,
            species = species,
            breed = breed,
            birthYear = birthYear,
            chipNumber = chipNumber,
            weightKg = weightKg,
            notes = if (rawText.isNotBlank()) {
                if (isGerman) "Aus Tierpass-Foto eingelesen" else "Read from passport photo"
            } else "",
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
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        isGerman: Boolean = true
    ): ParsedTierpassResult {
        val jsonObj = extractJsonObject(modelText) ?: return ocrFallback.copy(
            source = TierpassScanSource.LOCAL_OCR_FALLBACK,
            providerLabel = providerLabel,
            warningMessage = if (isGerman) {
                "$providerLabel lieferte kein lesbares JSON – Offline-Texterkennung wird verwendet."
            } else {
                "$providerLabel returned unreadable JSON — using offline OCR."
            }
        )

        val visionName = jsonObj.optString("petName").trim()
            .ifBlank { jsonObj.optString("name").trim() }
        val rawSpecies = jsonObj.optString("species").trim().lowercase(Locale.GERMANY)
        val visionSpecies = when {
            rawSpecies.contains("katz") || Regex("""\bcat\b""").containsMatchIn(rawSpecies) || rawSpecies.contains("felis") -> "CAT"
            rawSpecies.contains("hund") || Regex("""\bdog\b""").containsMatchIn(rawSpecies) || rawSpecies.contains("canis") -> "DOG"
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

    /**
     * Combines multiple scanned pages from one EU pet passport (e.g., page 1 with pet details
     * and chip number, pages 2+ with vaccination stickers) into a single deduplicated review draft.
     */
    fun mergeMultiPageResults(
        existing: ParsedTierpassResult,
        addedPage: ParsedTierpassResult,
        isGerman: Boolean = true
    ): ParsedTierpassResult {
        val nextPageIndex = existing.scannedPageCount + 1
        val mergedChip = when {
            existing.chipNumber.length == 15 -> existing.chipNumber
            addedPage.chipNumber.length == 15 -> addedPage.chipNumber
            else -> existing.chipNumber.ifBlank { addedPage.chipNumber }
        }
        val mergedSpecies = when {
            existing.petName.isNotBlank() || existing.breed.isNotBlank() -> existing.species
            else -> addedPage.species
        }
        val mergedSource = when {
            existing.source == TierpassScanSource.COMBINED_OCR_AND_VISION ||
                addedPage.source == TierpassScanSource.COMBINED_OCR_AND_VISION ->
                TierpassScanSource.COMBINED_OCR_AND_VISION
            existing.source == TierpassScanSource.LOCAL_OCR_FALLBACK ||
                addedPage.source == TierpassScanSource.LOCAL_OCR_FALLBACK ->
                TierpassScanSource.LOCAL_OCR_FALLBACK
            else -> TierpassScanSource.LOCAL_OCR
        }
        val reindexedAdded = addedPage.entries.mapIndexed { idx, entry ->
            entry.copy(tempId = (existing.entries.maxOfOrNull { it.tempId } ?: 0L) + idx + 1L)
        }
        val mergedEntries = mergeHealthEntries(primary = existing.entries, secondary = reindexedAdded)

        val pageLabel = if (isGerman) "Seite" else "Page"
        val combinedRaw = buildString {
            if (existing.rawOcrText.isNotBlank()) {
                if (existing.scannedPageCount == 1 && !existing.rawOcrText.startsWith("---")) {
                    append("--- $pageLabel 1 ---\n")
                }
                append(existing.rawOcrText.trim())
            }
            if (addedPage.rawOcrText.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append("--- $pageLabel $nextPageIndex ---\n")
                append(addedPage.rawOcrText.trim())
            }
        }

        val combinedNotes = listOf(existing.notes.trim(), addedPage.notes.trim())
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" • ")

        return ParsedTierpassResult(
            petName = existing.petName.ifBlank { addedPage.petName },
            species = mergedSpecies,
            breed = existing.breed.ifBlank { addedPage.breed },
            birthYear = existing.birthYear ?: addedPage.birthYear,
            chipNumber = mergedChip,
            weightKg = existing.weightKg ?: addedPage.weightKg,
            notes = combinedNotes,
            entries = mergedEntries,
            rawOcrText = combinedRaw,
            source = mergedSource,
            providerLabel = existing.providerLabel ?: addedPage.providerLabel,
            warningMessage = addedPage.warningMessage,
            scannedPageCount = nextPageIndex
        )
    }

    private fun detectSpecies(fullLower: String): String {
        // Use word boundaries so "vaccination" or "certificate" never match "cat".
        val catScore = catSignalRegexes.count { it.containsMatchIn(fullLower) }
        val dogScore = dogSignalRegexes.count { it.containsMatchIn(fullLower) }
        return if (catScore > dogScore) "CAT" else "DOG"
    }

    private fun extractChipNumber(lines: List<String>): String {
        // Prioritize lines explicitly mentioning transponder/chip/mikrochip/ISO
        val chipLines = lines.filter { line ->
            val l = line.lowercase(Locale.GERMANY)
            l.contains("chip") || l.contains("transponder") || l.contains("mikro") || l.contains("iso")
        }
        val prioritized = chipLines + lines.filterNot { it in chipLines }

        for (line in prioritized) {
            for (match in isoChipRegex.findAll(line)) {
                val digits = match.value.filter { it.isDigit() }
                if (digits.length == 15) return digits
            }
        }

        // Safe OCR digit repair only on lines explicitly mentioning chip/transponder/mikro/iso.
        for (line in chipLines) {
            for (match in ocrChipCandidateRegex.findAll(line)) {
                val repaired = repairOcrDigits(match.value)
                if (repaired.length == 15) return repaired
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

    private fun repairOcrDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                'O', 'o' -> sb.append('0')
                'I', 'l', '|' -> sb.append('1')
                'B' -> sb.append('8')
                'S', 's' -> sb.append('5')
                'Z', 'z' -> sb.append('2')
            }
        }
        return sb.toString()
    }

    private fun normalizeChipDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length in 10..16) digits else raw.trim()
    }

    private fun extractPetName(lines: List<String>): String {
        val labelRegex = Regex(
            """(?i)^(?:(?:ii|iii|a)\.?\s*)?(?:rufname|tiername|name\s+des\s+tieres|name\s*/\s*nom|name)\s*[:.\-]?\s*(.*)$"""
        )
        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.GERMANY)
            if (lower.contains("tierhalter") || lower.contains("owner") || lower.contains("tierarzt") || lower.contains("praxis") || lower.contains("vorname")) {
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

    private fun extractBreed(
        lines: List<String>,
        fullLower: String,
        species: String,
        isGerman: Boolean
    ): String {
        val targetEnum = if (species == "CAT") PetSpecies.CAT else PetSpecies.DOG
        val breedLabelRegex = Regex("""(?i)^(?:rasse\s*/\s*breed|rasse|breed)\s*[:.\-]?\s*(.+)$""")
        for (line in lines) {
            val m = breedLabelRegex.find(line)
            if (m != null) {
                val candidate = cleanCandidateValue(m.groupValues[1])
                if (candidate.isNotBlank() && !isBoilerplate(candidate)) {
                    val matched = BreedDatabase.findBreedByName(candidate, isGerman = isGerman, species = targetEnum)
                    return matched?.nameGerman ?: candidate
                }
            }
        }
        // Fuzzy search against built-in breed catalog
        val catalogMatch = BreedDatabase.breeds
            .filter { it.species == targetEnum }
            .firstOrNull { breed ->
                val deName = breed.nameGerman.lowercase(Locale.GERMANY)
                val enTerms = BreedDatabaseEnglishData.searchTerms(breed.id).map { it.lowercase(Locale.ROOT) }
                (deName.length >= 4 && fullLower.contains(deName)) ||
                    enTerms.any { it.length >= 4 && fullLower.contains(it) }
            }
        return catalogMatch?.let { BreedDatabase.localize(it, isGerman).nameGerman }.orEmpty()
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
        currentYear: Int,
        isGerman: Boolean
    ): List<ParsedPassportEntry> {
        val results = mutableListOf<ParsedPassportEntry>()
        val seenKeys = mutableSetOf<String>()
        var nextTempId = 1L

        for (i in lines.indices) {
            val line = lines[i]
            val lower = line.lowercase(Locale.GERMANY)
            val matchedPattern = vaccinePatterns.firstOrNull { pattern ->
                pattern.matchers.any { regex -> regex.containsMatchIn(lower) }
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

            val localizedTitle = matchedPattern.title(isGerman)
            val dayKey = formatIsoDay(recordedMillis)
            val dedupeKey = "${matchedPattern.category}:$localizedTitle:$dayKey"
            if (!seenKeys.add(dedupeKey)) continue

            val cleanNote = line.take(120)
            results += ParsedPassportEntry(
                tempId = nextTempId++,
                selected = true,
                category = matchedPattern.category,
                title = localizedTitle,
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
        val normalizedSeparators = raw.trim()
            .replace(Regex("""\s*([./,\-])\s*"""), "$1")
            .replace(',', '.')
        if (normalizedSeparators.isEmpty()) return null

        // Handle explicit 2-digit year dates cleanly with an accurate century window.
        val twoDigitMatch = Regex("""^(\d{1,2})[./\-](\d{1,2})[./\-](\d{2})$""").matchEntire(normalizedSeparators)
        val candidate = if (twoDigitMatch != null) {
            val day = twoDigitMatch.groupValues[1].padStart(2, '0')
            val month = twoDigitMatch.groupValues[2].padStart(2, '0')
            val shortYear = twoDigitMatch.groupValues[3].toInt()
            var fullYear = (currentYear / 100) * 100 + shortYear
            if (fullYear > currentYear + 15) fullYear -= 100
            "$day.$month.$fullYear"
        } else {
            normalizedSeparators
        }

        val patterns = listOf("dd.MM.yyyy", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy-MM-dd")
        for (pattern in patterns) {
            val parser = SimpleDateFormat(pattern, Locale.GERMANY).apply { isLenient = false }
            val parsed = runCatching { parser.parse(candidate) }.getOrNull() ?: continue
            val cal = Calendar.getInstance().apply { time = parsed }
            val year = cal.get(Calendar.YEAR)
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
