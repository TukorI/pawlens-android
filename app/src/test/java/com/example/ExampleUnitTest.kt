package com.example

import com.example.data.ai.LocalEthologyAiRepository
import com.example.data.food.ToxicFoodDatabase
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import com.example.model.ToxicityLevel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testBehaviorEngineDogPlayBow() = runBlocking {
        val repo = LocalEthologyAiRepository()
        val result = repo.analyzePetBehavior(
            PostureObservation(
                species = PetSpecies.DOG,
                ears = EarPosture.PRICKED_FORWARD,
                tail = TailPosture.LOW_SWEEPING_WAG,
                eyes = EyePosture.SOFT_BLINKING,
                mouth = MouthPosture.RELAXED_PANTING,
                body = BodyPosture.PLAY_BOW
            )
        )
        assertEquals("SPIEL_AUFREGUNG", result.emotionCategory)
        assertTrue(result.stressLevel <= 3)
        assertTrue(result.whatToDo.isNotEmpty())
    }

    @Test
    fun testBehaviorEngineCatLovingGreeting() = runBlocking {
        val repo = LocalEthologyAiRepository()
        val result = repo.analyzePetBehavior(
            PostureObservation(
                species = PetSpecies.CAT,
                ears = EarPosture.RELAXED,
                tail = TailPosture.QUESTION_MARK_UP,
                eyes = EyePosture.SOFT_BLINKING,
                mouth = MouthPosture.RELAXED_PANTING,
                body = BodyPosture.LOOSE_WIGGLY
            )
        )
        assertEquals("WOHLBEFINDEN", result.emotionCategory)
        assertEquals(1, result.stressLevel)
    }

    @Test
    fun testToxicFoodSearch() {
        val results = ToxicFoodDatabase.search("schokolade", null)
        assertTrue(results.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, results.first().level)

        val xylitResults = ToxicFoodDatabase.search("xylit", PetSpecies.DOG)
        assertTrue(xylitResults.isNotEmpty())
    }

    @Test
    fun testCalorieCalculator() {
        val calc = ToxicFoodDatabase.calculateDailyNutrition(
            species = PetSpecies.DOG,
            weightKg = 10.0,
            activityFactor = 1.6
        )
        assertTrue(calc.totalDailyKcal > 0)
        assertTrue(calc.dryFoodGrams > 0)
        assertTrue(calc.wetFoodGrams > 0)
    }

    @Test
    fun testBreedDatabaseAndEnrichment() = runBlocking {
        val retriever = com.example.data.breed.BreedDatabase.findBreedByName("Golden Retriever")
        assertNotNull(retriever)
        assertEquals(PetSpecies.DOG, retriever?.species)
        assertTrue(retriever!!.typicalBodyLanguageQuirks.isNotBlank())

        val repo = LocalEthologyAiRepository()
        val result = repo.analyzePetBehavior(
            PostureObservation(
                species = PetSpecies.DOG,
                breedName = "Golden Retriever",
                body = BodyPosture.PLAY_BOW
            )
        )
        assertEquals("Golden Retriever", result.breedName)
        assertNotNull(result.breedQuirks)
        assertTrue(result.summaryGerman.contains("Rasse-Besonderheit"))
    }
}
