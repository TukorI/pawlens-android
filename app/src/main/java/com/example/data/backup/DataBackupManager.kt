package com.example.data.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.BehaviorScanEntity
import com.example.data.local.CustomFoodEntity
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PetProfileEntity
import com.example.data.privacy.AppLanguageStore
import com.example.data.privacy.HeroBannerStore
import com.example.data.privacy.PetPhotoStore
import com.example.data.privacy.VetContact
import com.example.data.privacy.VetContactStore
import com.example.data.reminders.HealthReminderScheduler
import com.example.data.reminders.MedicationPlannerHelper
import com.example.data.repository.PetRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSummary(
    val profileCount: Int,
    val healthEntryCount: Int,
    val scanCount: Int,
    val customFoodCount: Int = 0,
    val photoCount: Int = 0,
    val medicationCount: Int = 0
)

data class BackupPreviewInfo(
    val isZip: Boolean,
    val exportedAtMillis: Long?,
    val profileCount: Int,
    val healthEntryCount: Int,
    val scanCount: Int,
    val customFoodCount: Int,
    val photoCount: Int,
    val hasVetContact: Boolean,
    val medicationCount: Int = 0
)

class DataBackupManager(
    context: Context,
    private val petRepository: PetRepository
) {
    private val appContext: Context = context.applicationContext
    private val vetStore = VetContactStore(appContext)

    suspend fun exportJsonBackup(targetUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val profiles = petRepository.getAllProfilesOnce()
            val entries = petRepository.getAllEntriesOnce()
            val scans = petRepository.getAllScansOnce()
            val customFoods = petRepository.getAllCustomFoodsOnce()
            val medications = petRepository.getAllMedicationsOnce()
            val vet = vetStore.load()

            val json = buildBackupJson(profiles, entries, scans, vet, customFoods, medications)
            val bytes = json.toString(2).toByteArray(Charsets.UTF_8)

            appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: error(
                if (AppLanguageStore.isGerman(appContext)) "Die Ausgabedatei konnte nicht geöffnet werden."
                else "Could not open the output file."
            )

            Result.success(
                BackupSummary(
                    profileCount = profiles.size,
                    healthEntryCount = entries.size,
                    scanCount = scans.size,
                    customFoodCount = customFoods.size,
                    medicationCount = medications.size
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportZipBackup(
        targetUri: Uri,
        includePhotos: Boolean = true
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        try {
            val profiles = petRepository.getAllProfilesOnce()
            val entries = petRepository.getAllEntriesOnce()
            val scans = petRepository.getAllScansOnce()
            val customFoods = petRepository.getAllCustomFoodsOnce()
            val medications = petRepository.getAllMedicationsOnce()
            val vet = vetStore.load()

            val jsonBytes = buildBackupJson(profiles, entries, scans, vet, customFoods, medications)
                .toString(2)
                .toByteArray(Charsets.UTF_8)

            val photoStore = PetPhotoStore(appContext)
            val heroStore = HeroBannerStore(appContext)
            var exportedPhotos = 0

            appContext.contentResolver.openOutputStream(targetUri)?.use { rawOut ->
                exportedPhotos = writeZipArchive(
                    outputStream = rawOut,
                    jsonBytes = jsonBytes,
                    profiles = profiles,
                    petPhotoStore = if (includePhotos) photoStore else null,
                    heroBannerStore = if (includePhotos) heroStore else null
                )
            } ?: error(
                if (AppLanguageStore.isGerman(appContext)) "Die Ausgabedatei konnte nicht geöffnet werden."
                else "Could not open the output file."
            )

            Result.success(
                BackupSummary(
                    profileCount = profiles.size,
                    healthEntryCount = entries.size,
                    scanCount = scans.size,
                    customFoodCount = customFoods.size,
                    photoCount = exportedPhotos,
                    medicationCount = medications.size
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun inspectBackup(sourceUri: Uri): Result<BackupPreviewInfo> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(appContext)
        try {
            val bytes = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                readBoundedBytes(
                    input,
                    MAX_ZIP_BACKUP_BYTES,
                    if (german) "Die Backup-Datei ist größer als 30 MB." else "The backup file is larger than 30 MB."
                )
            } ?: throw IllegalArgumentException(
                if (german) "Die ausgewählte Backup-Datei konnte nicht gelesen werden."
                else "Could not read the selected backup file."
            )

            if (isZipMagic(bytes)) {
                val contents = readZipArchive(ByteArrayInputStream(bytes), isGerman = german)
                val parsed = parseBackupJson(contents.jsonText, isGerman = german)
                val photoTotal = contents.petPhotos.size + (if (contents.heroPhotoBytes != null) 1 else 0)
                Result.success(
                    BackupPreviewInfo(
                        isZip = true,
                        exportedAtMillis = parsed.exportedAtMillis,
                        profileCount = parsed.profiles.size,
                        healthEntryCount = parsed.healthEntries.size,
                        scanCount = parsed.scans.size,
                        customFoodCount = parsed.customFoods.size,
                        photoCount = photoTotal,
                        hasVetContact = parsed.vetContact?.hasAnyInfo == true,
                        medicationCount = parsed.medications.size
                    )
                )
            } else {
                if (bytes.size > MAX_BACKUP_BYTES) {
                    throw IllegalArgumentException(
                        if (german) "Die JSON-Backup-Datei ist größer als 5 MB."
                        else "The JSON backup file is larger than 5 MB."
                    )
                }
                val parsed = parseBackupJson(String(bytes, Charsets.UTF_8), isGerman = german)
                Result.success(
                    BackupPreviewInfo(
                        isZip = false,
                        exportedAtMillis = parsed.exportedAtMillis,
                        profileCount = parsed.profiles.size,
                        healthEntryCount = parsed.healthEntries.size,
                        scanCount = parsed.scans.size,
                        customFoodCount = parsed.customFoods.size,
                        photoCount = 0,
                        hasVetContact = parsed.vetContact?.hasAnyInfo == true,
                        medicationCount = parsed.medications.size
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackupAuto(
        sourceUri: Uri,
        replaceExisting: Boolean = false
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(appContext)
        try {
            val bytes = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                readBoundedBytes(
                    input,
                    MAX_ZIP_BACKUP_BYTES,
                    if (german) "Die Backup-Datei ist größer als 30 MB." else "The backup file is larger than 30 MB."
                )
            } ?: throw IllegalArgumentException(
                if (german) "Die ausgewählte Backup-Datei konnte nicht gelesen werden."
                else "Could not read the selected backup file."
            )

            if (isZipMagic(bytes)) {
                importZipBytes(bytes, replaceExisting = replaceExisting)
            } else {
                if (bytes.size > MAX_BACKUP_BYTES) {
                    throw IllegalArgumentException(
                        if (german) "Die JSON-Backup-Datei ist größer als 5 MB."
                        else "The JSON backup file is larger than 5 MB."
                    )
                }
                val parsed = parseBackupJson(String(bytes, Charsets.UTF_8), isGerman = german)
                val summary = persistParsedBackup(parsed, replaceExisting = replaceExisting)
                Result.success(summary)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importZipBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(appContext)
        try {
            val bytes = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                readBoundedBytes(
                    input,
                    MAX_ZIP_BACKUP_BYTES,
                    if (german) "Die ZIP-Backup-Datei ist größer als 30 MB." else "The ZIP backup file is larger than 30 MB."
                )
            } ?: throw IllegalArgumentException(
                if (german) "Die ausgewählte Backup-Datei konnte nicht gelesen werden."
                else "Could not read the selected backup file."
            )
            importZipBytes(bytes)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal suspend fun importZipBytes(
        zipBytes: ByteArray,
        replaceExisting: Boolean = false
    ): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(appContext)
        try {
            val contents = readZipArchive(ByteArrayInputStream(zipBytes), isGerman = german)
            val parsed = parseBackupJson(contents.jsonText, isGerman = german)
            val petPhotoStore = PetPhotoStore(appContext)
            val heroBannerStore = HeroBannerStore(appContext)
            val (summary, oldToNewPetId) = persistParsedBackupWithMap(parsed, replaceExisting = replaceExisting)

            var restoredPhotos = 0
            for ((oldId, photoBytes) in contents.petPhotos) {
                val newId = oldToNewPetId[oldId] ?: continue
                if (petPhotoStore.savePhotoBytes(newId, photoBytes).isSuccess) {
                    restoredPhotos++
                }
            }
            contents.heroPhotoBytes?.let { heroBytes ->
                if (heroBannerStore.saveCustomPhotoBytes(heroBytes).isSuccess) {
                    restoredPhotos++
                }
            }

            Result.success(summary.copy(photoCount = restoredPhotos))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importJsonBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        val german = AppLanguageStore.isGerman(appContext)
        try {
            val rawJson = appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                val bytes = readBoundedBytes(
                    input,
                    MAX_BACKUP_BYTES,
                    if (german) "Die Backup-Datei ist größer als 5 MB." else "The backup file is larger than 5 MB."
                )
                String(bytes, Charsets.UTF_8)
            } ?: throw IllegalArgumentException(
                if (german) "Die ausgewählte Backup-Datei konnte nicht gelesen werden."
                else "Could not read the selected backup file."
            )

            val parsed = parseBackupJson(rawJson, isGerman = german)
            Result.success(persistParsedBackup(parsed))
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun persistParsedBackup(
        parsed: ParsedBackup,
        replaceExisting: Boolean = false
    ): BackupSummary {
        return persistParsedBackupWithMap(parsed, replaceExisting = replaceExisting).first
    }

    private suspend fun persistParsedBackupWithMap(
        parsed: ParsedBackup,
        replaceExisting: Boolean = false
    ): Pair<BackupSummary, Map<Long, Long>> {
        if (replaceExisting) {
            val existingEntries = petRepository.getAllEntriesOnce()
            existingEntries.forEach { HealthReminderScheduler.cancelReminder(appContext, it.id) }
            petRepository.clearAllPersonalData()
            PetPhotoStore(appContext).clearAll()
            HeroBannerStore(appContext).clearAll()
            vetStore.clear()
        }
        val oldToNewPetId = mutableMapOf<Long, Long>()
        val newPetNames = mutableMapOf<Long, String>()

        for ((oldId, profile) in parsed.profiles) {
            val newId = petRepository.saveProfile(profile.copy(id = 0))
            oldToNewPetId[oldId] = newId
            newPetNames[newId] = profile.name
        }

        var importedEntries = 0
        for (entry in parsed.healthEntries) {
            val mappedPetId = oldToNewPetId[entry.petId] ?: continue
            val newEntryId = petRepository.saveHealthEntry(entry.copy(id = 0, petId = mappedPetId))
            if (entry.nextDueDate != null) {
                val defaultPetName = if (AppLanguageStore.isGerman(appContext)) "Dein Tier" else "Your pet"
                HealthReminderScheduler.scheduleReminder(
                    context = appContext,
                    entryId = newEntryId,
                    petName = newPetNames[mappedPetId].orEmpty().ifBlank { defaultPetName },
                    title = entry.title,
                    dueDateMillis = entry.nextDueDate
                )
            }
            importedEntries++
        }

        var importedScans = 0
        for (scan in parsed.scans) {
            val mappedPetId = scan.petId?.let { oldToNewPetId[it] }
            // Intentionally omit external photoUri on import to avoid dangling or untrusted file URIs.
            petRepository.saveScan(scan.copy(id = 0, petId = mappedPetId, photoUri = null))
            importedScans++
        }

        var importedCustomFoods = 0
        for (food in parsed.customFoods) {
            petRepository.saveCustomFood(food.copy(id = 0))
            importedCustomFoods++
        }

        var importedMedications = 0
        for (med in parsed.medications) {
            val mappedPetId = oldToNewPetId[med.petId] ?: continue
            petRepository.saveMedication(med.copy(id = 0, petId = mappedPetId))
            importedMedications++
        }

        parsed.vetContact?.let { if (it.hasAnyInfo) vetStore.save(it) }

        val summary = BackupSummary(
            profileCount = parsed.profiles.size,
            healthEntryCount = importedEntries,
            scanCount = importedScans,
            customFoodCount = importedCustomFoods,
            medicationCount = importedMedications
        )
        return summary to oldToNewPetId
    }

    suspend fun exportPetPassportPdf(
        targetUri: Uri,
        pet: PetProfileEntity,
        entries: List<HealthEntryEntity>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val isGerman = AppLanguageStore.isGerman(appContext)
            val locale = AppLanguageStore.resolveLocale(appContext)
            val vet = vetStore.load()
            val document = PdfDocument()
            var activePage: PdfDocument.Page? = null
            try {
                val pageWidth = 595 // A4 @ 72dpi
                val pageHeight = 842
                val margin = 42f
                val dateFmt = SimpleDateFormat(if (isGerman) "dd.MM.yyyy" else "MMM d, yyyy", locale)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(33, 62, 54)
                    textSize = 20f
                    isFakeBoldText = true
                }
                val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(33, 62, 54)
                    textSize = 13f
                    isFakeBoldText = true
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(45, 45, 45)
                    textSize = 10.5f
                }
                val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(110, 110, 110)
                    textSize = 9f
                }
                val linePaint = Paint().apply {
                    color = Color.rgb(210, 215, 212)
                    strokeWidth = 1f
                }

                var pageNumber = 1
                var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                activePage = page
                var canvas: Canvas = page.canvas
                var y = margin + 10f

                fun ensureSpace(needed: Float) {
                    if (y + needed > pageHeight - margin) {
                        document.finishPage(page)
                        activePage = null
                        pageNumber++
                        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                        activePage = page
                        canvas = page.canvas
                        y = margin + 10f
                    }
                }

                canvas.drawText(if (isGerman) "PawLens Tierpass" else "PawLens Pet Passport", margin, y, titlePaint)
                y += 18f
                canvas.drawText(
                    if (isGerman) {
                        "Erstellt am ${dateFmt.format(Date())} • Lokal auf dem Gerät erzeugt"
                    } else {
                        "Created on ${dateFmt.format(Date())} • Generated locally on device"
                    },
                    margin,
                    y,
                    mutedPaint
                )
                y += 16f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 24f

                val petPhoto: Bitmap? = PetPhotoStore(appContext).loadBitmap(pet.id)
                try {
                    val photoSize = 76f
                    val sectionTopY = y
                    if (petPhoto != null) {
                        val photoLeft = pageWidth - margin - photoSize
                        val photoTop = sectionTopY - 6f
                        val destRect = RectF(photoLeft, photoTop, photoLeft + photoSize, photoTop + photoSize)
                        val side = minOf(petPhoto.width, petPhoto.height)
                        val srcLeft = (petPhoto.width - side) / 2
                        val srcTop = (petPhoto.height - side) / 2
                        val srcRect = Rect(srcLeft, srcTop, srcLeft + side, srcTop + side)

                        val clipPath = Path().apply {
                            addRoundRect(destRect, 10f, 10f, Path.Direction.CW)
                        }
                        canvas.save()
                        canvas.clipPath(clipPath)
                        canvas.drawBitmap(petPhoto, srcRect, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                        canvas.restore()

                        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(190, 200, 194)
                            style = Paint.Style.STROKE
                            strokeWidth = 1f
                        }
                        canvas.drawRoundRect(destRect, 10f, 10f, borderPaint)
                    }

                    val maxInfoChars = if (petPhoto != null) 60 else 90
                    canvas.drawText(if (isGerman) "Tierdaten" else "Pet Details", margin, y, sectionPaint)
                    y += 18f
                    val speciesLabel = if (pet.species == "CAT") {
                        if (isGerman) "Katze" else "Cat"
                    } else {
                        if (isGerman) "Hund" else "Dog"
                    }
                    val weightStr = String.format(locale, "%.1f kg", pet.weightKg)
                    val localizedBreed = com.example.data.breed.BreedDatabase.displayBreedName(pet.breed, pet.species, isGerman)
                    val infoLines = if (isGerman) {
                        listOf(
                            "Name: ${pet.name} ($speciesLabel)",
                            "Rasse: ${localizedBreed.ifBlank { "Keine Angabe" }}",
                            "Geburtsjahr: ${pet.birthYear} • Gewicht: $weightStr",
                            "Chipnummer: ${pet.chipNumber.ifBlank { "Keine hinterlegt" }}"
                        )
                    } else {
                        listOf(
                            "Name: ${pet.name} ($speciesLabel)",
                            "Breed: ${localizedBreed.ifBlank { "Not specified" }}",
                            "Birth year: ${pet.birthYear} • Weight: $weightStr",
                            "Microchip: ${pet.chipNumber.ifBlank { "None recorded" }}"
                        )
                    }
                    infoLines.forEach { line ->
                        canvas.drawText(line.take(maxInfoChars), margin, y, bodyPaint)
                        y += 16f
                    }
                    if (pet.notes.isNotBlank()) {
                        val notesPrefix = if (isGerman) "Notizen" else "Notes"
                        canvas.drawText("$notesPrefix: ${pet.notes.replace('\n', ' ').take(maxInfoChars + 4)}", margin, y, bodyPaint)
                        y += 18f
                    }
                    if (petPhoto != null) {
                        y = maxOf(y, sectionTopY + photoSize + 6f)
                    }
                } finally {
                    petPhoto?.recycle()
                }

                if (vet.hasAnyInfo) {
                    ensureSpace(78f)
                    y += 8f
                    canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                    y += 22f
                    canvas.drawText(
                        if (isGerman) "Tierarzt & Notfallkontakt" else "Vet & Emergency Contact",
                        margin,
                        y,
                        sectionPaint
                    )
                    y += 18f
                    if (vet.clinicName.isNotBlank()) {
                        canvas.drawText(
                            "${if (isGerman) "Praxis" else "Clinic"}: ${vet.clinicName.take(80)}",
                            margin,
                            y,
                            bodyPaint
                        )
                        y += 15f
                    }
                    if (vet.phoneNumber.isNotBlank()) {
                        canvas.drawText(
                            "${if (isGerman) "Telefon" else "Phone"}: ${vet.phoneNumber.take(40)}",
                            margin,
                            y,
                            bodyPaint
                        )
                        y += 15f
                    }
                    if (vet.emergencyNote.isNotBlank()) {
                        canvas.drawText(
                            "${if (isGerman) "Hinweis" else "Note"}: ${vet.emergencyNote.replace('\n', ' ').take(90)}",
                            margin,
                            y,
                            bodyPaint
                        )
                        y += 15f
                    }
                }

                ensureSpace(58f)
                y += 10f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 22f
                canvas.drawText(
                    if (isGerman) "Gesundheitseinträge (${entries.size})" else "Health Records (${entries.size})",
                    margin,
                    y,
                    sectionPaint
                )
                y += 18f

                if (entries.isEmpty()) {
                    canvas.drawText(
                        if (isGerman) "Keine Einträge vorhanden." else "No records yet.",
                        margin,
                        y,
                        mutedPaint
                    )
                } else {
                    entries.forEach { entry ->
                        ensureSpace(46f)
                        val dateText = dateFmt.format(Date(entry.timestamp))
                        val weightPart = entry.weightValue?.let {
                            " • ${String.format(locale, "%.1f kg", it)}"
                        }.orEmpty()
                        val costPart = entry.costEuro?.takeIf { it.isFinite() && it > 0.0 }?.let {
                            " • ${MedicationPlannerHelper.formatEuro(it, isGerman, locale)}"
                        }.orEmpty()
                        val catLabel = when (entry.category.uppercase(Locale.ROOT)) {
                            "IMPFUNG" -> if (isGerman) "IMPFUNG" else "VACCINATION"
                            "WURMKUR" -> if (isGerman) "WURMKUR" else "DEWORMING"
                            "GEWICHT" -> if (isGerman) "GEWICHT" else "WEIGHT"
                            "TIERARZT" -> if (isGerman) "TIERARZT" else "VET"
                            else -> entry.category
                        }
                        val maxLineWidth = pageWidth - margin * 2
                        val maxDetailWidth = maxLineWidth - 10f
                        val headlineLine = ellipsizeToWidth(
                            "$dateText  [$catLabel] ${entry.title}$weightPart$costPart",
                            bodyPaint,
                            maxLineWidth
                        )
                        canvas.drawText(headlineLine, margin, y, bodyPaint)
                        y += 14f
                        val detailParts = buildList {
                            if (entry.notes.isNotBlank()) add(entry.notes.replace('\n', ' '))
                            entry.nextDueDate?.let {
                                add("${if (isGerman) "Fällig" else "Due"}: ${dateFmt.format(Date(it))}")
                            }
                        }
                        if (detailParts.isNotEmpty()) {
                            val detailLine = ellipsizeToWidth(
                                detailParts.joinToString(" | "),
                                mutedPaint,
                                maxDetailWidth
                            )
                            canvas.drawText(detailLine, margin + 10f, y, mutedPaint)
                            y += 14f
                        }
                        y += 6f
                    }
                }

                document.finishPage(page)
                activePage = null

                val tempFile = java.io.File(appContext.cacheDir, "passport_export_${System.currentTimeMillis()}.pdf")
                try {
                    java.io.FileOutputStream(tempFile).use { fos ->
                        document.writeTo(fos)
                        fos.flush()
                    }

                    val written = appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                        java.io.FileInputStream(tempFile).use { input -> input.copyTo(out) }
                        out.flush()
                        true
                    } ?: run {
                        if (targetUri.scheme == "file" && !targetUri.path.isNullOrBlank()) {
                            val file = java.io.File(targetUri.path.orEmpty())
                            if (file.parentFile?.exists() == true || file.parentFile?.mkdirs() == true) {
                                java.io.FileInputStream(tempFile).use { input ->
                                    java.io.FileOutputStream(file).use { out -> input.copyTo(out) }
                                }
                                true
                            } else {
                                false
                            }
                        } else {
                            false
                        }
                    }
                    if (!written) {
                        error(
                            if (AppLanguageStore.isGerman(appContext)) "Die PDF-Datei konnte nicht geschrieben werden."
                            else "Could not write the PDF file."
                        )
                    }
                } finally {
                    tempFile.delete()
                }
            } finally {
                runCatching { activePage?.let { document.finishPage(it) } }
                runCatching { document.close() }
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal data class ParsedBackup(
        val profiles: List<Pair<Long, PetProfileEntity>>,
        val healthEntries: List<HealthEntryEntity>,
        val scans: List<BehaviorScanEntity>,
        val vetContact: VetContact?,
        val customFoods: List<CustomFoodEntity> = emptyList(),
        val medications: List<MedicationEntity> = emptyList(),
        val exportedAtMillis: Long? = null
    )

    internal data class ZipBackupContents(
        val jsonText: String,
        val petPhotos: Map<Long, ByteArray>,
        val heroPhotoBytes: ByteArray?
    )

    companion object {
        const val BACKUP_FORMAT_VERSION = 1
        internal const val ZIP_JSON_ENTRY = "backup.json"
        internal const val ZIP_HERO_PHOTO_ENTRY = "photos/hero_custom.jpg"
        private val ZIP_PET_PHOTO_REGEX = Regex("^photos/pet_(\\d+)\\.jpg$")
        private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
        private const val MAX_ZIP_BACKUP_BYTES = 30 * 1024 * 1024
        private const val MAX_SINGLE_PHOTO_BYTES = 6 * 1024 * 1024
        private const val MAX_ZIP_ENTRIES = 250
        private const val MAX_PROFILES = 200
        private const val MAX_ENTRIES = 5000
        private const val MAX_SCANS = 5000
        private const val MAX_CUSTOM_FOODS = 1000
        private const val MAX_MEDICATIONS = 1000

        internal fun isZipMagic(bytes: ByteArray): Boolean {
            return bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() &&
                bytes[1] == 0x4B.toByte() &&
                (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte()) &&
                (bytes[3] == 0x04.toByte() || bytes[3] == 0x06.toByte() || bytes[3] == 0x08.toByte())
        }

        private fun readBoundedBytes(input: InputStream, maxBytes: Int, errorMsg: String): ByteArray {
            val out = ByteArrayOutputStream()
            val buf = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw IllegalArgumentException(errorMsg)
                }
                out.write(buf, 0, read)
            }
            return out.toByteArray()
        }

        internal fun writeZipArchive(
            outputStream: OutputStream,
            jsonBytes: ByteArray,
            profiles: List<PetProfileEntity>,
            petPhotoStore: PetPhotoStore?,
            heroBannerStore: HeroBannerStore?
        ): Int {
            var photoCount = 0
            ZipOutputStream(outputStream).use { zos ->
                zos.putNextEntry(ZipEntry(ZIP_JSON_ENTRY))
                zos.write(jsonBytes)
                zos.closeEntry()

                if (petPhotoStore != null) {
                    for (profile in profiles) {
                        val photoFile = petPhotoStore.getPhotoFile(profile.id) ?: continue
                        if (photoFile.length() > MAX_SINGLE_PHOTO_BYTES) continue
                        zos.putNextEntry(ZipEntry("photos/pet_${profile.id}.jpg"))
                        photoFile.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        photoCount++
                    }
                }

                if (heroBannerStore != null) {
                    val heroFile = heroBannerStore.getCustomPhotoFile()
                    if (heroFile != null && heroFile.length() <= MAX_SINGLE_PHOTO_BYTES) {
                        zos.putNextEntry(ZipEntry(ZIP_HERO_PHOTO_ENTRY))
                        heroFile.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        photoCount++
                    }
                }
                zos.finish()
            }
            return photoCount
        }

        internal fun readZipArchive(
            inputStream: InputStream,
            isGerman: Boolean = AppLanguageStore.isGerman()
        ): ZipBackupContents {
            var jsonText: String? = null
            val petPhotos = mutableMapOf<Long, ByteArray>()
            var heroBytes: ByteArray? = null
            var entryCount = 0
            var totalUncompressed = 0L

            ZipInputStream(inputStream).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ZIP_ENTRIES) {
                        throw IllegalArgumentException(
                            if (isGerman) "Das ZIP-Archiv enthält zu viele Einträge."
                            else "The ZIP archive contains too many entries."
                        )
                    }
                    val entryName = entry.name.replace('\\', '/')
                    if (entryName.startsWith("/") || entryName.contains("..")) {
                        throw IllegalArgumentException(
                            if (isGerman) "Unsicherer Pfad im ZIP-Archiv abgelehnt."
                            else "Unsafe path rejected in ZIP archive."
                        )
                    }
                    if (!entry.isDirectory) {
                        when {
                            entryName == ZIP_JSON_ENTRY -> {
                                val bytes = readBoundedBytes(
                                    zis,
                                    MAX_BACKUP_BYTES,
                                    if (isGerman) "Die backup.json im Archiv ist größer als 5 MB." else "backup.json in the archive is larger than 5 MB."
                                )
                                totalUncompressed += bytes.size
                                if (totalUncompressed > MAX_ZIP_BACKUP_BYTES) {
                                    throw IllegalArgumentException(
                                        if (isGerman) "Das entpackte Backup überschreitet 30 MB."
                                        else "The extracted backup exceeds 30 MB."
                                    )
                                }
                                jsonText = String(bytes, Charsets.UTF_8)
                            }
                            entryName == ZIP_HERO_PHOTO_ENTRY -> {
                                val bytes = readBoundedBytes(
                                    zis,
                                    MAX_SINGLE_PHOTO_BYTES,
                                    if (isGerman) "Ein Bild im Archiv ist größer als 6 MB." else "An image in the archive is larger than 6 MB."
                                )
                                totalUncompressed += bytes.size
                                if (totalUncompressed > MAX_ZIP_BACKUP_BYTES) {
                                    throw IllegalArgumentException(
                                        if (isGerman) "Das entpackte Backup überschreitet 30 MB."
                                        else "The extracted backup exceeds 30 MB."
                                    )
                                }
                                heroBytes = bytes
                            }
                            else -> {
                                val match = ZIP_PET_PHOTO_REGEX.matchEntire(entryName)
                                val oldPetId = match?.groupValues?.getOrNull(1)?.toLongOrNull()
                                if (oldPetId != null && oldPetId > 0L) {
                                    val bytes = readBoundedBytes(
                                        zis,
                                        MAX_SINGLE_PHOTO_BYTES,
                                        if (isGerman) "Ein Tierfoto im Archiv ist größer als 6 MB." else "A pet photo in the archive is larger than 6 MB."
                                    )
                                    totalUncompressed += bytes.size
                                    if (totalUncompressed > MAX_ZIP_BACKUP_BYTES) {
                                        throw IllegalArgumentException(
                                            if (isGerman) "Das entpackte Backup überschreitet 30 MB."
                                            else "The extracted backup exceeds 30 MB."
                                        )
                                    }
                                    petPhotos[oldPetId] = bytes
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            val finalJson = jsonText
                ?: throw IllegalArgumentException(
                    if (isGerman) "Im ZIP-Archiv wurde keine gültige backup.json gefunden."
                    else "No valid backup.json was found in the ZIP archive."
                )
            return ZipBackupContents(finalJson, petPhotos, heroBytes)
        }

        internal fun buildBackupJson(
            profiles: List<PetProfileEntity>,
            entries: List<HealthEntryEntity>,
            scans: List<BehaviorScanEntity>,
            vetContact: VetContact,
            customFoods: List<CustomFoodEntity> = emptyList(),
            medications: List<MedicationEntity> = emptyList()
        ): JSONObject {
            return JSONObject().apply {
                put("app", "PawLens")
                put("schemaVersion", BACKUP_FORMAT_VERSION)
                put("exportedAt", System.currentTimeMillis())
                put("vetContact", JSONObject().apply {
                    put("clinicName", vetContact.clinicName)
                    put("phoneNumber", vetContact.phoneNumber)
                    put("emergencyNote", vetContact.emergencyNote)
                })
                put("profiles", JSONArray().apply {
                    profiles.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("species", p.species)
                            put("breed", p.breed)
                            put("birthYear", p.birthYear)
                            put("weightKg", p.weightKg)
                            put("notes", p.notes)
                            put("chipNumber", p.chipNumber)
                        })
                    }
                })
                put("healthEntries", JSONArray().apply {
                    entries.forEach { e ->
                        put(JSONObject().apply {
                            put("petId", e.petId)
                            put("timestamp", e.timestamp)
                            put("category", e.category)
                            put("title", e.title)
                            put("notes", e.notes)
                            e.weightValue?.let { put("weightValue", it) }
                            e.nextDueDate?.let { put("nextDueDate", it) }
                            e.costEuro?.takeIf { it.isFinite() && it > 0.0 }?.let { put("costEuro", it) }
                        })
                    }
                })
                put("scans", JSONArray().apply {
                    scans.forEach { s ->
                        put(JSONObject().apply {
                            s.petId?.let { put("petId", it) }
                            put("petName", s.petName)
                            put("timestamp", s.timestamp)
                            put("species", s.species)
                            put("emotionTitle", s.emotionTitle)
                            put("stressLevel", s.stressLevel)
                            put("summary", s.summary)
                            put("detailedMeaning", s.detailedMeaning)
                            put("recommendations", s.recommendations)
                        })
                    }
                })
                put("customFoods", JSONArray().apply {
                    customFoods.forEach { f ->
                        put(JSONObject().apply {
                            put("name", f.name)
                            put("species", f.species)
                            put("kcalPer100g", f.kcalPer100g)
                            put("foodType", f.foodType)
                            put("notes", f.notes)
                        })
                    }
                })
                put("medications", JSONArray().apply {
                    medications.forEach { m ->
                        put(JSONObject().apply {
                            put("petId", m.petId)
                            put("name", m.name)
                            put("dosage", m.dosage)
                            put("schedule", m.schedule)
                            put("notes", m.notes)
                            m.lastGivenDate?.let { put("lastGivenDate", it) }
                            put("lastGivenSlots", m.lastGivenSlots)
                            put("isActive", m.isActive)
                        })
                    }
                })
            }
        }

        internal fun parseBackupJson(
            rawJson: String,
            isGerman: Boolean = AppLanguageStore.isGerman()
        ): ParsedBackup {
            val root = JSONObject(rawJson)
            val appName = root.optString("app")
            if (appName != "PawLens") {
                throw IllegalArgumentException(
                    if (isGerman) "Dies ist keine gültige PawLens-Backup-Datei."
                    else "This is not a valid PawLens backup file."
                )
            }
            val version = root.optInt("schemaVersion", -1)
            if (version != BACKUP_FORMAT_VERSION) {
                throw IllegalArgumentException(
                    if (isGerman) "Nicht unterstützte Backup-Version ($version)."
                    else "Unsupported backup version ($version)."
                )
            }

            val profilesArr = root.optJSONArray("profiles") ?: JSONArray()
            if (profilesArr.length() > MAX_PROFILES) {
                throw IllegalArgumentException(
                    if (isGerman) "Zu viele Profile in der Backup-Datei."
                    else "Too many profiles in the backup file."
                )
            }
            val profiles = buildList {
                for (i in 0 until profilesArr.length()) {
                    val obj = profilesArr.optJSONObject(i) ?: continue
                    val oldId = obj.optLong("id", (i + 1).toLong())
                    val name = obj.optString("name").trim().take(80)
                    if (name.isEmpty()) continue
                    val species = if (obj.optString("species") == "CAT") "CAT" else "DOG"
                    val birthYear = obj.optInt("birthYear", 2022).coerceIn(1990, 2100)
                    val weight = obj.optDouble("weightKg", 10.0).let {
                        if (it.isFinite()) it.coerceIn(0.1, 150.0) else 10.0
                    }
                    add(
                        oldId to PetProfileEntity(
                            name = name,
                            species = species,
                            breed = obj.optString("breed").trim().take(80),
                            birthYear = birthYear,
                            weightKg = weight,
                            notes = obj.optString("notes").trim().take(1000),
                            chipNumber = obj.optString("chipNumber").trim().take(40)
                        )
                    )
                }
            }

            val validCategories = setOf("IMPFUNG", "WURMKUR", "GEWICHT", "TIERARZT")
            val entriesArr = root.optJSONArray("healthEntries") ?: JSONArray()
            if (entriesArr.length() > MAX_ENTRIES) {
                throw IllegalArgumentException(
                    if (isGerman) "Zu viele Gesundheitseinträge in der Backup-Datei."
                    else "Too many health entries in the backup file."
                )
            }
            val entries = buildList {
                for (i in 0 until entriesArr.length()) {
                    val obj = entriesArr.optJSONObject(i) ?: continue
                    val petId = obj.optLong("petId", -1L)
                    if (petId <= 0L) continue
                    val category = obj.optString("category", "TIERARZT").uppercase()
                    val safeCategory = if (category in validCategories) category else "TIERARZT"
                    val title = obj.optString("title").trim().take(120).ifEmpty { if (isGerman) "Eintrag" else "Entry" }
                    val weightVal = if (obj.has("weightValue") && !obj.isNull("weightValue")) {
                        obj.optDouble("weightValue").takeIf { it.isFinite() && it in 0.1..150.0 }
                    } else null
                    val nextDue = if (obj.has("nextDueDate") && !obj.isNull("nextDueDate")) {
                        obj.optLong("nextDueDate").takeIf { it > 0L }
                    } else null
                    val costEuro = if (obj.has("costEuro") && !obj.isNull("costEuro")) {
                        obj.optDouble("costEuro").takeIf { it.isFinite() && it in 0.01..100000.0 }
                    } else null
                    add(
                        HealthEntryEntity(
                            petId = petId,
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(1L),
                            category = safeCategory,
                            title = title,
                            notes = obj.optString("notes").trim().take(1000),
                            weightValue = weightVal,
                            nextDueDate = nextDue,
                            costEuro = costEuro
                        )
                    )
                }
            }

            val scansArr = root.optJSONArray("scans") ?: JSONArray()
            if (scansArr.length() > MAX_SCANS) {
                throw IllegalArgumentException(
                    if (isGerman) "Zu viele Verhaltensscans in der Backup-Datei."
                    else "Too many behavior scans in the backup file."
                )
            }
            val scans = buildList {
                for (i in 0 until scansArr.length()) {
                    val obj = scansArr.optJSONObject(i) ?: continue
                    val petId = if (obj.has("petId") && !obj.isNull("petId")) {
                        obj.optLong("petId").takeIf { it > 0L }
                    } else null
                    add(
                        BehaviorScanEntity(
                            petId = petId,
                            petName = obj.optString("petName", if (isGerman) "Haustier" else "Pet").trim().take(80),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()).coerceAtLeast(1L),
                            species = if (obj.optString("species") == "CAT") "CAT" else "DOG",
                            emotionTitle = obj.optString("emotionTitle").trim().take(120),
                            stressLevel = obj.optInt("stressLevel", 0).coerceIn(0, 10),
                            summary = obj.optString("summary").trim().take(2000),
                            detailedMeaning = obj.optString("detailedMeaning").trim().take(2000),
                            recommendations = obj.optString("recommendations").trim().take(2000),
                            photoUri = null
                        )
                    )
                }
            }

            val validFoodSpecies = setOf("DOG", "CAT", "BOTH")
            val foodsArr = root.optJSONArray("customFoods") ?: JSONArray()
            if (foodsArr.length() > MAX_CUSTOM_FOODS) {
                throw IllegalArgumentException(
                    if (isGerman) "Zu viele eigene Futtermittel in der Backup-Datei."
                    else "Too many custom foods in the backup file."
                )
            }
            val customFoods = buildList {
                for (i in 0 until foodsArr.length()) {
                    val obj = foodsArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim().take(120)
                    if (name.isEmpty()) continue
                    val rawSpecies = obj.optString("species", "BOTH").trim().uppercase(Locale.ROOT)
                    val safeSpecies = if (rawSpecies in validFoodSpecies) rawSpecies else "BOTH"
                    val kcal = obj.optDouble("kcalPer100g", 360.0).let {
                        if (it.isFinite()) it.coerceIn(10.0, 1000.0) else 360.0
                    }
                    val rawFoodType = obj.optString("foodType", "Trockenfutter").trim().take(40).ifEmpty { "Trockenfutter" }
                    val foodType = com.example.data.food.PetFoodCatalogEnglishData.normalizeFoodType(rawFoodType)
                    add(
                        CustomFoodEntity(
                            name = name,
                            species = safeSpecies,
                            kcalPer100g = kcal,
                            foodType = foodType,
                            notes = obj.optString("notes").trim().take(500)
                        )
                    )
                }
            }

            val medsArr = root.optJSONArray("medications") ?: JSONArray()
            if (medsArr.length() > MAX_MEDICATIONS) {
                throw IllegalArgumentException(
                    if (isGerman) "Zu viele Medikamente in der Backup-Datei."
                    else "Too many medications in the backup file."
                )
            }
            val medications = buildList {
                for (i in 0 until medsArr.length()) {
                    val obj = medsArr.optJSONObject(i) ?: continue
                    val petId = obj.optLong("petId", -1L)
                    if (petId <= 0L) continue
                    val name = obj.optString("name").trim().take(80)
                    if (name.isEmpty()) continue
                    val lastGivenDate = if (obj.has("lastGivenDate") && !obj.isNull("lastGivenDate")) {
                        obj.optString("lastGivenDate").trim().take(16).ifEmpty { null }
                    } else null
                    add(
                        MedicationEntity(
                            petId = petId,
                            name = name,
                            dosage = obj.optString("dosage").trim().take(80),
                            schedule = MedicationPlannerHelper.normalizeSchedule(obj.optString("schedule", "MORNING")),
                            notes = obj.optString("notes").trim().take(300),
                            lastGivenDate = lastGivenDate,
                            lastGivenSlots = obj.optString("lastGivenSlots").trim().take(40),
                            isActive = obj.optBoolean("isActive", true)
                        )
                    )
                }
            }

            val vetObj = root.optJSONObject("vetContact")
            val vetContact = vetObj?.let {
                VetContact(
                    clinicName = it.optString("clinicName").trim().take(120),
                    phoneNumber = VetContactStore.sanitizePhone(it.optString("phoneNumber")),
                    emergencyNote = it.optString("emergencyNote").trim().take(300)
                )
            }

            val exportedAt = root.optLong("exportedAt", 0L).takeIf { it > 0L }
            return ParsedBackup(
                profiles = profiles,
                healthEntries = entries,
                scans = scans,
                vetContact = vetContact,
                customFoods = customFoods,
                medications = medications,
                exportedAtMillis = exportedAt
            )
        }

        private fun ellipsizeToWidth(text: String, paint: Paint, maxWidth: Float): String {
            if (text.isEmpty() || maxWidth <= 0f) return text
            if (paint.measureText(text) <= maxWidth) return text
            val ellipsis = "…"
            val ellipsisWidth = paint.measureText(ellipsis)
            val available = (maxWidth - ellipsisWidth).coerceAtLeast(0f)
            val count = paint.breakText(text, true, available, null)
            return if (count <= 0) ellipsis else text.substring(0, count).trimEnd() + ellipsis
        }
    }
}
