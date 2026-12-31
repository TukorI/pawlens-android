package com.example.data.emergency

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import com.example.data.breed.BreedDatabase
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.VetContact
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

/**
 * Generates offline scannable QR codes (via bundled ZXing Core) and printable/lockscreen-ready
 * 9:16 PNG emergency pet cards without any network access or storage permissions.
 */
object EmergencyCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1920
    private const val EXPORTS_DIR_NAME = "exports"
    private const val MAX_NOTES_QR_CHARS = 140

    fun buildEmergencyQrPayload(
        pet: PetProfileEntity,
        vetContact: VetContact,
        isGerman: Boolean,
        locale: Locale = if (isGerman) Locale.GERMANY else Locale.US
    ): String {
        val speciesLabel = if (pet.species == "CAT") {
            if (isGerman) "Katze" else "Cat"
        } else {
            if (isGerman) "Hund" else "Dog"
        }
        val breedLabel = BreedDatabase.displayBreedName(pet.breed, pet.species, isGerman)
            .takeIf { it.isNotBlank() }
        val weightStr = String.format(locale, "%.1f kg", pet.weightKg)

        return buildString {
            appendLine(if (isGerman) "PAWLENS NOTFALL-STECKBRIEF" else "PAWLENS EMERGENCY CARD")
            append(if (isGerman) "Tier: " else "Pet: ")
            append(pet.name.trim())
            append(" (")
            append(speciesLabel)
            if (breedLabel != null) {
                append(", ")
                append(breedLabel)
            }
            appendLine(")")
            append(if (isGerman) "Gewicht: " else "Weight: ")
            append(weightStr)
            append(if (isGerman) " | Jahrgang: " else " | Born: ")
            appendLine(pet.birthYear)
            if (pet.chipNumber.isNotBlank()) {
                append(if (isGerman) "Chip: " else "Microchip: ")
                appendLine(pet.chipNumber.trim())
            }
            if (pet.notes.isNotBlank()) {
                val cleanNotes = pet.notes.trim().replace(Regex("\\s+"), " ")
                val clipped = if (cleanNotes.length > MAX_NOTES_QR_CHARS) {
                    cleanNotes.take(MAX_NOTES_QR_CHARS - 1).trimEnd() + "…"
                } else {
                    cleanNotes
                }
                append(if (isGerman) "Hinweis: " else "Notes: ")
                appendLine(clipped)
            }
            if (vetContact.clinicName.isNotBlank() || vetContact.phoneNumber.isNotBlank()) {
                append(if (isGerman) "Tierarzt: " else "Vet: ")
                val parts = listOfNotNull(
                    vetContact.clinicName.trim().takeIf { it.isNotBlank() },
                    vetContact.phoneNumber.trim().takeIf { it.isNotBlank() }?.let { "Tel. $it" }
                )
                appendLine(parts.joinToString(" | "))
            }
            if (vetContact.emergencyNote.isNotBlank()) {
                val cleanVetNote = vetContact.emergencyNote.trim().replace(Regex("\\s+"), " ").take(80)
                append(if (isGerman) "Notdienst: " else "Emergency: ")
                appendLine(cleanVetNote)
            }
        }.trimEnd()
    }

    fun generateQrBitmap(payload: String, sizePx: Int = 512): Bitmap {
        val safeSize = sizePx.coerceIn(128, 1024)
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.MARGIN to 2
        )
        val bitMatrix = QRCodeWriter().encode(
            payload.ifBlank { "PawLens" },
            BarcodeFormat.QR_CODE,
            safeSize,
            safeSize,
            hints
        )
        val pixels = IntArray(safeSize * safeSize)
        val darkColor = Color.rgb(18, 25, 36)
        for (y in 0 until safeSize) {
            val offset = y * safeSize
            for (x in 0 until safeSize) {
                pixels[offset + x] = if (bitMatrix.get(x, y)) darkColor else Color.WHITE
            }
        }
        return Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, safeSize, 0, 0, safeSize, safeSize)
        }
    }

    /**
     * Renders a calm, high-contrast 1080x1920 lockscreen-ready PNG card with generous top
     * clock-safe margin, pet dosing facts, vet phone number, and embedded offline QR code.
     */
    fun renderLockscreenCardBitmap(
        pet: PetProfileEntity,
        vetContact: VetContact,
        isGerman: Boolean,
        locale: Locale = if (isGerman) Locale.GERMANY else Locale.US
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep cobalt-slate lockscreen canvas (leaves top ~380px clear for system clock)
        val bgSlate = Color.rgb(22, 34, 48)
        val cardCream = Color.rgb(252, 250, 246)
        val accentRed = Color.rgb(185, 48, 44)
        val primaryInk = Color.rgb(20, 28, 38)
        val mutedInk = Color.rgb(92, 102, 114)
        val dividerColor = Color.rgb(224, 219, 210)
        val chipBg = Color.rgb(242, 237, 229)

        canvas.drawColor(bgSlate)

        // Subtle top brand line inside the clock-safe header area
        val topSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 252, 250, 246)
            textSize = 26f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            if (isGerman) "PAWLENS • TIER-NOTFALLKARTE" else "PAWLENS • EMERGENCY PET CARD",
            CARD_WIDTH / 2f,
            345f,
            topSubPaint
        )

        // Main rounded emergency card (starts at y=385 so lockscreen clock never overlaps)
        val cardLeft = 56f
        val cardTop = 385f
        val cardRight = CARD_WIDTH - 56f
        val cardBottom = CARD_HEIGHT - 88f
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardCream }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardPaint)

        // Crimson emergency header band inside the card
        val headerHeight = 132f
        val headerRect = RectF(cardLeft, cardTop, cardRight, cardTop + headerHeight)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentRed }
        canvas.drawRoundRect(headerRect, 40f, 40f, headerPaint)
        // Square off bottom corners of header band cleanly
        canvas.drawRect(cardLeft, cardTop + headerHeight - 40f, cardRight, cardTop + headerHeight, headerPaint)

        val headerEyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = 24f
            letterSpacing = 0.12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        val innerLeft = cardLeft + 44f
        val innerRight = cardRight - 44f
        val innerWidth = innerRight - innerLeft

        canvas.drawText(
            if (isGerman) "IM NOTFALL BITTE BEACHTEN" else "IN CASE OF EMERGENCY",
            innerLeft,
            cardTop + 48f,
            headerEyebrowPaint
        )
        val speciesLabel = if (pet.species == "CAT") {
            if (isGerman) "Katze" else "Cat"
        } else {
            if (isGerman) "Hund" else "Dog"
        }
        val shownBreed = BreedDatabase.displayBreedName(pet.breed, pet.species, isGerman)
            .takeIf { it.isNotBlank() }
        val titleLine = ellipsize("${pet.name.trim()} • $speciesLabel", headerTitlePaint, innerWidth)
        canvas.drawText(titleLine, innerLeft, cardTop + 104f, headerTitlePaint)

        var y = cardTop + headerHeight + 50f

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 24f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryInk
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryInk
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dividerColor
            strokeWidth = 2f
        }

        // Breed subtitle if present
        if (shownBreed != null) {
            canvas.drawText(
                ellipsize(shownBreed, bodyPaint, innerWidth),
                innerLeft,
                y,
                bodyPaint
            )
            y += 46f
        }

        // Key metrics row: Weight + Birth Year
        val colWidth = innerWidth / 2f
        canvas.drawText(if (isGerman) "GEWICHT (DOSIERUNG)" else "WEIGHT (DOSING)", innerLeft, y, labelPaint)
        canvas.drawText(if (isGerman) "GEBURTSJAHR" else "BIRTH YEAR", innerLeft + colWidth, y, labelPaint)
        y += 46f
        canvas.drawText(String.format(locale, "%.1f kg", pet.weightKg), innerLeft, y, valuePaint)
        canvas.drawText("${pet.birthYear}", innerLeft + colWidth, y, valuePaint)
        y += 32f
        canvas.drawLine(innerLeft, y, innerRight, y, dividerPaint)
        y += 44f

        // Microchip
        canvas.drawText(if (isGerman) "CHIPNUMMER / TRANSPONDER" else "MICROCHIP / TRANSPONDER", innerLeft, y, labelPaint)
        y += 44f
        val chipText = pet.chipNumber.trim().ifBlank { if (isGerman) "Nicht hinterlegt" else "Not recorded" }
        canvas.drawText(ellipsize(chipText, valuePaint, innerWidth), innerLeft, y, valuePaint)
        y += 32f
        canvas.drawLine(innerLeft, y, innerRight, y, dividerPaint)
        y += 44f

        // Medical Notes / Allergies (wrapped up to 3 lines)
        canvas.drawText(if (isGerman) "ALLERGIEN / MEDIKAMENTE / HINWEISE" else "ALLERGIES / MEDICATION / NOTES", innerLeft, y, labelPaint)
        y += 40f
        val notesText = pet.notes.trim().ifBlank {
            if (isGerman) "Keine Besonderheiten hinterlegt." else "No medical notes recorded."
        }
        val noteLines = wrapLines(notesText, bodyPaint, innerWidth, maxLines = 3)
        noteLines.forEach { line ->
            canvas.drawText(line, innerLeft, y, bodyPaint)
            y += 38f
        }
        y += 14f
        canvas.drawLine(innerLeft, y, innerRight, y, dividerPaint)
        y += 44f

        // Vet Emergency Contact Box
        val vetBoxTop = y - 16f
        val vetHasInfo = vetContact.clinicName.isNotBlank() || vetContact.phoneNumber.isNotBlank()
        val vetBoxHeight = if (vetContact.emergencyNote.isNotBlank()) 170f else 132f
        val vetBoxRect = RectF(innerLeft, vetBoxTop, innerRight, vetBoxTop + vetBoxHeight)
        val vetBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = chipBg }
        canvas.drawRoundRect(vetBoxRect, 22f, 22f, vetBoxPaint)

        val vetInnerLeft = innerLeft + 26f
        val vetInnerWidth = innerWidth - 52f
        var vy = vetBoxTop + 42f
        canvas.drawText(
            if (isGerman) "TIERARZT / NOTDIENST" else "EMERGENCY VET CONTACT",
            vetInnerLeft,
            vy,
            labelPaint
        )
        vy += 44f
        val vetPrimary = if (vetHasInfo) {
            listOfNotNull(
                vetContact.clinicName.trim().takeIf { it.isNotBlank() },
                vetContact.phoneNumber.trim().takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        } else {
            if (isGerman) "Noch kein Tierarzt im Tierpass hinterlegt" else "No vet contact saved yet"
        }
        val vetValuePaint = Paint(valuePaint).apply {
            textSize = 34f
            color = if (vetHasInfo) accentRed else mutedInk
        }
        canvas.drawText(ellipsize(vetPrimary, vetValuePaint, vetInnerWidth), vetInnerLeft, vy, vetValuePaint)
        if (vetContact.emergencyNote.isNotBlank()) {
            vy += 40f
            canvas.drawText(
                ellipsize(vetContact.emergencyNote.trim(), bodyPaint, vetInnerWidth),
                vetInnerLeft,
                vy,
                bodyPaint
            )
        }

        y = vetBoxTop + vetBoxHeight + 36f

        // Centered QR code box at bottom of card
        val qrPayload = buildEmergencyQrPayload(pet, vetContact, isGerman, locale)
        val availableHeightForQr = (cardBottom - 84f - y).toInt().coerceIn(240, 420)
        val qrBitmap = generateQrBitmap(qrPayload, sizePx = availableHeightForQr)
        try {
            val qrLeft = (CARD_WIDTH - availableHeightForQr) / 2f
            val qrFramePad = 14f
            val frameRect = RectF(
                qrLeft - qrFramePad,
                y - qrFramePad,
                qrLeft + availableHeightForQr + qrFramePad,
                y + availableHeightForQr + qrFramePad
            )
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = dividerColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(frameRect, 20f, 20f, whitePaint)
            canvas.drawRoundRect(frameRect, 20f, 20f, borderPaint)
            canvas.drawBitmap(qrBitmap, qrLeft, y, null)
        } finally {
            qrBitmap.recycle()
        }

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedInk
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            if (isGerman) "QR-Code scannen für alle Notfalldaten (100 % offline)"
            else "Scan QR code for all emergency facts (100% offline)",
            CARD_WIDTH / 2f,
            cardBottom - 26f,
            captionPaint
        )

        return bitmap
    }

    suspend fun saveCardPngToUri(
        context: Context,
        targetUri: Uri,
        pet: PetProfileEntity,
        vetContact: VetContact,
        isGerman: Boolean,
        locale: Locale = if (isGerman) Locale.GERMANY else Locale.US
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val bitmap = renderLockscreenCardBitmap(pet, vetContact, isGerman, locale)
        try {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        if (isGerman) "Zieldatei konnte nicht zum Schreiben geöffnet werden."
                        else "Could not open target file for writing."
                    )
                )
            out.use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    if (isGerman) "PNG konnte nicht komprimiert werden." else "Could not encode PNG."
                }
                stream.flush()
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun writeCardPngToShareCache(
        context: Context,
        pet: PetProfileEntity,
        vetContact: VetContact,
        isGerman: Boolean,
        locale: Locale = if (isGerman) Locale.GERMANY else Locale.US
    ): Result<File> = withContext(Dispatchers.IO) {
        val bitmap = renderLockscreenCardBitmap(pet, vetContact, isGerman, locale)
        try {
            val exportsDir = File(context.cacheDir, EXPORTS_DIR_NAME).apply { mkdirs() }
            val safeName = pet.name.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "Pet" }
            val prefix = if (isGerman) "PawLens_Notfallkarte_" else "PawLens_EmergencyCard_"
            val outFile = File(exportsDir, "$prefix$safeName.png")
            FileOutputStream(outFile).use { stream ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    if (isGerman) "PNG konnte nicht erstellt werden." else "Could not create PNG."
                }
                stream.flush()
            }
            Result.success(outFile)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            bitmap.recycle()
        }
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (text.isEmpty() || paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        val avail = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(0f)
        val count = paint.breakText(text, true, avail, null)
        return text.take(count).trimEnd() + ellipsis
    }

    private fun wrapLines(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.replace(Regex("\\s+"), " ").trim().split(" ").filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        for (i in words.indices) {
            val word = words[i]
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (lines.size == maxLines - 1) {
                    val remaining = (listOf(current.toString()) + words.subList(i, words.size))
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    lines.add(ellipsize(remaining, paint, maxWidth))
                    return lines
                }
                if (current.isNotEmpty()) {
                    lines.add(current.toString())
                    current = StringBuilder(ellipsize(word, paint, maxWidth))
                } else {
                    lines.add(ellipsize(word, paint, maxWidth))
                    current = StringBuilder()
                }
            }
        }
        if (current.isNotEmpty() && lines.size < maxLines) {
            lines.add(ellipsize(current.toString(), paint, maxWidth))
        }
        return lines
    }
}
