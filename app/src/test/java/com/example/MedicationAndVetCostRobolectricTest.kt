package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.DataBackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PetProfileEntity
import com.example.data.reminders.MedicationPlannerHelper
import com.example.data.repository.PetRepository
import com.example.ui.viewmodel.PetProfileViewModel
import kotlinx.coroutines.delay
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
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MedicationAndVetCostRobolectricTest {

    private suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            delay(25)
        }
        ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
    }

    @Test
    fun `medicationPlannerHelper handles daily, twice-daily, next-day reset and progress counts`() {
        val today = "2026-05-10"
        val tomorrow = "2026-05-11"

        val morningMed = MedicationEntity(
            id = 1,
            petId = 1,
            name = "Apoquel",
            dosage = "5.4 mg",
            schedule = MedicationPlannerHelper.SCHEDULE_MORNING
        )
        val twiceDailyMed = MedicationEntity(
            id = 2,
            petId = 1,
            name = "Vetmedin",
            dosage = "½ Tablette",
            schedule = MedicationPlannerHelper.SCHEDULE_TWICE_DAILY
        )
        val asNeededMed = MedicationEntity(
            id = 3,
            petId = 1,
            name = "Augentropfen",
            dosage = "1 Tropfen",
            schedule = MedicationPlannerHelper.SCHEDULE_AS_NEEDED
        )

        // Initially 0 of 2 scheduled medications done (AS_NEEDED excluded from denominator)
        assertEquals(0 to 2, MedicationPlannerHelper.countScheduledProgress(listOf(morningMed, twiceDailyMed, asNeededMed), today))

        // Toggle morningMed DONE
        val morningDone = MedicationPlannerHelper.toggleMedicationSlot(morningMed, MedicationPlannerHelper.SLOT_DONE, today)
        assertTrue(MedicationPlannerHelper.isMedicationCompleteForDate(morningDone, today))
        assertFalse(MedicationPlannerHelper.isMedicationCompleteForDate(morningDone, tomorrow))
        assertEquals(1 to 2, MedicationPlannerHelper.countScheduledProgress(listOf(morningDone, twiceDailyMed, asNeededMed), today))

        // Toggle twiceDailyMed MORNING only -> not yet complete
        val twiceMorningOnly = MedicationPlannerHelper.toggleMedicationSlot(twiceDailyMed, MedicationPlannerHelper.SLOT_MORNING, today)
        assertTrue(MedicationPlannerHelper.isSlotGivenOnDate(twiceMorningOnly, MedicationPlannerHelper.SLOT_MORNING, today))
        assertFalse(MedicationPlannerHelper.isSlotGivenOnDate(twiceMorningOnly, MedicationPlannerHelper.SLOT_EVENING, today))
        assertFalse(MedicationPlannerHelper.isMedicationCompleteForDate(twiceMorningOnly, today))
        assertEquals(1 to 2, MedicationPlannerHelper.countScheduledProgress(listOf(morningDone, twiceMorningOnly, asNeededMed), today))

        // Toggle twiceDailyMed EVENING -> now complete (2/2)
        val twiceComplete = MedicationPlannerHelper.toggleMedicationSlot(twiceMorningOnly, MedicationPlannerHelper.SLOT_EVENING, today)
        assertTrue(MedicationPlannerHelper.isMedicationCompleteForDate(twiceComplete, today))
        assertEquals(2 to 2, MedicationPlannerHelper.countScheduledProgress(listOf(morningDone, twiceComplete, asNeededMed), today))

        // Next day automatically resets to 0/2
        assertEquals(0 to 2, MedicationPlannerHelper.countScheduledProgress(listOf(morningDone, twiceComplete, asNeededMed), tomorrow))

        // Unchecking last remaining slot clears lastGivenDate
        val uncheckedMorning = MedicationPlannerHelper.toggleMedicationSlot(morningDone, MedicationPlannerHelper.SLOT_DONE, today)
        assertNull(uncheckedMorning.lastGivenDate)
        assertEquals("", uncheckedMorning.lastGivenSlots)
    }

    @Test
    fun `computeVetCostSummary aggregates yearly vs all-time totals and ignores invalid costs`() {
        fun millisForYear(year: Int): Long = Calendar.getInstance().apply {
            clear()
            set(year, Calendar.MARCH, 15, 10, 0, 0)
        }.timeInMillis

        val entries = listOf(
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "IMPFUNG", title = "Tollwut", costEuro = 65.50),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "TIERARZT", title = "Zahncheck", costEuro = 120.00),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "TIERARZT", title = "Blutbild", costEuro = 80.00),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2025), category = "WURMKUR", title = "Vorjahr", costEuro = 25.00),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "GEWICHT", title = "Ohne Kosten", costEuro = null),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "TIERARZT", title = "Nullwert", costEuro = 0.0),
            HealthEntryEntity(petId = 1, timestamp = millisForYear(2026), category = "TIERARZT", title = "Negativ", costEuro = -15.0)
        )

        val summary = MedicationPlannerHelper.computeVetCostSummary(entries, currentYear = 2026)
        assertTrue(summary.hasAnyCosts)
        assertEquals(2026, summary.year)
        assertEquals(265.50, summary.yearTotalEuro, 0.001)
        assertEquals(3, summary.yearEntryCount)
        assertEquals(290.50, summary.allTimeTotalEuro, 0.001)
        assertEquals(4, summary.allTimeEntryCount)

        // Category breakdown sorted descending (TIERARZT 200.00 > IMPFUNG 65.50)
        assertEquals(listOf("TIERARZT", "IMPFUNG"), summary.categoryTotalsForYear.keys.toList())
        assertEquals(200.00, summary.categoryTotalsForYear["TIERARZT"] ?: 0.0, 0.001)
        assertEquals(65.50, summary.categoryTotalsForYear["IMPFUNG"] ?: 0.0, 0.001)

        // Formatting DE vs EN
        assertEquals("65,50 €", MedicationPlannerHelper.formatEuro(65.5, isGerman = true, locale = Locale.GERMANY))
        assertEquals("€65.50", MedicationPlannerHelper.formatEuro(65.5, isGerman = false, locale = Locale.US))
        assertEquals("€0.00", MedicationPlannerHelper.formatEuro(Double.NaN, isGerman = false, locale = Locale.US))
    }

    @Test
    fun `petProfileViewModel persists medications, toggles slots, cascades pet delete and saves vet costs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao(), db.medicationDao())
            val vm = PetProfileViewModel(repo, context)

            val petId = repo.saveProfile(PetProfileEntity(name = "Rocky", species = "DOG", breed = "Boxer", weightKg = 30.0))
            val pet = repo.allProfiles.first().first { it.id == petId }
            vm.selectPet(pet)

            // Save medication and toggle slot
            vm.saveMedication(
                MedicationEntity(
                    petId = petId,
                    name = "Vetmedin",
                    dosage = "5 mg",
                    schedule = MedicationPlannerHelper.SCHEDULE_TWICE_DAILY,
                    notes = "Vor dem Fressen"
                )
            )
            awaitCondition { repo.getAllMedicationsOnce().size == 1 }
            val savedMed = repo.getAllMedicationsOnce().first()
            assertEquals("Vetmedin", savedMed.name)

            val today = MedicationPlannerHelper.todayIsoDate()
            vm.toggleMedicationSlot(savedMed, MedicationPlannerHelper.SLOT_MORNING, isoDate = today)
            awaitCondition {
                repo.getAllMedicationsOnce().first().lastGivenSlots.contains(MedicationPlannerHelper.SLOT_MORNING)
            }
            val toggled = repo.getAllMedicationsOnce().first()
            assertEquals(today, toggled.lastGivenDate)
            assertTrue(MedicationPlannerHelper.isSlotGivenOnDate(toggled, MedicationPlannerHelper.SLOT_MORNING, today))

            // Save health entry with costEuro
            vm.addHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = System.currentTimeMillis(),
                    category = "TIERARZT",
                    title = "Herzultraschall",
                    costEuro = 185.75
                )
            )
            awaitCondition { repo.getHealthEntries(petId).first().size == 1 }
            val savedEntry = repo.getHealthEntries(petId).first().first()
            assertEquals(185.75, savedEntry.costEuro ?: 0.0, 0.001)

            // Deleting the pet cascades and removes its medications and health entries
            vm.deleteProfile(pet)
            awaitCondition { repo.allProfiles.first().isEmpty() }
            assertTrue(repo.getAllMedicationsOnce().isEmpty())
            assertTrue(repo.getAllEntriesOnce().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `backup zip and json round-trip preserves medications and vet costs and remains legacy-compatible`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val targetDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val zipFile = File(context.cacheDir, "test_v4_meds_cost_backup.zip")
        val pdfFile = File(context.cacheDir, "test_v4_passport_cost.pdf")

        try {
            val sourceRepo = PetRepository(
                sourceDb.petDao(),
                sourceDb.behaviorScanDao(),
                sourceDb.healthEntryDao(),
                sourceDb.foodDao(),
                sourceDb.medicationDao()
            )
            val petId = sourceRepo.saveProfile(
                PetProfileEntity(name = "Kira", species = "CAT", breed = "Maine Coon", birthYear = 2021, weightKg = 5.8)
            )
            sourceRepo.saveHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = 1_750_000_000_000L,
                    category = "IMPFUNG",
                    title = "RCP Auffrischung",
                    costEuro = 74.90
                )
            )
            sourceRepo.saveMedication(
                MedicationEntity(
                    petId = petId,
                    name = "Semintra",
                    dosage = "1 ml",
                    schedule = MedicationPlannerHelper.SCHEDULE_MORNING,
                    notes = "Mit Spritze",
                    lastGivenDate = "2026-05-10",
                    lastGivenSlots = "DONE"
                )
            )

            val sourceBackup = DataBackupManager(
                context = context,
                petRepository = sourceRepo
            )
            val exportRes = sourceBackup.exportZipBackup(Uri.fromFile(zipFile), includePhotos = false)
            assertTrue("ZIP export failed: ${exportRes.exceptionOrNull()}", exportRes.isSuccess)
            assertEquals(1, exportRes.getOrThrow().medicationCount)

            // Verify PDF export handles entries with costEuro cleanly (Robolectric JVM stubs PdfDocument natively)
            val savedPet = sourceRepo.allProfiles.first().first()
            val savedEntries = sourceRepo.getHealthEntries(savedPet.id).first()
            val pdfRes = sourceBackup.exportPetPassportPdf(Uri.fromFile(pdfFile), savedPet, savedEntries)
            if (pdfRes.isSuccess) {
                assertTrue(pdfFile.length() > 200L)
            } else {
                assertTrue(pdfRes.exceptionOrNull() is IllegalStateException)
            }

            // Inspect backup preview
            val targetRepo = PetRepository(
                targetDb.petDao(),
                targetDb.behaviorScanDao(),
                targetDb.healthEntryDao(),
                targetDb.foodDao(),
                targetDb.medicationDao()
            )
            // Seed an unrelated medication in targetDb to verify replaceExisting clears it
            val oldPetId = targetRepo.saveProfile(PetProfileEntity(name = "OldPet", species = "DOG"))
            targetRepo.saveMedication(MedicationEntity(petId = oldPetId, name = "OldMed", dosage = "1x"))

            val targetBackup = DataBackupManager(
                context = context,
                petRepository = targetRepo
            )
            val preview = targetBackup.inspectBackup(Uri.fromFile(zipFile)).getOrThrow()
            assertEquals(1, preview.profileCount)
            assertEquals(1, preview.healthEntryCount)
            assertEquals(1, preview.medicationCount)

            val importRes = targetBackup.importBackupAuto(Uri.fromFile(zipFile), replaceExisting = true)
            assertTrue("ZIP import failed: ${importRes.exceptionOrNull()}", importRes.isSuccess)
            assertEquals(1, importRes.getOrThrow().medicationCount)

            val importedPets = targetRepo.allProfiles.first()
            assertEquals(1, importedPets.size)
            val importedPet = importedPets.first()
            assertEquals("Kira", importedPet.name)

            val importedEntries = targetRepo.getHealthEntries(importedPet.id).first()
            assertEquals(1, importedEntries.size)
            assertEquals(74.90, importedEntries.first().costEuro ?: 0.0, 0.001)

            val importedMeds = targetRepo.getMedications(importedPet.id).first()
            assertEquals(1, importedMeds.size)
            assertEquals("Semintra", importedMeds.first().name)
            assertEquals("1 ml", importedMeds.first().dosage)
            assertEquals("2026-05-10", importedMeds.first().lastGivenDate)
            assertEquals("DONE", importedMeds.first().lastGivenSlots)

            // Legacy v1 JSON without medications/costEuro still parses cleanly
            val legacyJson = """
                {
                  "app": "PawLens",
                  "schemaVersion": 1,
                  "profiles": [{"id": 7, "name": "Rex", "species": "DOG", "breed": "", "birthYear": 2020, "weightKg": 20.0, "notes": "", "chipNumber": ""}],
                  "healthEntries": [{"id": 9, "petId": 7, "timestamp": 1700000000000, "category": "IMPFUNG", "title": "Tollwut", "notes": ""}],
                  "scans": []
                }
            """.trimIndent()
            val legacyParsed = DataBackupManager.parseBackupJson(legacyJson)
            assertEquals(1, legacyParsed.profiles.size)
            assertEquals(1, legacyParsed.healthEntries.size)
            assertNull(legacyParsed.healthEntries.first().costEuro)
            assertTrue(legacyParsed.medications.isEmpty())
            assertNull(legacyParsed.vetContact)
        } finally {
            zipFile.delete()
            pdfFile.delete()
            sourceDb.close()
            targetDb.close()
        }
    }

    @Test
    fun `room MIGRATION_3_4 upgrades v3 database preserving existing data and adding costEuro and medications`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_4_db"
        context.deleteDatabase(dbName)

        // Create a real v3 SQLite database with pre-existing pet and health entry
        val sqliteDb = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        try {
            sqliteDb.execSQL("CREATE TABLE IF NOT EXISTS pet_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, species TEXT NOT NULL, breed TEXT NOT NULL, birthYear INTEGER NOT NULL, weightKg REAL NOT NULL, notes TEXT NOT NULL, chipNumber TEXT NOT NULL)")
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS index_pet_profiles_name ON pet_profiles(name)")
            sqliteDb.execSQL("CREATE TABLE IF NOT EXISTS behavior_scans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, petId INTEGER, petName TEXT NOT NULL, timestamp INTEGER NOT NULL, species TEXT NOT NULL, emotionTitle TEXT NOT NULL, stressLevel INTEGER NOT NULL, summary TEXT NOT NULL, detailedMeaning TEXT NOT NULL, recommendations TEXT NOT NULL, photoUri TEXT)")
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS index_behavior_scans_timestamp ON behavior_scans(timestamp)")
            sqliteDb.execSQL("CREATE TABLE IF NOT EXISTS health_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, petId INTEGER NOT NULL, timestamp INTEGER NOT NULL, category TEXT NOT NULL, title TEXT NOT NULL, notes TEXT NOT NULL, weightValue REAL, nextDueDate INTEGER)")
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS index_health_entries_petId_timestamp ON health_entries(petId, timestamp)")
            sqliteDb.execSQL("CREATE TABLE IF NOT EXISTS custom_foods (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, species TEXT NOT NULL, kcalPer100g REAL NOT NULL, foodType TEXT NOT NULL, notes TEXT NOT NULL)")
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS index_custom_foods_name ON custom_foods(name)")
            sqliteDb.execSQL("INSERT INTO pet_profiles (id, name, species, breed, birthYear, weightKg, notes, chipNumber) VALUES (1, 'Milo', 'DOG', 'Beagle', 2021, 11.2, '', '')")
            sqliteDb.execSQL("INSERT INTO health_entries (id, petId, timestamp, category, title, notes, weightValue, nextDueDate) VALUES (1, 1, 1700000000000, 'IMPFUNG', 'Tollwut', 'OK', NULL, NULL)")
            sqliteDb.version = 3
        } finally {
            sqliteDb.close()
        }

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()
        try {
            val profiles = migratedDb.petDao().getAllProfilesOnce()
            assertEquals(1, profiles.size)
            assertEquals("Milo", profiles.first().name)

            val entries = migratedDb.healthEntryDao().getAllEntriesOnce()
            assertEquals(1, entries.size)
            assertNull(entries.first().costEuro)

            // Verify new v4 features work immediately on migrated DB
            migratedDb.healthEntryDao().updateEntry(entries.first().copy(costEuro = 49.50))
            assertEquals(49.50, migratedDb.healthEntryDao().getAllEntriesOnce().first().costEuro ?: 0.0, 0.001)

            val medId = migratedDb.medicationDao().insertMedication(
                MedicationEntity(petId = 1, name = "Apoquel", dosage = "5 mg", schedule = "MORNING")
            )
            assertTrue(medId > 0L)
            assertEquals(1, migratedDb.medicationDao().getAllMedicationsOnce().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
