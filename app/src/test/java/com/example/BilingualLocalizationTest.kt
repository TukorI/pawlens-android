package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.DataBackupManager
import com.example.data.food.ToxicFoodDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.network.OpenStreetMapService
import com.example.data.privacy.AppLanguageMode
import com.example.data.privacy.AppLanguageStore
import com.example.data.reminders.RecurringReminderHelper
import com.example.model.PetSpecies
import com.example.model.ToxicityLevel
import com.example.ui.screens.TrafficLightLevel
import com.example.ui.screens.computeVaccinationTrafficLight
import androidx.room.Room
import com.example.data.ai.BreedLabelMapper
import com.example.data.ai.VisionProvider
import com.example.data.breed.BreedDatabase
import com.example.data.food.PetFoodCatalog
import com.example.data.local.AppDatabase
import com.example.data.local.PetProfileEntity
import com.example.data.network.OpenVisionService
import com.example.data.passport.TierpassParser
import com.example.data.privacy.PetPhotoStore
import com.example.data.pro.ProAccessManager
import com.example.data.pro.ProPreferencesStore
import com.example.data.repository.PetRepository
import com.example.ui.viewmodel.FoodNutritionViewModel
import com.example.ui.viewmodel.PetProfileViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BilingualLocalizationTest {

    @Test
    fun appLanguageStore_defaultsToSystemAndSwitchesBetweenEnglishAndGermanResources() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val store = AppLanguageStore(baseContext)
        try {
            assertEquals(AppLanguageMode.SYSTEM, store.languageMode)

            store.languageMode = AppLanguageMode.ENGLISH
            assertFalse(AppLanguageStore.isGerman(baseContext))
            val enCtx = AppLanguageStore.wrapContext(baseContext)
            assertEquals("Settings", enCtx.getString(R.string.nav_settings))
            assertEquals("Language", enCtx.getString(R.string.settings_language_title))

            store.languageMode = AppLanguageMode.GERMAN
            assertTrue(AppLanguageStore.isGerman(baseContext))
            val deCtx = AppLanguageStore.wrapContext(baseContext)
            assertEquals("Optionen", deCtx.getString(R.string.nav_settings))
            assertEquals("Sprache", deCtx.getString(R.string.settings_language_title))

            assertNotEquals(
                enCtx.getString(R.string.settings_privacy_subtitle),
                deCtx.getString(R.string.settings_privacy_subtitle)
            )
        } finally {
            store.clear()
        }
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun unsupportedSystemLanguage_fallsBackToGermanByDefaultAndStillAllowsSwitchingToEnglish() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val store = AppLanguageStore(baseContext)
        try {
            store.clear()
            assertEquals(AppLanguageMode.SYSTEM, store.languageMode)
            assertTrue(AppLanguageStore.isGerman(baseContext))
            assertEquals("de", AppLanguageStore.resolveLocale(baseContext).language)

            val wrappedSystem = AppLanguageStore.wrapContext(baseContext)
            assertEquals("Optionen", wrappedSystem.getString(R.string.nav_settings))
            assertEquals("Sprache", wrappedSystem.getString(R.string.settings_language_title))

            // User can still override to English in Settings
            store.languageMode = AppLanguageMode.ENGLISH
            assertFalse(AppLanguageStore.isGerman(baseContext))
            val wrappedEn = AppLanguageStore.wrapContext(baseContext)
            assertEquals("Settings", wrappedEn.getString(R.string.nav_settings))
            assertEquals("Language", wrappedEn.getString(R.string.settings_language_title))

            // Switching back to System falls back to German again on French device
            store.languageMode = AppLanguageMode.SYSTEM
            assertTrue(AppLanguageStore.isGerman(baseContext))
            assertEquals("Optionen", AppLanguageStore.wrapContext(baseContext).getString(R.string.nav_settings))
        } finally {
            store.clear()
        }
    }

    @Test
    @Config(qualifiers = "en-rUS")
    fun englishSystemLanguage_usesEnglishInSystemMode() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val store = AppLanguageStore(baseContext)
        try {
            store.clear()
            assertEquals(AppLanguageMode.SYSTEM, store.languageMode)
            assertFalse(AppLanguageStore.isGerman(baseContext))
            val wrapped = AppLanguageStore.wrapContext(baseContext)
            assertEquals("Settings", wrapped.getString(R.string.nav_settings))
            assertEquals("Language", wrapped.getString(R.string.settings_language_title))
        } finally {
            store.clear()
        }
    }

    @Test
    fun resolveSupportedLocale_handlesGermanEnglishAndUnsupportedLocales() {
        assertEquals("en", AppLanguageStore.resolveSupportedLocale(Locale.UK).language)
        assertEquals("en", AppLanguageStore.resolveSupportedLocale(Locale.US).language)
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(Locale.GERMANY).language)
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(Locale.forLanguageTag("de-AT")).language)
        // Unsupported languages fall back to German
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(Locale.FRANCE).language)
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(Locale.JAPAN).language)
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(Locale.forLanguageTag("es-ES")).language)
        assertEquals("de", AppLanguageStore.resolveSupportedLocale(null).language)
    }

    @Test
    fun backupErrors_localizeInGermanAndEnglish() {
        val deErr = runCatching { DataBackupManager.parseBackupJson("{\"app\":\"Other\"}", isGerman = true) }
            .exceptionOrNull()?.message.orEmpty()
        assertTrue(deErr.contains("PawLens-Backup-Datei"))

        val enErr = runCatching { DataBackupManager.parseBackupJson("{\"app\":\"Other\"}", isGerman = false) }
            .exceptionOrNull()?.message.orEmpty()
        assertTrue(enErr.contains("valid PawLens backup file"))
    }

    @Test
    fun toxicFoodDatabase_supportsEnglishQueriesWithoutGermanSubstringCollisions() {
        // English queries map to built-in toxicology items
        val choco = ToxicFoodDatabase.search("chocolate", PetSpecies.DOG)
        assertTrue(choco.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, choco.first().level)

        val grapes = ToxicFoodDatabase.search("grapes", PetSpecies.DOG)
        assertTrue(grapes.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, grapes.first().level)

        val xylitol = ToxicFoodDatabase.search("xylitol", PetSpecies.DOG)
        assertTrue(xylitol.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, xylitol.first().level)

        val onions = ToxicFoodDatabase.search("onions", PetSpecies.CAT)
        assertTrue(onions.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, onions.first().level)

        val carrot = ToxicFoodDatabase.search("carrot", PetSpecies.DOG)
        assertTrue(carrot.isNotEmpty())
        assertEquals(ToxicityLevel.SAFE, carrot.first().level)

        val peanutButter = ToxicFoodDatabase.search("peanut butter", PetSpecies.DOG)
        assertTrue(peanutButter.isNotEmpty())
        assertEquals(ToxicityLevel.SAFE, peanutButter.first().level)

        // Regression: "Erdbeeren" must NEVER collide with English alias "beer" (alcohol -> TOXIC)
        val strawberries = ToxicFoodDatabase.evaluateFoodQuery("Erdbeeren", PetSpecies.DOG)
        assertEquals(ToxicityLevel.SAFE, strawberries.level)

        // Regression: "Champignons" must NOT collide with English alias "ham"
        val mushrooms = ToxicFoodDatabase.search("Champignons", PetSpecies.DOG)
        assertTrue(mushrooms.none { it.id == "speck_schinken" })
    }

    @Test
    fun openStreetMapService_recognizesEnglishEmergencyAnimalHospital() {
        val json = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 901,
                  "lat": 51.5074,
                  "lon": -0.1278,
                  "tags": {
                    "amenity": "veterinary",
                    "name": "London Emergency Animal Hospital"
                  }
                }
              ]
            }
        """.trimIndent()
        val places = OpenStreetMapService.parseOverpassJson(json, 51.5074, -0.1278)
        assertEquals(1, places.size)
        assertTrue(places.first().isEmergencyOrClinic)
    }

    @Test
    fun vaccinationTrafficLight_matchesEnglishVaccinationTitles() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dayMs = 86_400_000L

        val entries = listOf(
            HealthEntryEntity(
                id = 10,
                petId = 1,
                timestamp = now - 100 * dayMs,
                category = "IMPFUNG",
                title = "Rabies Booster",
                nextDueDate = now + 180 * dayMs
            ),
            HealthEntryEntity(
                id = 11,
                petId = 1,
                timestamp = now - 80 * dayMs,
                category = "WURMKUR",
                title = "Quarterly Deworming",
                nextDueDate = now + 12 * dayMs
            )
        )

        val summary = computeVaccinationTrafficLight(entries, nowMillis = now, isGerman = false)
        assertEquals(TrafficLightLevel.AMBER, summary.overallLevel)
        assertEquals(TrafficLightLevel.GREEN, summary.rows.first { it.label == "Rabies" }.level)
        assertEquals(TrafficLightLevel.AMBER, summary.rows.first { it.label == "Deworming & Parasites" }.level)
    }

    @Test
    fun recurringReminderHelper_formatsLabelsInBothLanguages() {
        assertEquals("+1 Monat", RecurringReminderHelper.formatIntervalLabel(1, isGerman = true))
        assertEquals("+1 month", RecurringReminderHelper.formatIntervalLabel(1, isGerman = false))
        assertEquals("+1 Jahr", RecurringReminderHelper.formatIntervalLabel(12, isGerman = true))
        assertEquals("+1 year", RecurringReminderHelper.formatIntervalLabel(12, isGerman = false))
        assertEquals("+3 Monate", RecurringReminderHelper.formatIntervalLabel(3, isGerman = true))
        assertEquals("+3 months", RecurringReminderHelper.formatIntervalLabel(3, isGerman = false))
    }

    @Test
    fun toxicFoodMedicalFixes_noSauerkrautAndCatVisibilityForXylitolAndGrapes() {
        // Cooked bones explicitly warn against home remedies (no recommendation of Sauerkraut)
        val bonesDe = ToxicFoodDatabase.evaluateFoodQuery("gekochte Hühnerknochen", PetSpecies.DOG, isGerman = true)
        assertTrue(bonesDe.emergencyAdvice.contains("keine Hausmittel", ignoreCase = true))

        val bonesEn = ToxicFoodDatabase.evaluateFoodQuery("cooked chicken bones", PetSpecies.DOG, isGerman = false)
        assertTrue(bonesEn.emergencyAdvice.contains("do NOT give home remedies", ignoreCase = true))
        assertTrue(bonesEn.toxicAgent.contains("mechanical", ignoreCase = true) || bonesEn.toxicAgent.contains("splinter", ignoreCase = true))

        // Xylitol & grapes/raisins visible for cats as well as dogs
        val xylitCat = ToxicFoodDatabase.search("xylit", PetSpecies.CAT, isGerman = true)
        assertTrue(xylitCat.any { it.id == "xylit" })
        val grapesCat = ToxicFoodDatabase.search("Weintrauben", PetSpecies.CAT, isGerman = true)
        assertTrue(grapesCat.any { it.id == "weintrauben_rosinen" })
        val grapesCatEn = ToxicFoodDatabase.search("grapes", PetSpecies.CAT, isGerman = false)
        assertTrue(grapesCatEn.any { it.id == "weintrauben_rosinen" })
    }

    @Test
    fun databasesAndLocalAi_returnAuthenticEnglishContent() = kotlinx.coroutines.runBlocking {
        // ToxicFoodDatabase EN
        val chocoEn = ToxicFoodDatabase.search("chocolate", PetSpecies.DOG, isGerman = false).first()
        assertEquals(ToxicityLevel.TOXIC, chocoEn.level)
        assertTrue(chocoEn.nameGerman.contains("Chocolate", ignoreCase = true))
        assertTrue(chocoEn.emergencyAdvice.contains("vet", ignoreCase = true))

        // PetEncyclopedia EN
        val articlesEn = com.example.data.encyclopedia.PetEncyclopedia.searchArticles("calming", PetSpecies.DOG, isGerman = false)
        assertTrue(articlesEn.isNotEmpty())
        assertTrue(articlesEn.all { it.summary.isNotBlank() && it.titleGerman.none { ch -> ch == 'ä' || ch == 'ö' || ch == 'ü' || ch == 'ß' } })
        val allArticlesEn = com.example.data.encyclopedia.PetEncyclopedia.searchArticles("", null, isGerman = false)
        assertEquals(com.example.data.encyclopedia.PetEncyclopedia.articles.size, allArticlesEn.size)
        val allBreedsEn = com.example.data.breed.BreedDatabase.searchBreeds("", null, isGerman = false)
        assertEquals(com.example.data.breed.BreedDatabase.breeds.size, allBreedsEn.size)

        // BreedDatabase EN
        val gsdEn = com.example.data.breed.BreedDatabase.findBreedByName("German Shepherd", isGerman = false)
        assertEquals("German Shepherd", gsdEn?.nameGerman)
        assertEquals("Germany", gsdEn?.originCountry)
        val bshEn = com.example.data.breed.BreedDatabase.searchBreeds("British Shorthair", PetSpecies.CAT, isGerman = false)
        assertEquals("British Shorthair", bshEn.firstOrNull()?.nameGerman)

        // PetFoodCatalogEnglishData EN
        assertEquals("Dry food", com.example.data.food.PetFoodCatalogEnglishData.localizeFoodType("Trockenfutter", isGerman = false))
        assertEquals("Classic tray (85 g)", com.example.data.food.PetFoodCatalogEnglishData.localizeNotes("Klassische Schale (85 g)", isGerman = false))

        // LocalEthologyAiRepository EN
        val repo = com.example.data.ai.LocalEthologyAiRepository()
        val status = com.example.data.ai.VisionStatus(isLocalModelReady = true)
        assertEquals("Offline photo recognition active", status.shortBadge(isGerman = false))
        assertEquals("Offline-Fotoerkennung aktiv", status.shortBadgeDe)

        val adviceEn = repo.askPetAdvice(PetSpecies.DOG, "Can my dog eat lemon?", isGerman = false)
        assertTrue(adviceEn.contains("CAUTION", ignoreCase = true))
        assertTrue(adviceEn.contains("Veterinary advice", ignoreCase = true))

        val behaviorEn = repo.analyzePetBehavior(
            com.example.model.PostureObservation(
                species = PetSpecies.DOG,
                breedName = "German Shepherd",
                body = com.example.model.BodyPosture.PLAY_BOW
            ),
            isGerman = false
        )
        assertTrue(behaviorEn.emotionTitle.contains("Playful", ignoreCase = true))
        assertTrue(behaviorEn.summaryGerman.contains("Breed note (German Shepherd"))
    }

    @Test
    fun foodCalculatorViewModel_supportsGrowthFactor2AndResetsOnProfileSwitch() {
        val vm = com.example.ui.viewmodel.FoodNutritionViewModel()
        vm.setCalcSpecies(PetSpecies.DOG)
        vm.setCalcWeight(10.0)
        vm.setCalcActivity(1.6)
        val adultKcal = vm.getNutritionCalculation().totalDailyKcal

        vm.setLifeStageFactor(2.0)
        assertEquals(2.0, vm.lifeStageFactor.value, 0.001)
        val growthKcal = vm.getNutritionCalculation().totalDailyKcal
        assertTrue("Growth kcal ($growthKcal) should be noticeably higher than adult ($adultKcal)", growthKcal > adultKcal)

        // Switching to a pet profile resets life-stage factor back to 1.0
        vm.applyPetProfile(
            com.example.data.local.PetProfileEntity(
                id = 1,
                name = "Milo",
                species = "CAT",
                breed = "British Shorthair",
                birthYear = 2022,
                weightKg = 5.0
            )
        )
        assertEquals(1.0, vm.lifeStageFactor.value, 0.001)
        assertEquals(5.0, vm.calcWeightKg.value, 0.001)
    }

    @Test
    fun foodCalculator_fediafGrowthSeniorLimitsAndEnglishCatalogSearch() {
        val vm = FoodNutritionViewModel()

        // Cat growth uses FEDIAF factor 2.5 regardless of adult activity setting, and weight clamps at 15 kg
        vm.setCalcSpecies(PetSpecies.CAT)
        vm.setCalcActivity(1.0)
        vm.setLifeStageFactor(2.0)
        assertEquals(2.5, vm.getEffectiveMerFactor(), 0.001)
        vm.setCalcWeight(50.0)
        assertEquals(15.0, vm.calcWeightKg.value, 0.001)

        // Cat senior reduces gently but never drops below 1.05x RER
        vm.setLifeStageFactor(0.9)
        assertEquals(1.05, vm.getEffectiveMerFactor(), 0.001)

        // Dog growth uses FEDIAF factor 2.0 independent of adult activity, and weight clamps at 100 kg
        vm.setCalcSpecies(PetSpecies.DOG)
        vm.setCalcActivity(1.0)
        vm.setLifeStageFactor(2.0)
        assertEquals(2.0, vm.getEffectiveMerFactor(), 0.001)
        vm.setCalcWeight(150.0)
        assertEquals(100.0, vm.calcWeightKg.value, 0.001)

        // English catalog search finds "dry" items
        val dryDogFoods = PetFoodCatalog.search("dry", PetSpecies.DOG, isGerman = false)
        assertTrue(dryDogFoods.isNotEmpty())
        assertTrue(dryDogFoods.all { it.species == PetSpecies.DOG })
    }

    @Test
    fun petProfileViewModel_revertsWeightWhenLatestWeightEntryChangesCategory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val store = ProPreferencesStore(context)
        store.clearAll()
        val proManager = ProAccessManager(context, isDebugBuild = true, store = store)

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
            val petId = repo.saveProfile(
                PetProfileEntity(
                    name = "Luna",
                    species = "DOG",
                    breed = "Beagle",
                    birthYear = 2020,
                    weightKg = 10.0
                )
            )
            val now = 1_750_000_000_000L
            repo.saveHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = now - 10_000L,
                    category = "GEWICHT",
                    title = "10.0 kg",
                    weightValue = 10.0
                )
            )
            val latestEntryId = repo.saveHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = now,
                    category = "GEWICHT",
                    title = "14.5 kg",
                    weightValue = 14.5
                )
            )

            val vm = PetProfileViewModel(
                petRepository = repo,
                context = context,
                proAccessManager = proManager
            )
            awaitCondition { repo.allProfiles.first().isNotEmpty() }

            val latestEntry = repo.getHealthEntries(petId).first().first { it.id == latestEntryId }
            vm.updateHealthEntry(latestEntry.copy(category = "TIERARZT", weightValue = null, title = "Checkup"))

            awaitCondition {
                val pet = repo.allProfiles.first().firstOrNull { it.id == petId }
                pet != null && kotlin.math.abs(pet.weightKg - 10.0) < 0.01
            }
            val updatedPet = repo.allProfiles.first().first { it.id == petId }
            assertEquals(10.0, updatedPet.weightKg, 0.01)
        } finally {
            store.clearAll()
            db.close()
        }
    }

    @Test
    fun breedDisambiguation_passportVisionAndPhotoStoreLocalizeProperly() = runBlocking {
        // Mischling resolves per species without dog/cat collision
        val catMix = BreedDatabase.findBreedByName("Mischling", isGerman = false, species = PetSpecies.CAT)
        val dogMix = BreedDatabase.findBreedByName("Mischling", isGerman = false, species = PetSpecies.DOG)
        assertNotNull(catMix)
        assertNotNull(dogMix)
        assertEquals(PetSpecies.CAT, catMix!!.species)
        assertEquals(PetSpecies.DOG, dogMix!!.species)
        assertEquals("Mixed breed", BreedDatabase.displayBreedName("Mischling", "CAT", isGerman = false))
        assertEquals("Mischling", BreedDatabase.displayBreedName("Mixed breed", "DOG", isGerman = true))

        // TierpassParser English localization
        val ocrSample = """
            Name: Bella
            Art: Hund
            Rasse: Deutscher Schäferhund
            Tollwut / Rabies
            Datum: 10.05.2024
        """.trimIndent()
        val parsedEn = TierpassParser.parseOcrText(
            rawText = ocrSample,
            nowMillis = 1_750_000_000_000L,
            currentYear = 2025,
            isGerman = false
        )
        assertEquals("German Shepherd", parsedEn.breed)
        assertEquals("Read from passport photo", parsedEn.notes)
        assertTrue(parsedEn.entries.any { it.title == "Rabies vaccination" })

        // OpenVisionService & BreedLabelMapper English localization
        val vision = OpenVisionService()
        val urlErrEn = vision.validateEndpointUrl("", VisionProvider.OPENROUTER, allowLocalHttp = false, isGerman = false)
        assertTrue(urlErrEn.errorGerman.orEmpty().contains("valid server URL"))

        val plainResultEn = vision.parseVisionJsonResponse(
            modelText = "Relaxed posture",
            providerLabel = "OpenRouter",
            isGerman = false
        )
        assertEquals("Response from OpenRouter", plainResultEn.emotionTitle)
        assertTrue(plainResultEn.sourceTextCheck(expected = "Source: OpenRouter"))
        assertEquals("German Shepherd", BreedLabelMapper.displayNameForLabel("german_shepherd", isGerman = false))

        // PetPhotoStore invalid ID localizes cleanly in EN vs DE
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val langStore = AppLanguageStore(baseContext)
        try {
            langStore.languageMode = AppLanguageMode.ENGLISH
            val enRes = PetPhotoStore(baseContext).savePhotoBytes(0L, ByteArray(0))
            assertTrue(enRes.isFailure)
            assertTrue(enRes.exceptionOrNull()?.message.orEmpty().contains("Invalid pet profile ID"))

            langStore.languageMode = AppLanguageMode.GERMAN
            val deRes = PetPhotoStore(baseContext).savePhotoBytes(0L, ByteArray(0))
            assertTrue(deRes.isFailure)
            assertTrue(deRes.exceptionOrNull()?.message.orEmpty().contains("Ungültige Tierprofil-ID"))
        } finally {
            langStore.clear()
        }
    }

    private fun com.example.model.BehaviorAnalysisResult.sourceTextCheck(expected: String): Boolean {
        return expertBioInsight.contains(expected)
    }
}
