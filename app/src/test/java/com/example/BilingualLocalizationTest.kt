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

    @Test
    fun auditRegressions_weatherFreezingRainQaGuardsAndFoodNormalization() = runBlocking {
        // 1. WalkWeatherService: WMO 66 (freezing rain) -> DANGER, WMO 56 (freezing drizzle) -> CAUTION even at 2.5°C
        val freezingRainEn = com.example.data.network.WalkWeatherService.evaluateWalkSafety(
            temperatureC = 1.5,
            apparentTempC = -0.5,
            windSpeedKmh = 12.0,
            weatherCode = 66,
            isGerman = false
        )
        assertEquals(com.example.data.network.WalkSafetyLevel.DANGER, freezingRainEn.level)
        assertTrue(freezingRainEn.headlineDe.contains("Freezing rain", ignoreCase = true))

        val freezingDrizzleEn = com.example.data.network.WalkWeatherService.evaluateWalkSafety(
            temperatureC = 2.5,
            apparentTempC = 1.5,
            windSpeedKmh = 10.0,
            weatherCode = 56,
            isGerman = false
        )
        assertEquals(com.example.data.network.WalkSafetyLevel.CAUTION, freezingDrizzleEn.level)
        assertTrue(freezingDrizzleEn.adviceDe.contains("salt", ignoreCase = true))

        // 2. LocalEthologyAiRepository: health/behavior questions must NOT trigger toxic-food false positives
        val repo = com.example.data.ai.LocalEthologyAiRepository()
        val heatstrokeEn = repo.askPetAdvice(PetSpecies.DOG, "My dog has heatstroke", isGerman = false)
        assertFalse("Heatstroke must not return toxic-food alert: $heatstrokeEn", heatstrokeEn.contains("TOXIC / EMERGENCY"))
        val paleGumsEn = repo.askPetAdvice(PetSpecies.DOG, "My dog has pale gums", isGerman = false)
        assertFalse("Pale gums must not return toxic-food alert: $paleGumsEn", paleGumsEn.contains("TOXIC / EMERGENCY"))
        val fireworksEn = repo.askPetAdvice(PetSpecies.DOG, "Is my dog safe during fireworks?", isGerman = false)
        assertFalse("Fireworks question must not return food alert: $fireworksEn", fireworksEn.contains("TOXIC / EMERGENCY"))
        val bedDe = repo.askPetAdvice(PetSpecies.DOG, "Darf mein Hund ins Bett?", isGerman = true)
        assertFalse("Bed question must not return food alert: $bedDe", bedDe.contains("GIFTIG"))
        val chocolateEn = repo.askPetAdvice(PetSpecies.DOG, "Can my dog eat chocolate?", isGerman = false)
        assertTrue("Chocolate must still trigger toxic alert: $chocolateEn", chocolateEn.contains("TOXIC"))

        // 3. EncyclopediaViewModel: infer CAT when query mentions cat
        assertEquals(
            PetSpecies.CAT,
            com.example.ui.viewmodel.EncyclopediaViewModel.inferSpeciesFromQuery("Warum schnurrt meine Katze?")
        )
        assertEquals(
            PetSpecies.CAT,
            com.example.ui.viewmodel.EncyclopediaViewModel.inferSpeciesFromQuery("Why does my cat hide?")
        )
        assertEquals(
            PetSpecies.DOG,
            com.example.ui.viewmodel.EncyclopediaViewModel.inferSpeciesFromQuery("Why is my dog panting?")
        )

        // 4. OpenPetFoodFactsService: prefers product_name_en when !isGerman and product_name_de when isGerman
        val productJson = org.json.JSONObject(
            """
            {
              "code": "1234567890123",
              "brands": "TestBrand",
              "product_name": "Generic Food",
              "product_name_de": "Rind & Reis",
              "product_name_en": "Beef & Rice",
              "nutriments": { "energy-kcal_100g": 360.0 }
            }
            """.trimIndent()
        )
        val parsedDe = com.example.data.network.OpenPetFoodFactsService.parseProductJson(productJson, isGerman = true)
        val parsedEn = com.example.data.network.OpenPetFoodFactsService.parseProductJson(productJson, isGerman = false)
        assertEquals("Rind & Reis", parsedDe?.productName)
        assertEquals("Beef & Rice", parsedEn?.productName)

        // 5. PetFoodCatalogEnglishData: normalizeFoodType & localizeFoodType round-trip cleanly
        assertEquals("Trockenfutter", com.example.data.food.PetFoodCatalogEnglishData.normalizeFoodType("Dry food"))
        assertEquals("Nassfutter", com.example.data.food.PetFoodCatalogEnglishData.normalizeFoodType("Wet food"))
        assertEquals("Trockenfutter", com.example.data.food.PetFoodCatalogEnglishData.localizeFoodType("Dry food", isGerman = true))
        assertEquals("Dry food", com.example.data.food.PetFoodCatalogEnglishData.localizeFoodType("Trockenfutter", isGerman = false))

        // 6. FoodNutritionViewModel: switching species clears mismatched custom food selection
        val foodVm = FoodNutritionViewModel()
        foodVm.setCalcSpecies(PetSpecies.DOG)
        foodVm.selectCustomFood(
            com.example.data.local.CustomFoodEntity(
                id = 7,
                name = "Dog Kibble",
                species = "DOG",
                kcalPer100g = 370.0,
                foodType = "Dry food"
            )
        )
        assertNotNull(foodVm.selectedFood.value)
        assertEquals("Trockenfutter", foodVm.selectedFood.value?.foodType)
        foodVm.setCalcSpecies(PetSpecies.CAT)
        assertEquals(null, foodVm.selectedFood.value)
    }

    @Test
    fun petProfileViewModel_editingVaccinationDoesNotOverwriteManuallyUpdatedWeight() = runBlocking {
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
                    name = "Bello",
                    species = "DOG",
                    breed = "Beagle",
                    birthYear = 2021,
                    weightKg = 12.5
                )
            )
            val now = 1_750_000_000_000L
            // Older weight entry (10.0 kg), while profile was manually updated to 12.5 kg
            repo.saveHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = now - 86_400_000L,
                    category = "GEWICHT",
                    title = "10.0 kg",
                    weightValue = 10.0
                )
            )
            val vaccineId = repo.saveHealthEntry(
                HealthEntryEntity(
                    petId = petId,
                    timestamp = now,
                    category = "IMPFUNG",
                    title = "Tollwut"
                )
            )

            val vm = PetProfileViewModel(
                petRepository = repo,
                context = context,
                proAccessManager = proManager
            )
            awaitCondition { repo.allProfiles.first().isNotEmpty() }

            val vaccineEntry = repo.getHealthEntries(petId).first().first { it.id == vaccineId }
            vm.updateHealthEntry(vaccineEntry.copy(notes = "Updated batch"))
            awaitCondition {
                repo.getHealthEntries(petId).first().first { it.id == vaccineId }.notes == "Updated batch"
            }

            // Profile weight must remain 12.5 kg, not revert to older 10.0 kg entry
            val petAfter = repo.allProfiles.first().first { it.id == petId }
            assertEquals(12.5, petAfter.weightKg, 0.01)
        } finally {
            store.clearAll()
            db.close()
        }
    }

    @Test
    fun v130Features_stikoTemplatesEmergencyQrCardAndRfc5545IcsExport() = runBlocking {
        // 1. StIKo Vet offline vaccination templates: species + age recommendation & duplicate detection
        val puppy = PetProfileEntity(
            id = 10,
            name = "Milo",
            species = "DOG",
            breed = "Golden Retriever",
            birthYear = 2025,
            weightKg = 6.2
        )
        val adultCat = PetProfileEntity(
            id = 11,
            name = "Mimi",
            species = "CAT",
            breed = "British Shorthair",
            birthYear = 2021,
            weightKg = 4.4,
            chipNumber = "276098104567890",
            notes = "Allergie gegen Rind; benötigt täglich Schilddrüsentablette."
        )
        val dogRec = com.example.data.reminders.VaccinationScheduleTemplates.recommendedTemplateFor(puppy, currentYear = 2026)
        assertEquals(com.example.data.reminders.VaccineTemplatePlanId.DOG_PUPPY, dogRec.id)
        val catRec = com.example.data.reminders.VaccinationScheduleTemplates.recommendedTemplateFor(adultCat, currentYear = 2026)
        assertEquals(com.example.data.reminders.VaccineTemplatePlanId.CAT_ADULT_OUTDOOR, catRec.id)

        val now = 1_750_000_000_000L
        val adultDogTemplate = com.example.data.reminders.VaccinationScheduleTemplates.allTemplates
            .first { it.id == com.example.data.reminders.VaccineTemplatePlanId.DOG_ADULT }
        val existingRabies = listOf(
            HealthEntryEntity(
                id = 1,
                petId = 10,
                timestamp = now,
                category = "IMPFUNG",
                title = "Tollwut Auffrischung",
                nextDueDate = now + 90L * 86_400_000L
            )
        )
        val dups = com.example.data.reminders.VaccinationScheduleTemplates.findDuplicateItemIds(
            adultDogTemplate,
            existingRabies,
            nowMillis = now
        )
        assertTrue("Expected rabies template item to be flagged as duplicate", "dog_adult_rabies" in dups)
        assertFalse("Leptospirosis should not be flagged as duplicate", "dog_adult_lepto" in dups)

        // 2. Emergency QR Code payload + ZXing round-trip decode + 1080x1920 lockscreen card render
        val vet = com.example.data.privacy.VetContact(
            clinicName = "Tierklinik Nord",
            phoneNumber = "+49 30 123456",
            emergencyNote = "24/7 Notdienst"
        )
        val payloadDe = com.example.data.emergency.EmergencyCardGenerator.buildEmergencyQrPayload(
            pet = adultCat,
            vetContact = vet,
            isGerman = true,
            locale = Locale.GERMANY
        )
        assertTrue(payloadDe.contains("Mimi"))
        assertTrue(payloadDe.contains("276098104567890"))
        assertTrue(payloadDe.contains("+49 30 123456"))

        val qrBmp = com.example.data.emergency.EmergencyCardGenerator.generateQrBitmap(payloadDe, sizePx = 320)
        try {
            assertEquals(320, qrBmp.width)
            assertEquals(320, qrBmp.height)
            // Verify the generated QR code actually decodes back to the exact payload via ZXing
            val pixels = IntArray(qrBmp.width * qrBmp.height)
            qrBmp.getPixels(pixels, 0, qrBmp.width, 0, 0, qrBmp.width, qrBmp.height)
            val source = com.google.zxing.RGBLuminanceSource(qrBmp.width, qrBmp.height, pixels)
            val binaryBitmap = com.google.zxing.BinaryBitmap(com.google.zxing.common.HybridBinarizer(source))
            val decoded = com.google.zxing.MultiFormatReader().decode(
                binaryBitmap,
                mapOf(com.google.zxing.DecodeHintType.CHARACTER_SET to "UTF-8")
            )
            assertEquals(payloadDe, decoded.text)
        } finally {
            qrBmp.recycle()
        }

        val cardBmp = com.example.data.emergency.EmergencyCardGenerator.renderLockscreenCardBitmap(
            pet = adultCat,
            vetContact = vet,
            isGerman = false,
            locale = Locale.US
        )
        try {
            assertEquals(1080, cardBmp.width)
            assertEquals(1920, cardBmp.height)
        } finally {
            cardBmp.recycle()
        }

        // 3. RFC 5545 Calendar (.ics) export: escaping, CRLF, deterministic UID, VALARM, <= 75-byte line folding
        val calEntry = HealthEntryEntity(
            id = 42,
            petId = adultCat.id,
            timestamp = now,
            category = "IMPFUNG",
            title = "RCP, Tollwut; Kontrolle \\ sehr langer Titel 🐾🩺 für RFC-5545 Zeilenumbruch-Prüfung",
            notes = "Charge: AB-123\nBitte Impfpass, Chipkarte; mitbringen 🐾",
            nextDueDate = now + 30L * 86_400_000L
        )
        val ics = com.example.data.reminders.CalendarIcsExporter.buildIcsForEntries(
            pet = adultCat,
            entries = listOf(calEntry),
            isGerman = true,
            nowMillis = now
        )
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.trimEnd().endsWith("END:VCALENDAR"))
        assertTrue(ics.contains("UID:pawlens-pet11-entry42@pawlens.local\r\n"))
        assertTrue(ics.contains("BEGIN:VALARM\r\n"))
        assertTrue(ics.contains("TRIGGER:-P1D\r\n"))
        assertTrue(ics.contains("\\,"))
        assertTrue(ics.contains("\\;"))
        assertTrue(ics.contains("\\\\"))
        assertTrue(ics.contains("\\n"))
        // Every physical CRLF-separated line must be <= 75 UTF-8 octets and contain no broken UTF-16 surrogates
        val physicalLines = ics.split("\r\n").filter { it.isNotEmpty() }
        assertTrue(
            "Found line exceeding 75 UTF-8 bytes: ${physicalLines.firstOrNull { it.toByteArray(Charsets.UTF_8).size > 75 }}",
            physicalLines.all { it.toByteArray(Charsets.UTF_8).size <= 75 }
        )
        assertTrue(
            "Found orphan UTF-16 surrogate after RFC 5545 line folding",
            physicalLines.all { line ->
                line.indices.all { idx ->
                    val ch = line[idx]
                    when {
                        Character.isHighSurrogate(ch) -> idx + 1 < line.length && Character.isLowSurrogate(line[idx + 1])
                        Character.isLowSurrogate(ch) -> idx > 0 && Character.isHighSurrogate(line[idx - 1])
                        else -> true
                    }
                }
            }
        )

        // 4. PetProfileViewModel.applyVaccinationTemplate saves entries & updates status message
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val store = ProPreferencesStore(context)
        store.clearAll()
        val proManager = ProAccessManager(context, isDebugBuild = true, store = store)
        try {
            val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
            val savedId = repo.saveProfile(puppy.copy(id = 0))
            val savedPet = puppy.copy(id = savedId)
            val vm = PetProfileViewModel(repo, context, proManager)
            vm.applyVaccinationTemplate(savedPet, adultDogTemplate.items.take(2), baseDateMillis = now)

            val deadline = System.currentTimeMillis() + 3_000L
            while (repo.getHealthEntries(savedId).first().size < 2 && System.currentTimeMillis() < deadline) {
                org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
                kotlinx.coroutines.delay(25)
            }
            val created = repo.getHealthEntries(savedId).first()
            assertEquals(2, created.size)
            assertTrue(created.all { it.nextDueDate != null && it.nextDueDate > now })
        } finally {
            store.clearAll()
            db.close()
        }
    }

    @Test
    fun v130FollowUp_toxicDoseCalculatorMultiPageMergeAndBackupPreviewReplace() = runBlocking {
        // 1. ToxicDoseCalculator thresholds & bilingual output
        val lowChocoEn = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.MILK_CHOCOLATE,
            amount = 10.0, // ~20 mg theobromine / 10 kg = 2 mg/kg
            weightKg = 10.0,
            species = PetSpecies.DOG,
            isGerman = false
        )
        assertNotNull(lowChocoEn)
        assertEquals(com.example.data.food.DoseUrgency.LOW_MONITOR, lowChocoEn!!.urgency)
        assertTrue(lowChocoEn.estimatedDosePerKgText.contains("theobromine"))

        val modChocoDe = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.DARK_CHOCOLATE,
            amount = 50.0, // 275 mg / 10 kg = 27.5 mg/kg
            weightKg = 10.0,
            species = PetSpecies.DOG,
            isGerman = true
        )
        assertNotNull(modChocoDe)
        assertEquals(com.example.data.food.DoseUrgency.MODERATE_CALL_VET, modChocoDe!!.urgency)
        assertTrue(modChocoDe.estimatedDosePerKgText.contains("Theobromin"))

        val severeCocoa = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.BAKING_COCOA,
            amount = 30.0, // 480 mg / 10 kg = 48 mg/kg
            weightKg = 10.0,
            species = PetSpecies.DOG,
            isGerman = false
        )
        assertEquals(com.example.data.food.DoseUrgency.SEVERE_EMERGENCY, severeCocoa?.urgency)

        // Xylitol thresholds for dog vs cat
        val xylitolDogEmerg = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.XYLITOL,
            amount = 1.0, // 0.1 g/kg -> >= 0.08 hypoglycemia emergency
            weightKg = 10.0,
            species = PetSpecies.DOG,
            isGerman = false
        )
        assertEquals(com.example.data.food.DoseUrgency.SEVERE_EMERGENCY, xylitolDogEmerg?.urgency)
        val xylitolCat = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.XYLITOL,
            amount = 2.0,
            weightKg = 4.0,
            species = PetSpecies.CAT,
            isGerman = true
        )
        assertEquals(com.example.data.food.DoseUrgency.MODERATE_CALL_VET, xylitolCat?.urgency)

        // Grapes / raisins have no safe dose
        val tinyGrape = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.GRAPES_RAISINS,
            amount = 1.0,
            weightKg = 35.0,
            species = PetSpecies.DOG,
            isGerman = false
        )
        assertEquals(com.example.data.food.DoseUrgency.SEVERE_EMERGENCY, tinyGrape?.urgency)

        // Paracetamol & Ibuprofen are always critical emergencies for cats
        val catParacetamol = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.PARACETAMOL,
            amount = 5.0,
            weightKg = 4.0,
            species = PetSpecies.CAT,
            isGerman = true
        )
        assertEquals(com.example.data.food.DoseUrgency.SEVERE_EMERGENCY, catParacetamol?.urgency)
        assertTrue(catParacetamol!!.estimatedDosePerKgText.contains("1,3 mg/kg"))
        val catIbuprofen = com.example.data.food.ToxicDoseCalculator.evaluate(
            substance = com.example.data.food.ToxicSubstanceId.IBUPROFEN,
            amount = 5.0,
            weightKg = 4.0,
            species = PetSpecies.CAT,
            isGerman = false
        )
        assertEquals(com.example.data.food.DoseUrgency.SEVERE_EMERGENCY, catIbuprofen?.urgency)

        // Invalid inputs safely return null
        assertEquals(
            null,
            com.example.data.food.ToxicDoseCalculator.evaluate(
                com.example.data.food.ToxicSubstanceId.DARK_CHOCOLATE, 0.0, 10.0, PetSpecies.DOG, true
            )
        )
        assertEquals(
            null,
            com.example.data.food.ToxicDoseCalculator.evaluate(
                com.example.data.food.ToxicSubstanceId.DARK_CHOCOLATE, Double.NaN, 10.0, PetSpecies.DOG, true
            )
        )

        // 2. Multi-page EU pet passport scan merge & deduplication
        val page1 = TierpassParser.parseOcrText(
            rawText = "Name: Luna\nArt: Hund\nRasse: Beagle",
            nowMillis = 1_750_000_000_000L,
            currentYear = 2026,
            isGerman = true
        )
        val page2 = TierpassParser.parseOcrText(
            rawText = "Transponder: 276098104567890\nTollwut\nDatum: 10.05.2025",
            nowMillis = 1_750_000_000_000L,
            currentYear = 2026,
            isGerman = true
        )
        val page3DupAndNew = TierpassParser.parseOcrText(
            rawText = "Tollwut\nDatum: 10.05.2025\nLeptospirose\nDatum: 12.06.2025",
            nowMillis = 1_750_000_000_000L,
            currentYear = 2026,
            isGerman = true
        )
        val merged12 = TierpassParser.mergeMultiPageResults(page1, page2, isGerman = true)
        val merged123 = TierpassParser.mergeMultiPageResults(merged12, page3DupAndNew, isGerman = true)
        assertEquals(3, merged123.scannedPageCount)
        assertEquals("Luna", merged123.petName)
        assertEquals("DOG", merged123.species)
        assertEquals("Beagle", merged123.breed)
        assertEquals("276098104567890", merged123.chipNumber)
        assertEquals(2, merged123.entries.size)
        assertEquals(2, merged123.entries.map { it.tempId }.toSet().size)
        assertTrue(merged123.rawOcrText.contains("--- Seite 1 ---"))
        assertTrue(merged123.rawOcrText.contains("--- Seite 2 ---"))
        assertTrue(merged123.rawOcrText.contains("--- Seite 3 ---"))

        // 3. BackupPreferencesStore reminder thresholds
        val context = ApplicationProvider.getApplicationContext<Context>()
        val backupPrefs = com.example.data.backup.BackupPreferencesStore(context)
        try {
            backupPrefs.clear()
            val tNow = 1_760_000_000_000L
            assertTrue(backupPrefs.isBackupOverdue(nowMillis = tNow))
            assertEquals(null, backupPrefs.daysSinceLastBackup(nowMillis = tNow))

            backupPrefs.recordBackup("zip", timestampMillis = tNow - 5L * 86_400_000L)
            assertFalse(backupPrefs.isBackupOverdue(nowMillis = tNow))
            assertEquals(5, backupPrefs.daysSinceLastBackup(nowMillis = tNow))
            assertEquals("ZIP", backupPrefs.lastBackupFormat)

            backupPrefs.recordBackup("json", timestampMillis = tNow - 31L * 86_400_000L)
            assertTrue(backupPrefs.isBackupOverdue(nowMillis = tNow))
            assertEquals(31, backupPrefs.daysSinceLastBackup(nowMillis = tNow))

            backupPrefs.clear()
            assertTrue(backupPrefs.isBackupOverdue(nowMillis = tNow))
        } finally {
            backupPrefs.clear()
        }

        // 4. DataBackupManager inspectBackup (JSON & ZIP) + merge vs replace import
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val tempDir = kotlin.io.path.createTempDirectory("pawlens_backup_test").toFile()
        val jsonFile = java.io.File(tempDir, "backup.json")
        val zipFile = java.io.File(tempDir, "backup.zip")
        try {
            val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
            val manager = DataBackupManager(context, repo)

            val savedPetId = repo.saveProfile(
                PetProfileEntity(
                    name = "Milo",
                    species = "DOG",
                    breed = "Beagle",
                    birthYear = 2022,
                    weightKg = 11.2
                )
            )
            repo.saveHealthEntry(
                HealthEntryEntity(
                    petId = savedPetId,
                    timestamp = 1_750_000_000_000L,
                    category = "IMPFUNG",
                    title = "Tollwut"
                )
            )
            repo.saveCustomFood(
                com.example.data.local.CustomFoodEntity(
                    name = "Test Kibble",
                    species = "DOG",
                    kcalPer100g = 350.0,
                    foodType = "Trockenfutter"
                )
            )

            val jsonUri = android.net.Uri.fromFile(jsonFile)
            val exportJsonRes = manager.exportJsonBackup(jsonUri)
            assertTrue(exportJsonRes.isSuccess)

            val jsonPreview = manager.inspectBackup(jsonUri).getOrThrow()
            assertFalse(jsonPreview.isZip)
            assertNotNull(jsonPreview.exportedAtMillis)
            assertEquals(1, jsonPreview.profileCount)
            assertEquals(1, jsonPreview.healthEntryCount)
            assertEquals(1, jsonPreview.customFoodCount)
            assertEquals(0, jsonPreview.photoCount)

            val zipUri = android.net.Uri.fromFile(zipFile)
            val exportZipRes = manager.exportZipBackup(zipUri, includePhotos = true)
            assertTrue(exportZipRes.isSuccess)

            val zipPreview = manager.inspectBackup(zipUri).getOrThrow()
            assertTrue(zipPreview.isZip)
            assertNotNull(zipPreview.exportedAtMillis)
            assertEquals(1, zipPreview.profileCount)
            assertEquals(1, zipPreview.healthEntryCount)

            // Add another profile before testing merge vs replace
            repo.saveProfile(
                PetProfileEntity(
                    name = "ExtraCat",
                    species = "CAT",
                    breed = "EKH",
                    birthYear = 2020,
                    weightKg = 4.3
                )
            )
            assertEquals(2, repo.getAllProfilesOnce().size)

            // Merge keeps ExtraCat and adds Milo from backup -> 3 profiles
            val mergeRes = manager.importBackupAuto(jsonUri, replaceExisting = false)
            assertTrue(mergeRes.isSuccess)
            assertEquals(3, repo.getAllProfilesOnce().size)

            // Replace clears existing profiles first and leaves only Milo -> 1 profile
            val replaceRes = manager.importBackupAuto(zipUri, replaceExisting = true)
            assertTrue(replaceRes.isSuccess)
            val remainingProfiles = repo.getAllProfilesOnce()
            assertEquals(1, remainingProfiles.size)
            assertEquals("Milo", remainingProfiles.first().name)
            assertEquals(1, repo.getAllEntriesOnce().size)
            assertEquals(1, repo.getAllCustomFoodsOnce().size)
        } finally {
            db.close()
            tempDir.deleteRecursively()
        }
    }

    private fun com.example.model.BehaviorAnalysisResult.sourceTextCheck(expected: String): Boolean {
        return expertBioInsight.contains(expected)
    }
}
