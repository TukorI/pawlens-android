package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.data.network.OpenVisionService
import com.example.data.repository.PetRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `deleteProfile removes orphaned health entries only for deleted pet`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
      val pet1Id = repo.saveProfile(PetProfileEntity(name = "Bello", species = "DOG", breed = "Cockapoo"))
      val pet2Id = repo.saveProfile(PetProfileEntity(name = "Minka", species = "CAT", breed = "BKH"))
      val pet1 = repo.allProfiles.first().first { it.id == pet1Id }

      repo.saveHealthEntry(HealthEntryEntity(petId = pet1Id, category = "IMPFUNG", title = "Tollwut"))
      repo.saveHealthEntry(HealthEntryEntity(petId = pet2Id, category = "GEWICHT", title = "Check", weightValue = 4.2))

      repo.deleteProfile(pet1)

      val remainingPet1Entries = repo.getHealthEntries(pet1Id).first()
      val remainingPet2Entries = repo.getHealthEntries(pet2Id).first()
      assertTrue("Expected deleted pet's health entries to be removed", remainingPet1Entries.isEmpty())
      assertEquals("Expected other pet's health entries to remain", 1, remainingPet2Entries.size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `openVision bounded reader rejects oversized responses`() {
    val oversized = "x".repeat(200)
    val response = Response.Builder()
      .request(Request.Builder().url("https://example.com/api").build())
      .protocol(Protocol.HTTP_1_1)
      .code(200)
      .message("OK")
      .body(oversized.toResponseBody("application/json".toMediaType()))
      .build()

    assertNull(OpenVisionService.readResponseBounded(response, maxBytes = 100))
    response.close()
  }

  @Test
  fun `openVision parses fenced json and falls back safely on prose`() {
    val service = OpenVisionService()
    val fenced = """
      ```json
      {
        "breed": "Cockapoo",
        "confidencePercent": 78,
        "emotionTitle": "Ruhig und aufmerksam",
        "emotionCategory": "UNKLAR",
        "stressLevel": 8,
        "summaryGerman": "Lockiges Fell, wahrscheinlich ein Cockapoo.",
        "detailedMeaning": "Ein Standfoto zeigt keine Bewegung.",
        "whatToDo": ["Weiter beobachten"],
        "whatToAvoid": ["Nicht vorschnell deuten"]
      }
      ```
    """.trimIndent()

    val parsed = service.parseVisionJsonResponse(fenced, "Ollama")
    assertEquals("Cockapoo", parsed.breedName)
    assertEquals("UNKLAR", parsed.emotionCategory)
    assertEquals(0, parsed.stressLevel)
    assertTrue(parsed.summaryGerman.contains("Cockapoo"))

    val fallback = service.parseVisionJsonResponse("Das sieht nach einem freundlichen Hund aus.", "OpenRouter")
    assertEquals("UNKLAR", fallback.emotionCategory)
    assertEquals(0, fallback.stressLevel)
    assertTrue(fallback.summaryGerman.contains("freundlichen Hund"))
  }

  @Test
  fun `backup json roundtrip preserves profiles entries and vet contact`() {
    val profiles = listOf(PetProfileEntity(id = 42, name = "Rocky", species = "DOG", breed = "Cockapoo", birthYear = 2021, weightKg = 11.4))
    val entries = listOf(HealthEntryEntity(id = 7, petId = 42, category = "IMPFUNG", title = "Tollwut", weightValue = 11.4))
    val vet = com.example.data.privacy.VetContact(clinicName = "Tierpraxis Mitte", phoneNumber = "+49 30 12345")

    val json = com.example.data.backup.DataBackupManager.buildBackupJson(profiles, entries, emptyList(), vet)
    val parsed = com.example.data.backup.DataBackupManager.parseBackupJson(json.toString())

    assertEquals(1, parsed.profiles.size)
    assertEquals(42L, parsed.profiles.first().first)
    assertEquals("Rocky", parsed.profiles.first().second.name)
    assertEquals(1, parsed.healthEntries.size)
    assertEquals(42L, parsed.healthEntries.first().petId)
    assertEquals("Tierpraxis Mitte", parsed.vetContact?.clinicName)
  }

  @Test(expected = IllegalArgumentException::class)
  fun `backup json parser rejects foreign app payload`() {
    com.example.data.backup.DataBackupManager.parseBackupJson("""{"app":"OtherApp","schemaVersion":1}""")
  }

  @Test
  fun `scannerViewModel clears mismatched dog breed and active pet when switching to cat`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
      val vm = com.example.ui.viewmodel.ScannerViewModel(
        petRepository = repo,
        aiRepository = com.example.data.ai.LocalEthologyAiRepository(context = null),
        context = context
      )
      val dog = PetProfileEntity(id = 1, name = "Luna", species = "DOG", breed = "Golden Retriever")
      vm.setActivePet(dog)
      assertEquals("Golden Retriever", vm.selectedBreed.value?.nameGerman)
      assertEquals("Luna", vm.activePet.value?.name)

      vm.setSpecies(com.example.model.PetSpecies.CAT)
      assertNull("Mismatched dog profile should be cleared on CAT switch", vm.activePet.value)
      assertNull("Mismatched dog breed should be cleared on CAT switch", vm.selectedBreed.value)
      assertNull("Observation breedName should be cleared on CAT switch", vm.observation.value.breedName)
      assertEquals(com.example.model.PetSpecies.CAT, vm.species.value)
    } finally {
      db.close()
    }
  }

  @Test
  fun `healthReminderReceiver request codes are always strictly positive`() {
    assertTrue(com.example.data.reminders.HealthReminderReceiver.toPositiveRequestCode(0L) >= 1)
    assertTrue(com.example.data.reminders.HealthReminderReceiver.toPositiveRequestCode(Long.MIN_VALUE) >= 1)
    assertTrue(com.example.data.reminders.HealthReminderReceiver.toPositiveRequestCode(Int.MAX_VALUE.toLong() + 5L) >= 1)
  }

  @Test
  fun `heroBannerStore persists modes and clears cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.data.privacy.HeroBannerStore(context)
    store.clearAll()
    assertEquals(com.example.data.privacy.HeroBannerMode.DYNAMIC, store.mode)

    store.mode = com.example.data.privacy.HeroBannerMode.CAT
    assertEquals(com.example.data.privacy.HeroBannerMode.CAT, com.example.data.privacy.HeroBannerStore(context).mode)

    store.clearAll()
    assertEquals(com.example.data.privacy.HeroBannerMode.DYNAMIC, store.mode)
  }

  @Test
  fun `themePreferenceStore persists mode and resets to system`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.data.privacy.ThemePreferenceStore(context)
    store.clear()
    assertEquals(com.example.data.privacy.AppThemeMode.SYSTEM, store.themeMode)

    store.themeMode = com.example.data.privacy.AppThemeMode.DARK
    assertEquals(com.example.data.privacy.AppThemeMode.DARK, com.example.data.privacy.ThemePreferenceStore(context).themeMode)

    store.clear()
    assertEquals(com.example.data.privacy.AppThemeMode.SYSTEM, store.themeMode)
  }

  @Test
  fun `rescheduleAllPendingReminders schedules only future reminders`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
    val shadowAlarm = org.robolectric.Shadows.shadowOf(alarmManager)

    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
      val petId = repo.saveProfile(PetProfileEntity(name = "Luna", species = "DOG", breed = "Golden Retriever"))
      val now = 1_750_000_000_000L
      val dayMs = java.util.concurrent.TimeUnit.DAYS.toMillis(1)

      // Future entry (10 days ahead) -> should be scheduled
      db.healthEntryDao().insertEntry(
        HealthEntryEntity(petId = petId, category = "IMPFUNG", title = "Tollwut", nextDueDate = now + 10 * dayMs)
      )
      // Past entry -> should be ignored
      db.healthEntryDao().insertEntry(
        HealthEntryEntity(petId = petId, category = "WURMKUR", title = "Alt", nextDueDate = now - dayMs)
      )
      // Entry without due date -> should be ignored
      db.healthEntryDao().insertEntry(
        HealthEntryEntity(petId = petId, category = "GEWICHT", title = "Gewicht", weightValue = 25.0, nextDueDate = null)
      )

      val count = com.example.data.reminders.HealthReminderScheduler.rescheduleAllPendingReminders(
        context = context,
        database = db,
        nowMillis = now
      )

      assertEquals(1, count)
      assertEquals(2, shadowAlarm.scheduledAlarms.size)
      val triggerTimes = shadowAlarm.scheduledAlarms.map { it.triggerAtTime }.sorted()
      assertEquals(listOf(now + 3 * dayMs, now + 9 * dayMs), triggerTimes)
    } finally {
      db.close()
    }
  }

  @Test
  fun `proAccessManager keeps all features unlocked without paywalls or limits`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = com.example.data.pro.ProPreferencesStore(context)
    store.clearAll()

    val manager = com.example.data.pro.ProAccessManager(
      context = context,
      isDebugBuild = false,
      store = store
    )
    assertTrue(manager.isPro)
    assertTrue(manager.canCreatePetProfile(existingCount = 99))
    assertTrue(manager.canAddHealthEntry(existingCount = 999))
    assertTrue(manager.canSaveBehaviorScan(existingCount = 999))
    assertTrue(manager.canRunPhotoScan())
    assertTrue(manager.canExportPdf())
    assertTrue(manager.canUseJsonBackup())

    // Prompts are no-ops and photo scans never trigger quotas
    manager.requestProPrompt(com.example.data.pro.ProFeatureReason.UNLIMITED_PETS)
    assertNull(manager.promptReason.value)
    repeat(10) { manager.recordPhotoScanIfFree() }
    assertTrue(manager.canRunPhotoScan())
  }

  @Test
  fun `viewModels allow unlimited pets and photo scans without prompts`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val store = com.example.data.pro.ProPreferencesStore(context)
    store.clearAll()
    val proManager = com.example.data.pro.ProAccessManager(
      context = context,
      isDebugBuild = false,
      store = store
    )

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
      val profileVm = com.example.ui.viewmodel.PetProfileViewModel(repo, context, proManager)
      val scannerVm = com.example.ui.viewmodel.ScannerViewModel(
        petRepository = repo,
        aiRepository = com.example.data.ai.LocalEthologyAiRepository(context = null),
        context = context,
        proAccessManager = proManager
      )

      // Multiple pets can be created immediately with zero prompts
      profileVm.saveProfile(PetProfileEntity(name = "Bello", species = "DOG", breed = "Pudel"))
      awaitCondition { repo.allProfiles.first().size == 1 }
      profileVm.saveProfile(PetProfileEntity(name = "Minka", species = "CAT", breed = "BKH"))
      awaitCondition { repo.allProfiles.first().size == 2 }
      assertNull(profileVm.proPromptReason.value)
      assertEquals(2, repo.allProfiles.first().size)

      // Multiple situation/photo scans run freely without quota prompts
      repeat(5) { step ->
        scannerVm.analyzePhotoUpload("Hund gähnt #$step", null)
      }
      assertNull(profileVm.proPromptReason.value)
      assertTrue(profileVm.proState.value.isPro)
    } finally {
      store.clearAll()
      db.close()
    }
  }

  @Test
  fun `openStreetMapService parses nominatim overpass distances and honors privacy opt-in`() = runBlocking {
    val nominatimJson = """
      [
        {
          "lat": "52.5200",
          "lon": "13.4050",
          "display_name": "10117, Mitte, Berlin, Deutschland"
        }
      ]
    """.trimIndent()
    val location = com.example.data.network.OpenStreetMapService.parseNominatimJson(nominatimJson)
    assertNotNull(location)
    assertEquals(52.52, location!!.lat, 0.0001)
    assertEquals(13.405, location.lon, 0.0001)
    assertEquals("10117, Mitte, Berlin", location.displayName)

    val allQuery = com.example.data.network.OpenStreetMapService.buildOverpassQuery(52.52, 13.405, 5000, null)
    assertTrue(allQuery.contains("amenity\"=\"veterinary"))
    assertTrue(allQuery.contains("leisure\"=\"dog_park"))
    val vetOnlyQuery = com.example.data.network.OpenStreetMapService.buildOverpassQuery(
      52.52, 13.405, 5000, com.example.data.network.NearbyPlaceCategory.VET
    )
    assertTrue(vetOnlyQuery.contains("amenity\"=\"veterinary"))
    assertEquals(false, vetOnlyQuery.contains("leisure\"=\"dog_park"))

    val overpassJson = """
      {
        "elements": [
          {
            "type": "way",
            "id": 202,
            "center": { "lat": 52.535, "lon": 13.405 },
            "tags": {
              "leisure": "dog_park",
              "name": "Hundeauslauf Mauerpark",
              "website": "javascript:alert(1)"
            }
          },
          {
            "type": "node",
            "id": 101,
            "lat": 52.522,
            "lon": 13.406,
            "tags": {
              "amenity": "veterinary",
              "name": "Tierklinik Mitte",
              "emergency": "yes",
              "addr:street": "Friedrichstraße",
              "addr:housenumber": "10",
              "addr:postcode": "10117",
              "addr:city": "Berlin",
              "contact:phone": "+49 30 123456",
              "opening_hours": "Mo-Fr 08:00-20:00",
              "website": "https://example.org/klinik"
            }
          }
        ]
      }
    """.trimIndent()
    val places = com.example.data.network.OpenStreetMapService.parseOverpassJson(overpassJson, 52.52, 13.405)
    assertEquals(2, places.size)
    // Sorted by distance ascending -> closer vet clinic comes first
    assertEquals("Tierklinik Mitte", places[0].name)
    assertEquals(com.example.data.network.NearbyPlaceCategory.VET, places[0].category)
    assertTrue(places[0].isEmergencyOrClinic)
    assertEquals("Friedrichstraße 10, 10117 Berlin", places[0].address)
    assertEquals("+49 30 123456", places[0].phone)
    assertEquals("https://example.org/klinik", places[0].website)

    assertEquals("Hundeauslauf Mauerpark", places[1].name)
    assertEquals(com.example.data.network.NearbyPlaceCategory.DOG_PARK, places[1].category)
    assertNull(places[1].website)
    assertTrue(places[1].distanceKm > places[0].distanceKm)

    // Privacy gate: liveSearchEnabled == false must block OSM lookup cleanly
    val context = ApplicationProvider.getApplicationContext<Context>()
    val privacyPrefs = com.example.data.privacy.PrivacyPreferences(context)
    privacyPrefs.liveSearchEnabled = false
    assertEquals(false, privacyPrefs.liveSearchEnabled)

    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao())
      val vm = com.example.ui.viewmodel.PetProfileViewModel(repo, context)
      vm.searchNearbyPlaces("10117")
      assertTrue(vm.nearbyPlaces.value.isEmpty())
      assertNotNull(vm.nearbyError.value)
      assertTrue(
        vm.nearbyError.value!!.contains("Settings") || vm.nearbyError.value!!.contains("Einstellungen")
      )

      // Regression checks: malformed HTML/JSON never throws, multi-number phone tags split cleanly
      assertNull(com.example.data.network.OpenStreetMapService.parseNominatimJson("<html>503</html>"))
      assertTrue(com.example.data.network.OpenPetFoodFactsService.parseSearchResponse("<html>error</html>").isEmpty())
      assertEquals(
        "+49 30 123456",
        com.example.data.network.OpenStreetMapService.extractPrimaryPhone("+49 30 123456; +49 170 987654")
      )
      assertEquals(
        "+49 30 123456",
        com.example.data.privacy.VetContactStore.sanitizePhone("+49 30 123456; +49 170 987654")
      )

      // Regression check: blank profile name is rejected cleanly
      vm.saveProfile(PetProfileEntity(name = "   ", species = "DOG", weightKg = Double.NaN))
      assertEquals(0, repo.getAllProfilesOnce().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun testOpenPetFoodFactsParsingAndCustomFoodCleanup() = runBlocking {
    val sampleJson = """
        {
          "products": [
            {
              "code": "4032254745123",
              "brands": "Josera",
              "product_name_de": "SensiPlus",
              "quantity": "15 kg",
              "nutriments": { "energy-kcal_100g": 366 }
            },
            {
              "code": "4017721837019",
              "brands": "Animonda",
              "product_name": "Carny Rind",
              "categories_tags": ["en:wet-cat-food"],
              "nutriments": { "proteins_100g": 11.5, "fat_100g": 6.5 }
            },
            {
              "code": "1234567890123",
              "brands": "TestMarke",
              "product_name": "Ohne Kalorien",
              "nutriments": {}
            }
          ]
        }
    """.trimIndent()

    val parsed = com.example.data.network.OpenPetFoodFactsService.parseSearchResponse(sampleJson)
    assertEquals(3, parsed.size)
    assertEquals("Josera – SensiPlus", parsed[0].displayTitle)
    assertEquals(366.0, parsed[0].kcalPer100g ?: 0.0, 0.1)
    assertEquals(false, parsed[0].kcalEstimated)

    assertEquals("Animonda – Carny Rind", parsed[1].displayTitle)
    assertNotNull(parsed[1].kcalPer100g)
    assertEquals(true, parsed[1].kcalEstimated)
    assertEquals("Nassfutter", parsed[1].guessedFoodType)
    assertNull(parsed[2].kcalPer100g)

    // Verify clearAllPersonalData also wipes custom_foods
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
      db.foodDao().insertCustomFood(
        com.example.data.local.CustomFoodEntity(name = "Mein Spezialfutter", species = "DOG", kcalPer100g = 350.0)
      )
      assertEquals(1, db.foodDao().getAllCustomFoodsOnce().size)
      repo.clearAllPersonalData()
      assertEquals(0, db.foodDao().getAllCustomFoodsOnce().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `scannerViewModel prevents duplicate scan saves and resets state on data clear`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val store = com.example.data.pro.ProPreferencesStore(context)
    store.clearAll()
    val proManager = com.example.data.pro.ProAccessManager(context, isDebugBuild = true, store = store)

    suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
      val deadline = System.currentTimeMillis() + timeoutMs
      while (!predicate() && System.currentTimeMillis() < deadline) {
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        kotlinx.coroutines.delay(25)
      }
      org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
    }

    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
      val vm = com.example.ui.viewmodel.ScannerViewModel(
        petRepository = repo,
        aiRepository = com.example.data.ai.LocalEthologyAiRepository(context = null),
        context = context,
        proAccessManager = proManager
      )
      val savedPet = PetProfileEntity(name = "Bello", species = "DOG", breed = "Pudel")
      val savedPetId = repo.saveProfile(savedPet)
      vm.setActivePet(savedPet.copy(id = savedPetId))
      vm.runAnalysis()
      awaitCondition { vm.analysisResult.value != null }

      // Rapid double save must insert only one scan
      vm.saveCurrentScan()
      vm.saveCurrentScan()
      awaitCondition { vm.savedScanSuccess.value }
      assertEquals(1, repo.getAllScansOnce().size)

      // Full data clear resets scanner state completely
      vm.resetAfterDataClear()
      assertNull(vm.activePet.value)
      assertNull(vm.selectedBreed.value)
      assertNull(vm.analysisResult.value)
      assertEquals(false, vm.savedScanSuccess.value)
    } finally {
      store.clearAll()
      db.close()
    }
  }

  @Test
  fun `petProfileViewModel syncs latest weight health entry to pet profile`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val store = com.example.data.pro.ProPreferencesStore(context)
    store.clearAll()
    val proManager = com.example.data.pro.ProAccessManager(context, isDebugBuild = true, store = store)

    suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
      val deadline = System.currentTimeMillis() + timeoutMs
      while (!predicate() && System.currentTimeMillis() < deadline) {
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        kotlinx.coroutines.delay(25)
      }
      org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
    }

    try {
      val repo = PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
      val petId = repo.saveProfile(PetProfileEntity(name = "Balou", species = "DOG", breed = "Labrador", weightKg = 28.0))
      val vm = com.example.ui.viewmodel.PetProfileViewModel(repo, context, proManager)
      vm.selectPet(repo.allProfiles.first().first { it.id == petId })

      vm.addHealthEntry(
        HealthEntryEntity(
          petId = petId,
          timestamp = 1_750_000_000_000L,
          category = "GEWICHT",
          title = "Wiegen",
          weightValue = 29.4
        )
      )
      awaitCondition { repo.allProfiles.first().first { it.id == petId }.weightKg == 29.4 }
      assertEquals(29.4, repo.allProfiles.first().first { it.id == petId }.weightKg, 0.01)
      assertEquals(29.4, vm.selectedPet.value?.weightKg ?: 0.0, 0.01)
    } finally {
      store.clearAll()
      db.close()
    }
  }

  @Test
  fun `backup json roundtrip preserves customFoods and stays backwards compatible`() {
    val customFoods = listOf(
      com.example.data.local.CustomFoodEntity(
        name = "Mein Spezialfutter",
        species = "DOG",
        kcalPer100g = 355.0,
        foodType = "Trockenfutter",
        notes = "Getreidefrei"
      )
    )
    val json = com.example.data.backup.DataBackupManager.buildBackupJson(
      profiles = emptyList(),
      entries = emptyList(),
      scans = emptyList(),
      vetContact = com.example.data.privacy.VetContact(),
      customFoods = customFoods
    )
    val parsed = com.example.data.backup.DataBackupManager.parseBackupJson(json.toString())
    assertEquals(1, parsed.customFoods.size)
    assertEquals("Mein Spezialfutter", parsed.customFoods.first().name)
    assertEquals(355.0, parsed.customFoods.first().kcalPer100g, 0.01)

    // Older v1 JSON without customFoods key must still parse cleanly
    val legacyJson = """{"app":"PawLens","schemaVersion":1,"profiles":[],"healthEntries":[],"scans":[]}"""
    val legacyParsed = com.example.data.backup.DataBackupManager.parseBackupJson(legacyJson)
    assertTrue(legacyParsed.customFoods.isEmpty())
  }

  @Test
  fun `encyclopediaViewModel assigns unique qa ids and resets cleanly`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.ui.viewmodel.EncyclopediaViewModel(
      aiRepository = com.example.data.ai.LocalEthologyAiRepository(context = null),
      context = context
    )

    suspend fun awaitCondition(timeoutMs: Long = 3_000L, predicate: suspend () -> Boolean) {
      val deadline = System.currentTimeMillis() + timeoutMs
      while (!predicate() && System.currentTimeMillis() < deadline) {
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        kotlinx.coroutines.delay(25)
      }
      org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
    }

    vm.askQuestion("Darf mein Hund Zitrone fressen?")
    vm.askQuestion("Darf mein Hund Zitrone fressen?")
    awaitCondition { vm.qaMessages.value.size >= 5 }

    val ids = vm.qaMessages.value.map { it.id }
    assertEquals("Expected all QaMessage IDs to be strictly unique", ids.size, ids.toSet().size)

    vm.resetAfterDataClear()
    assertEquals(1, vm.qaMessages.value.size)
    assertEquals("AI", vm.qaMessages.value.first().sender)
  }

  @Test
  fun `foodNutritionViewModel supports heavy dogs clears mismatched brand and honors privacy gate`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    com.example.data.privacy.PrivacyPreferences(context).liveSearchEnabled = false
    val vm = com.example.ui.viewmodel.FoodNutritionViewModel(context = context)

    // Select a dog brand food
    val dogFood = com.example.data.food.PetFoodCatalog.items.first { it.species == com.example.model.PetSpecies.DOG }
    vm.selectBrandFood(dogFood)
    assertNotNull(vm.selectedFood.value)

    // Apply heavy dog profile (72 kg) -> should NOT be clamped down to 60 kg
    vm.applyPetProfile(PetProfileEntity(name = "Brutus", species = "DOG", weightKg = 72.0))
    assertEquals(72.0, vm.calcWeightKg.value, 0.01)
    assertNotNull(vm.selectedFood.value)

    // Apply cat profile -> must clear dog brand food
    vm.applyPetProfile(PetProfileEntity(name = "Minka", species = "CAT", weightKg = 5.2))
    assertEquals(com.example.model.PetSpecies.CAT, vm.calcSpecies.value)
    assertEquals(5.2, vm.calcWeightKg.value, 0.01)
    assertNull("Dog brand food must be cleared when switching to CAT profile", vm.selectedFood.value)

    // Live search disabled -> fetchOnlineKnowledge and searchOpenPetFoodFacts must not start a network call
    vm.fetchOnlineKnowledge("Schokolade")
    assertNull(vm.activeWikiQuery.value)
    assertEquals(false, vm.isWikiSearching.value)

    vm.searchOpenPetFoodFacts("Josera")
    assertEquals(false, vm.isOpffSearching.value)
    assertTrue(vm.opffResults.value.isEmpty())
    assertTrue(
      vm.opffStatusMessage.value?.contains("Settings") == true ||
        vm.opffStatusMessage.value?.contains("Einstellungen") == true
    )
  }

  @Test
  fun `bundled offline tesseract german traineddata asset exists and is non-trivial`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bytes = context.assets.open("tessdata/deu.traineddata").use { it.readBytes() }
    assertTrue("Expected tessdata/deu.traineddata > 100 KB, got ${bytes.size}", bytes.size > 100_000)
  }

  @Test
  fun `visionStatus hides raw tflite filenames and breed mapper filters non-pet objects`() {
    val status = com.example.data.ai.VisionStatus(
      isLocalModelReady = true,
      localModelName = "efficientnet_lite0_fp32.tflite"
    )
    assertTrue(!status.shortBadgeDe.contains("tflite", ignoreCase = true))
    assertTrue(!status.shortBadgeDe.contains("efficientnet", ignoreCase = true))
    assertEquals("Offline-Fotoerkennung aktiv", status.shortBadgeDe)

    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("golden_retriever"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("egyptian_cat"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("bombay_cat"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("pomeranian"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("havanese"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("dalmatian"))
    assertTrue(com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("japanese_chin"))
    assertTrue(!com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("studio_couch"))
    assertTrue(!com.example.data.ai.BreedLabelMapper.isLikelyPetLabel("coffee_mug"))
    // Short alias "dsh" must not match unrelated substring "bloodshed"
    assertNull(com.example.data.ai.BreedLabelMapper.matchBreed("bloodshed"))
  }

  @Test
  fun `duckDuckGo food query and species resolution adapt to profile and explicit filter`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val vm = com.example.ui.viewmodel.FoodNutritionViewModel(context = context)

    // No filter, no profiles -> both species
    assertNull(vm.resolveEffectiveSpecies(emptyList()))
    assertEquals(
      "Dürfen Hunde und Katzen Käse essen?",
      com.example.data.network.OpenSearchService.buildDuckDuckGoFoodQuery("Käse", null, isGerman = true)
    )
    assertEquals(
      "Can dogs and cats eat Cheese?",
      com.example.data.network.OpenSearchService.buildDuckDuckGoFoodQuery("Cheese", null, isGerman = false)
    )

    // Dog-only profile -> DOG
    val dogsOnly = listOf(PetProfileEntity(name = "Bello", species = "DOG", weightKg = 14.0))
    assertEquals(com.example.model.PetSpecies.DOG, vm.resolveEffectiveSpecies(dogsOnly))
    val dogUrl = com.example.data.network.OpenSearchService.buildDuckDuckGoPetSearchUrl(
      "Käse",
      com.example.model.PetSpecies.DOG,
      isGerman = true
    )
    assertNotNull(dogUrl)
    assertTrue(dogUrl!!.startsWith("https://duckduckgo.com/?q="))
    assertTrue(dogUrl.contains("Hunde"))

    val dogUrlEn = com.example.data.network.OpenSearchService.buildDuckDuckGoPetSearchUrl(
      "Cheese",
      com.example.model.PetSpecies.DOG,
      isGerman = false
    )
    assertNotNull(dogUrlEn)
    assertTrue(dogUrlEn!!.contains("dogs"))

    // Mixed household -> null (both), unless explicit chip selected
    val mixed = listOf(
      PetProfileEntity(name = "Bello", species = "DOG", weightKg = 14.0),
      PetProfileEntity(name = "Minka", species = "CAT", weightKg = 4.2)
    )
    assertNull(vm.resolveEffectiveSpecies(mixed))
    vm.setSpeciesFilter(com.example.model.PetSpecies.CAT)
    assertEquals(com.example.model.PetSpecies.CAT, vm.resolveEffectiveSpecies(mixed))
    assertEquals(
      "Dürfen Katzen Käse essen?",
      com.example.data.network.OpenSearchService.buildDuckDuckGoFoodQuery("Käse", com.example.model.PetSpecies.CAT, isGerman = true)
    )
    assertEquals(
      "Can cats eat Cheese?",
      com.example.data.network.OpenSearchService.buildDuckDuckGoFoodQuery("Cheese", com.example.model.PetSpecies.CAT, isGerman = false)
    )
  }

  @Test
  fun `imageProcessingUtils and pdfExport handle normal and edge cases robustly`() = kotlinx.coroutines.test.runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()

    // Check ExifInterface fallback when Uri does not exist
    val dummyUri = android.net.Uri.parse("file:///nonexistent/photo.jpg")
    val orientation = com.example.data.privacy.ImageProcessingUtils.readExifOrientation(context, dummyUri)
    assertEquals(androidx.exifinterface.media.ExifInterface.ORIENTATION_NORMAL, orientation)

    // Check DataBackupManager PDF generation into temporary file
    val db = com.example.data.local.AppDatabase.getInstance(context)
    val petRepo = com.example.data.repository.PetRepository(db.petDao(), db.behaviorScanDao(), db.healthEntryDao(), db.foodDao())
    val backupManager = com.example.data.backup.DataBackupManager(context, petRepo)
    val tempPdfFile = java.io.File(context.cacheDir, "test_passport_${System.currentTimeMillis()}.pdf")
    val tempPdfUri = android.net.Uri.fromFile(tempPdfFile)
    val pet = PetProfileEntity(id = 1L, name = "Luna", species = "DOG", breed = "Golden Retriever", weightKg = 28.5)
    val entries = listOf(
      com.example.data.local.HealthEntryEntity(
        petId = 1L,
        category = "IMPFUNG",
        title = "Tollwut",
        timestamp = System.currentTimeMillis()
      )
    )
    val result = backupManager.exportPetPassportPdf(tempPdfUri, pet, entries)
    if (result.isSuccess) {
      assertTrue(tempPdfFile.exists() && tempPdfFile.length() > 0)
    } else {
      // Robolectric JVM does not back android.graphics.pdf.PdfDocument natively; verify graceful Result.failure
      assertTrue(result.exceptionOrNull() is IllegalStateException)
    }
    tempPdfFile.delete()
  }

  @Test
  fun `healthReminderScheduler handles 7d and 1d offsets, fallback, and cancel cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val alarmManager = context.getSystemService(android.app.AlarmManager::class.java)
    val shadowAlarm = org.robolectric.Shadows.shadowOf(alarmManager)
    val now = 1_760_000_000_000L
    val dayMs = java.util.concurrent.TimeUnit.DAYS.toMillis(1)

    // Non-colliding positive request codes across offsets and edge IDs
    val rc7 = com.example.data.reminders.HealthReminderReceiver.toAlarmRequestCode(1L, 7)
    val rc1 = com.example.data.reminders.HealthReminderReceiver.toAlarmRequestCode(1L, 1)
    val rc0 = com.example.data.reminders.HealthReminderReceiver.toAlarmRequestCode(1L, 0)
    assertTrue(rc7 >= 1 && rc1 >= 1 && rc0 >= 1)
    assertTrue(setOf(rc7, rc1, rc0).size == 3)
    assertTrue(com.example.data.reminders.HealthReminderReceiver.toAlarmRequestCode(Long.MIN_VALUE, 7) >= 1)

    // 10 days ahead -> schedules 7d and 1d reminders
    com.example.data.reminders.HealthReminderScheduler.scheduleReminder(
      context = context,
      entryId = 42L,
      petName = "Bello",
      title = "Tollwut",
      dueDateMillis = now + 10 * dayMs,
      nowMillis = now
    )
    assertEquals(2, shadowAlarm.scheduledAlarms.size)
    assertEquals(
      listOf(now + 3 * dayMs, now + 9 * dayMs),
      shadowAlarm.scheduledAlarms.map { it.triggerAtTime }.sorted()
    )

    // Cancel removes both alarms
    com.example.data.reminders.HealthReminderScheduler.cancelReminder(context, 42L)
    assertEquals(0, shadowAlarm.scheduledAlarms.size)

    // 4 days ahead -> only 1d reminder
    com.example.data.reminders.HealthReminderScheduler.scheduleReminder(
      context = context,
      entryId = 43L,
      petName = "Minka",
      title = "Wurmkur",
      dueDateMillis = now + 4 * dayMs,
      nowMillis = now
    )
    assertEquals(1, shadowAlarm.scheduledAlarms.size)
    assertEquals(now + 3 * dayMs, shadowAlarm.scheduledAlarms.first().triggerAtTime)

    // 12 hours ahead -> fallback on due date itself
    val twelveHoursMs = java.util.concurrent.TimeUnit.HOURS.toMillis(12)
    com.example.data.reminders.HealthReminderScheduler.scheduleReminder(
      context = context,
      entryId = 43L,
      petName = "Minka",
      title = "Wurmkur",
      dueDateMillis = now + twelveHoursMs,
      nowMillis = now
    )
    assertEquals(1, shadowAlarm.scheduledAlarms.size)
    assertEquals(now + twelveHoursMs, shadowAlarm.scheduledAlarms.first().triggerAtTime)
  }

  @Test
  fun `walkWeatherService parses Open-Meteo JSON and evaluates heat, cold, storm, and safe conditions`() {
    val heatJson = """
      {
        "current": {
          "temperature_2m": 32.4,
          "apparent_temperature": 35.1,
          "precipitation": 0.0,
          "weather_code": 0,
          "wind_speed_10m": 8.0
        },
        "daily": {
          "temperature_2m_max": [34.0],
          "temperature_2m_min": [20.5]
        }
      }
    """.trimIndent()
    val heatReport = com.example.data.network.WalkWeatherService.parseOpenMeteoJson(heatJson, "Berlin")
    assertNotNull(heatReport)
    assertEquals(com.example.data.network.WalkSafetyLevel.DANGER, heatReport!!.safetyLevel)
    assertTrue(heatReport.warningsDe.any { it.contains("Asphalt", ignoreCase = true) })

    val warmEval = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = 26.0)
    assertEquals(com.example.data.network.WalkSafetyLevel.CAUTION, warmEval.level)

    val frostEvalDe = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = 1.0, isGerman = true)
    assertEquals(com.example.data.network.WalkSafetyLevel.CAUTION, frostEvalDe.level)
    assertTrue(frostEvalDe.warningsDe.any { it.contains("Streusalz", ignoreCase = true) })

    val frostEvalEn = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = 1.0, isGerman = false)
    assertEquals(com.example.data.network.WalkSafetyLevel.CAUTION, frostEvalEn.level)
    assertTrue(frostEvalEn.warningsDe.any { it.contains("road salt", ignoreCase = true) })

    val deepFrostEval = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = -7.0)
    assertEquals(com.example.data.network.WalkSafetyLevel.DANGER, deepFrostEval.level)

    val stormEval = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = 16.0, weatherCode = 95, windSpeedKmh = 55.0)
    assertEquals(com.example.data.network.WalkSafetyLevel.DANGER, stormEval.level)

    val safeEval = com.example.data.network.WalkWeatherService.evaluateWalkSafety(temperatureC = 16.5, windSpeedKmh = 10.0, weatherCode = 1)
    assertEquals(com.example.data.network.WalkSafetyLevel.SAFE, safeEval.level)

    assertNull(com.example.data.network.WalkWeatherService.parseOpenMeteoJson("{}", "Berlin"))
  }
}
