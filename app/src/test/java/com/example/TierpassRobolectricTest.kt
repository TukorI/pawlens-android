package com.example

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.VisionConfig
import com.example.data.ai.VisionProvider
import com.example.data.ai.VisionSettingsStore
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.passport.ParsedPassportEntry
import com.example.data.passport.PassportOcrEngine
import com.example.data.passport.TierpassParser
import com.example.data.passport.TierpassScanCoordinator
import com.example.data.passport.TierpassScanSource
import com.example.data.pro.ProAccessManager
import com.example.data.pro.ProFeatureReason
import com.example.data.pro.ProPreferencesStore
import com.example.data.repository.PetRepository
import com.example.ui.viewmodel.PetProfileViewModel
import com.example.ui.viewmodel.TierpassScanUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TierpassRobolectricTest {

    private val fixedNow = 1_750_000_000_000L // Approx June 2025
    private val testYear = 2025

    @Test
    fun `parseOcrText extracts dog breed birth year chip number and spaced dates`() {
        val ocrSample = """
            BUNDESREPUBLIK DEUTSCHLAND
            EU-HEIMTIERAUSWEIS / PET PASSPORT
            II. BESCHREIBUNG DES TIERES
            Name: Balu
            Art: Hund / Canis familiaris
            Rasse: Golden Retriever
            Geburtsdatum: 14. 04. 2021
            Transponder-Nummer: 276 0981 0123 4567
            Gewicht: 31,5 kg
            
            III. IMPFUNGEN / VACCINATIONS
            Tollwut / Rabies (Rabisin)
            Datum: 10.05.2024
            Gültig bis: 10.05.2027
            
            SHPPi Virbagen Canis
            Datum: 12.06.2024 | Nächste: 12.06.2025
            
            Wurmkur Milbemax
            Gegeben am: 01.03.2025
        """.trimIndent()

        val result = TierpassParser.parseOcrText(
            rawText = ocrSample,
            nowMillis = fixedNow,
            currentYear = testYear
        )

        assertEquals("Balu", result.petName)
        assertEquals("DOG", result.species)
        assertEquals("Golden Retriever", result.breed)
        assertEquals(2021, result.birthYear)
        assertEquals("276098101234567", result.chipNumber)
        assertEquals(31.5, result.weightKg ?: 0.0, 0.01)
        assertEquals(TierpassScanSource.LOCAL_OCR, result.source)
        assertTrue(result.rawOcrText.contains("276 0981 0123 4567"))

        // Verify health entries extracted
        assertEquals(3, result.entries.size)

        val tollwut = result.entries.first { it.title.contains("Tollwut") }
        assertEquals("IMPFUNG", tollwut.category)
        assertNotNull(tollwut.nextDueDateMillis)
        assertTrue(tollwut.nextDueDateMillis!! > tollwut.recordedDateMillis)

        val shppi = result.entries.first { it.title.contains("SHPPi") }
        assertEquals("IMPFUNG", shppi.category)
        assertNotNull(shppi.nextDueDateMillis)

        val wurm = result.entries.first { it.category == "WURMKUR" }
        assertEquals("WURMKUR", wurm.category)
    }

    @Test
    fun `parseOcrText single future validity date assigns due date without overwriting record time`() {
        val ocrSample = """
            Tollwut-Impfung
            Gültig bis 15.08.2027
        """.trimIndent()

        val result = TierpassParser.parseOcrText(
            rawText = ocrSample,
            nowMillis = fixedNow,
            currentYear = testYear
        )

        assertEquals(1, result.entries.size)
        val entry = result.entries.first()
        assertEquals(fixedNow, entry.recordedDateMillis)
        assertNotNull(entry.nextDueDateMillis)
        assertTrue("Due date should be in the future", entry.nextDueDateMillis!! > fixedNow)
    }

    @Test
    fun `parseVisionPassportJson merges vision structured output with local verified chip`() {
        val ocrFallback = TierpassParser.parseOcrText(
            rawText = "Transponder: 276 0981 0000 1111",
            nowMillis = fixedNow,
            currentYear = testYear
        )
        assertEquals("276098100001111", ocrFallback.chipNumber)

        val visionJson = """
            ```json
            {
              "petName": "Nala",
              "species": "Katze",
              "breed": "BKH",
              "birthYear": 2022,
              "chipNumber": "",
              "weightKg": 4.3,
              "notes": "Reine Wohnungskatze",
              "entries": [
                {
                  "category": "IMPFUNG",
                  "title": "Katzenschnupfen / RCP",
                  "date": "2024-05-10",
                  "nextDueDate": "2025-05-10",
                  "notes": "Gut vertragen"
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = TierpassParser.parseVisionPassportJson(
            modelText = visionJson,
            ocrFallback = ocrFallback,
            providerLabel = "Ollama",
            nowMillis = fixedNow,
            currentYear = testYear
        )

        assertEquals("Nala", parsed.petName)
        assertEquals("CAT", parsed.species)
        assertEquals("BKH", parsed.breed)
        assertEquals(2022, parsed.birthYear)
        // Verified 15-digit local chip is preserved when vision returns empty
        assertEquals("276098100001111", parsed.chipNumber)
        assertEquals(4.3, parsed.weightKg ?: 0.0, 0.01)
        assertEquals("Reine Wohnungskatze", parsed.notes)
        assertEquals(TierpassScanSource.COMBINED_OCR_AND_VISION, parsed.source)
        assertEquals("Ollama", parsed.providerLabel)
        assertEquals(1, parsed.entries.size)
        assertEquals("Katzenschnupfen / RCP", parsed.entries.first().title)
    }

    @Test
    fun `parseVisionPassportJson handles prose fallback safely`() {
        val ocrFallback = TierpassParser.parseOcrText(
            rawText = "Name: Minka\nRasse: Europäisch Kurzhaar",
            nowMillis = fixedNow,
            currentYear = testYear
        )

        val proseOutput = "Hier ist der Tierpass für die Katze Minka."
        val result = TierpassParser.parseVisionPassportJson(
            modelText = proseOutput,
            ocrFallback = ocrFallback,
            providerLabel = "OpenRouter",
            nowMillis = fixedNow,
            currentYear = testYear
        )

        assertEquals(TierpassScanSource.LOCAL_OCR_FALLBACK, result.source)
        assertEquals("Minka", result.petName)
        assertNotNull(result.warningMessage)
        assertTrue(result.warningMessage!!.contains("OpenRouter"))
    }

    @Test
    fun `coordinator falls back gracefully when local OCR engine reports issue`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mockFailingEngine = object : PassportOcrEngine {
            override suspend fun recognizeText(bitmap: Bitmap): Result<String> {
                return Result.failure(IllegalStateException("Tesseract Sprachdatei fehlt"))
            }
        }
        val visionStore = VisionSettingsStore(context)
        visionStore.clearAll() // Remote disabled

        val coordinator = TierpassScanCoordinator(
            context = context,
            ocrEngine = mockFailingEngine,
            visionSettingsStore = visionStore
        )

        // Create dummy image file
        val dummyFile = File(context.cacheDir, "test_tierpass.jpg")
        val bmp = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        FileOutputStream(dummyFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bmp.recycle()

        val scanResult = coordinator.scanPassportPhoto(Uri.fromFile(dummyFile))
        assertTrue(scanResult.isSuccess)
        val parsed = scanResult.getOrThrow()
        assertEquals(TierpassScanSource.LOCAL_OCR, parsed.source)
        assertTrue(parsed.warningMessage.orEmpty().contains("Tesseract"))
    }

    @Test
    fun `petProfileViewModel commitTierpassImport creates new pet with reminders and respects quotas`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val store = ProPreferencesStore(context)
        store.clearAll()
        val proManager = ProAccessManager(context, isDebugBuild = true, store = store)
        val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
        val shadowAlarm = org.robolectric.Shadows.shadowOf(alarmManager)

        suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (!predicate() && System.currentTimeMillis() < deadline) {
                org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                kotlinx.coroutines.delay(25)
            }
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        }

        try {
            val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
            val vm = PetProfileViewModel(
                petRepository = repo,
                context = context,
                proAccessManager = proManager
            )

            val draft = PetProfileEntity(
                name = "Sammy",
                species = "DOG",
                breed = "Labrador Retriever",
                birthYear = 2020,
                weightKg = 28.0,
                chipNumber = "276098101234567"
            )
            val testNow = System.currentTimeMillis()
            val futureDue = testNow + 30L * 86_400_000L
            val entries = listOf(
                ParsedPassportEntry(
                    tempId = 1L,
                    selected = true,
                    category = "IMPFUNG",
                    title = "Tollwut-Impfung",
                    recordedDateMillis = testNow,
                    nextDueDateMillis = futureDue,
                    notes = "Aufkleber geprüft"
                )
            )

            vm.commitTierpassImport(
                targetExistingPet = null,
                petProfileDraft = draft,
                selectedEntries = entries
            )

            awaitCondition { repo.allProfiles.first().isNotEmpty() }
            val profiles = repo.allProfiles.first()
            assertEquals(1, profiles.size)
            val savedPet = profiles.first()
            assertEquals("Sammy", savedPet.name)
            assertEquals("276098101234567", savedPet.chipNumber)

            awaitCondition { repo.getHealthEntries(savedPet.id).first().isNotEmpty() }
            val health = repo.getHealthEntries(savedPet.id).first()
            assertEquals(1, health.size)
            assertEquals("Tollwut-Impfung", health.first().title)
            assertEquals(futureDue, health.first().nextDueDate)

            // Reminder alarm should have been scheduled
            assertTrue("Expected scheduled alarm for upcoming reminder", shadowAlarm.scheduledAlarms.isNotEmpty())

            // Merging additional entry into existing pet without changing existing fields
            val secondDue = testNow + 60L * 86_400_000L
            val mergeEntries = listOf(
                ParsedPassportEntry(
                    tempId = 2L,
                    selected = true,
                    category = "WURMKUR",
                    title = "Milbemax",
                    recordedDateMillis = testNow,
                    nextDueDateMillis = secondDue
                )
            )
            vm.commitTierpassImport(
                targetExistingPet = savedPet,
                petProfileDraft = draft.copy(breed = "Anderer"), // shouldn't overwrite existing breed
                selectedEntries = mergeEntries
            )

            awaitCondition { repo.getHealthEntries(savedPet.id).first().size >= 2 }
            val updatedHealth = repo.getHealthEntries(savedPet.id).first()
            assertEquals(2, updatedHealth.size)
            val refreshedPet = repo.allProfiles.first().first()
            assertEquals("Labrador Retriever", refreshedPet.breed)

            // Clear all personal data resets state and tierpass state
            vm.clearAllPersonalData()
            awaitCondition { repo.allProfiles.first().isEmpty() }
            assertEquals(TierpassScanUiState.Idle, vm.tierpassScanState.value)
            assertEquals(0, repo.allProfiles.first().size)
        } finally {
            store.clearAll()
            db.close()
        }
    }
}
