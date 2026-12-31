package com.example.data.passport

enum class TierpassScanSource(val labelDe: String, val labelEn: String) {
    LOCAL_OCR("Offline-OCR (Tesseract)", "Offline OCR (Tesseract)"),
    COMBINED_OCR_AND_VISION("Kombi: Offline-OCR + Vision", "Hybrid: Offline OCR + Vision"),
    LOCAL_OCR_FALLBACK("Offline-OCR (Vision-Rückfall)", "Offline OCR (Vision fallback)");

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
}

data class ParsedPassportEntry(
    val tempId: Long,
    val selected: Boolean = true,
    val category: String, // "IMPFUNG", "WURMKUR", "GEWICHT", "TIERARZT"
    val title: String,
    val recordedDateMillis: Long,
    val nextDueDateMillis: Long? = null,
    val notes: String = ""
)

data class ParsedTierpassResult(
    val petName: String = "",
    val species: String = "DOG", // "DOG" or "CAT"
    val breed: String = "",
    val birthYear: Int? = null,
    val chipNumber: String = "",
    val weightKg: Double? = null,
    val notes: String = "",
    val entries: List<ParsedPassportEntry> = emptyList(),
    val rawOcrText: String = "",
    val source: TierpassScanSource = TierpassScanSource.LOCAL_OCR,
    val providerLabel: String? = null,
    val warningMessage: String? = null,
    val scannedPageCount: Int = 1
)
