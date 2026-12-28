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
      assertEquals(1, shadowAlarm.scheduledAlarms.size)
      assertEquals(now + 9 * dayMs, shadowAlarm.scheduledAlarms.first().triggerAtTime)
    } finally {
      db.close()
    }
  }
}
