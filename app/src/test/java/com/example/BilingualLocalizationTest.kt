package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BilingualLocalizationTest {

    @Test
    fun appLanguageStore_switchesBetweenEnglishAndGermanResources() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val store = AppLanguageStore(baseContext)
        try {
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
}
