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

    @Test
    fun testCockapooPoodleAndSpanielBreedsExist() {
        val cockapoo = com.example.data.breed.BreedDatabase.findBreedByName("Cockapoo")
        val poodle = com.example.data.breed.BreedDatabase.findBreedByName("Pudel")
        val spaniel = com.example.data.breed.BreedDatabase.findBreedByName("Cocker Spaniel")

        assertNotNull(cockapoo)
        assertEquals(PetSpecies.DOG, cockapoo?.species)
        assertNotNull(poodle)
        assertEquals(PetSpecies.DOG, poodle?.species)
        assertNotNull(spaniel)
        assertEquals(PetSpecies.DOG, spaniel?.species)
    }

    @Test
    fun testLocalVisionModelUnavailableWithoutAsset() = runBlocking {
        val repo = LocalEthologyAiRepository(context = null)
        assertEquals(false, repo.isLocalVisionModelAvailable())

        val calming = repo.analyzePhoto(
            species = PetSpecies.DOG,
            imageDescription = "Gähnen und Lippenlecken bei Besuch",
            imageUri = null
        )
        assertEquals("STRESS_BESCHWICHTIGUNG", calming.emotionCategory)
    }

    @Test
    fun testAdviceDoesNotReferenceFirebase() = runBlocking {
        val repo = LocalEthologyAiRepository()
        val advice = repo.askPetAdvice(PetSpecies.DOG, "Was tun für gute Gesundheit?")
        assertTrue(!advice.contains("Firebase", ignoreCase = true))
        assertTrue(advice.contains("Hund"))
    }

    @Test
    fun testBreedLabelMapperHandlesStanfordAndOxfordLabels() {
        val golden = com.example.data.ai.BreedLabelMapper.matchBreed("n02099601-golden_retriever")
        val spaniel = com.example.data.ai.BreedLabelMapper.matchBreed("english_cocker_spaniel")
        val poodle = com.example.data.ai.BreedLabelMapper.matchBreed("n02113712-miniature_poodle")
        val maineCoon = com.example.data.ai.BreedLabelMapper.matchBreed("Maine_Coon")

        assertEquals("Golden Retriever", golden?.nameGerman)
        assertEquals("Cocker Spaniel", spaniel?.nameGerman)
        assertEquals("Pudel", poodle?.nameGerman)
        assertEquals("Maine Coon", maineCoon?.nameGerman)
    }

    @Test
    fun testOpenVisionUrlValidationRules() {
        val service = com.example.data.network.OpenVisionService()

        // Cloud providers require HTTPS
        val okOpenRouter = service.validateEndpointUrl(
            "https://openrouter.ai/api/v1/chat/completions",
            com.example.data.ai.VisionProvider.OPENROUTER,
            allowLocalHttp = false
        )
        assertNotNull(okOpenRouter.normalizedUrl)

        val badHttpCloud = service.validateEndpointUrl(
            "http://openrouter.ai/api/v1/chat/completions",
            com.example.data.ai.VisionProvider.OPENROUTER,
            allowLocalHttp = true
        )
        assertNotNull(badHttpCloud.errorGerman)

        // Credentials inside URL are rejected
        val badUserInfo = service.validateEndpointUrl(
            "https://user:pass@example.com/v1/chat/completions",
            com.example.data.ai.VisionProvider.CUSTOM,
            allowLocalHttp = false
        )
        assertNotNull(badUserInfo.errorGerman)

        // Ollama loopback HTTP allowed only when toggled on
        val badOllamaNoOptIn = service.validateEndpointUrl(
            "http://127.0.0.1:11434",
            com.example.data.ai.VisionProvider.OLLAMA,
            allowLocalHttp = false
        )
        assertNotNull(badOllamaNoOptIn.errorGerman)

        val okOllamaLocal = service.validateEndpointUrl(
            "http://127.0.0.1:11434",
            com.example.data.ai.VisionProvider.OLLAMA,
            allowLocalHttp = true
        )
        assertEquals("http://127.0.0.1:11434/api/chat", okOllamaLocal.normalizedUrl)

        // Non-loopback plain HTTP is rejected to match network_security_config.xml
        val badLanHttp = service.validateEndpointUrl(
            "http://192.168.1.50:11434",
            com.example.data.ai.VisionProvider.OLLAMA,
            allowLocalHttp = true
        )
        assertNotNull(badLanHttp.errorGerman)
    }

    @Test
    fun testSecuritySanitizationAndProviderKeyBinding() {
        // Path traversal / control character sanitization on imported model display names
        val safeName = com.example.data.ai.LocalModelManager.sanitizeDisplayName("../../etc/evil\nmodel.tflite")
        assertEquals("evil model.tflite".replace(" ", ""), safeName)
        assertTrue(!safeName.contains("/") && !safeName.contains("..") && !safeName.contains("\n"))

        // Query sanitization strips traversal and slashes
        val safeQuery = com.example.data.network.OpenSearchService.sanitizeQuery("../admin/test\\foo\tbar")
        assertTrue(!safeQuery.contains("..") && !safeQuery.contains("/") && !safeQuery.contains("\\"))

        // Prompt hint sanitization strips quotes, control chars, and bounds length
        val longHint = "a".repeat(800) + "\"\ninject"
        val safeHint = com.example.data.network.OpenVisionService.sanitizePromptHint(longHint)
        assertEquals(500, safeHint.length)
        assertTrue(!safeHint.contains("\"") && !safeHint.contains("\n"))

        // Corgi typo fixed
        assertTrue(com.example.data.ai.BreedLabelMapper.looksLikeDog("pembroke_welsh_corgi"))

        // API key stored for OpenRouter is NEVER treated as ready for Custom/Mistral
        val cfg = com.example.data.ai.VisionConfig(
            remoteEnabled = true,
            provider = com.example.data.ai.VisionProvider.CUSTOM,
            endpointUrl = "https://example.com/v1/chat/completions",
            modelName = "llava",
            hasApiKey = true,
            storedKeyProvider = com.example.data.ai.VisionProvider.OPENROUTER
        )
        assertEquals(false, cfg.hasApiKeyFor(com.example.data.ai.VisionProvider.CUSTOM))
        assertEquals(true, cfg.hasApiKeyFor(com.example.data.ai.VisionProvider.OPENROUTER))

        // Nutrition ViewModel ignores NaN / Infinity and keeps valid bounds
        val vm = com.example.ui.viewmodel.FoodNutritionViewModel()
        val beforeWeight = vm.calcWeightKg.value
        vm.setCalcWeight(Double.NaN)
        vm.setCalcWeight(Double.POSITIVE_INFINITY)
        vm.setCalcWeight(-5.0)
        assertEquals(beforeWeight, vm.calcWeightKg.value, 0.001)
    }

    @Test
    fun testExpandedToxicFoodAndVetPhoneSanitization() {
        val ibuprofen = ToxicFoodDatabase.search("ibuprofen", null)
        assertTrue(ibuprofen.isNotEmpty())
        assertEquals(ToxicityLevel.TOXIC, ibuprofen.first().level)

        val monstera = ToxicFoodDatabase.search("monstera", PetSpecies.CAT)
        assertTrue(monstera.isNotEmpty())

        val cleanedPhone = com.example.data.privacy.VetContactStore.sanitizePhone("+49 (0) 30 / 123-456abc!")
        assertEquals("+49 (0) 30 / 123-456", cleanedPhone)
    }

    @Test
    fun testBreedBlankGuardAliasesAndLabelMappings() {
        // Blank breed must never match Cockapoo
        assertEquals(null, com.example.data.breed.BreedDatabase.findBreedByName(""))
        assertEquals(null, com.example.data.breed.BreedDatabase.findBreedByName("   "))

        // BKH / EKH / DSH / Aussie aliases match in search and direct lookup
        val bkhSearch = com.example.data.breed.BreedDatabase.searchBreeds("BKH", null)
        assertEquals(1, bkhSearch.size)
        assertEquals("Britisch Kurzhaar", bkhSearch.first().nameGerman)
        assertEquals("Britisch Kurzhaar", com.example.data.breed.BreedDatabase.findBreedByName("BKH")?.nameGerman)
        assertEquals("Australian Shepherd", com.example.data.breed.BreedDatabase.findBreedByName("Aussie")?.nameGerman)

        // Fixed BreedLabelMapper IDs
        assertEquals(
            "Französische Bulldogge",
            com.example.data.ai.BreedLabelMapper.matchBreed("french_bulldog")?.nameGerman
        )
        assertEquals(
            "Britisch Kurzhaar",
            com.example.data.ai.BreedLabelMapper.matchBreed("British_Shorthair")?.nameGerman
        )
        assertEquals(
            "Europäisch Kurzhaar",
            com.example.data.ai.BreedLabelMapper.matchBreed("domestic_shorthair")?.nameGerman
        )

        // Lilies typo fix
        val lilies = ToxicFoodDatabase.search("lilien", PetSpecies.CAT).first()
        assertTrue(lilies.emergencyAdvice.contains("Blumenvase"))
        assertTrue(!lilies.emergencyAdvice.contains("Blumenurne"))
    }

    @Test
    fun testDueCountdownCalculations() {
        val now = 1_750_000_000_000L
        val dayMs = java.util.concurrent.TimeUnit.DAYS.toMillis(1)

        val todayDe = com.example.ui.screens.computeDueCountdown(now, now, isGerman = true)
        assertEquals("Heute fällig", todayDe.label)
        assertEquals(false, todayDe.isOverdue)
        assertEquals(true, todayDe.isDueSoon)

        val tomorrowDe = com.example.ui.screens.computeDueCountdown(now + dayMs, now, isGerman = true)
        assertEquals("Morgen fällig", tomorrowDe.label)

        val inTenDaysDe = com.example.ui.screens.computeDueCountdown(now + 10 * dayMs, now, isGerman = true)
        assertEquals("in 10 Tagen", inTenDaysDe.label)
        assertEquals(true, inTenDaysDe.isDueSoon)

        val overdueDe = com.example.ui.screens.computeDueCountdown(now - 3 * dayMs, now, isGerman = true)
        assertEquals("Überfällig (3 Tage)", overdueDe.label)
        assertEquals(true, overdueDe.isOverdue)

        // English localization
        val todayEn = com.example.ui.screens.computeDueCountdown(now, now, isGerman = false)
        assertEquals("Due today", todayEn.label)
        assertEquals("Due tomorrow", com.example.ui.screens.computeDueCountdown(now + dayMs, now, isGerman = false).label)
        assertEquals("in 10 days", com.example.ui.screens.computeDueCountdown(now + 10 * dayMs, now, isGerman = false).label)
        assertEquals("Overdue (3 days)", com.example.ui.screens.computeDueCountdown(now - 3 * dayMs, now, isGerman = false).label)
    }

    @Test
    fun testUniversalFoodSafetyEvaluatorAndExpandedBreeds() {
        val pizza = ToxicFoodDatabase.evaluateFoodQuery("Pizza", PetSpecies.DOG)
        assertEquals(ToxicityLevel.CAUTION, pizza.level)
        assertTrue(pizza.symptoms.contains("Fast Food") || pizza.symptoms.contains("Fett") || pizza.symptoms.contains("Salz"))

        val xylit = ToxicFoodDatabase.evaluateFoodQuery("Xylit Kaugummi", PetSpecies.DOG)
        assertEquals(ToxicityLevel.TOXIC, xylit.level)

        val strawberries = ToxicFoodDatabase.evaluateFoodQuery("Erdbeeren", PetSpecies.DOG)
        assertEquals(ToxicityLevel.SAFE, strawberries.level)

        val chihuahua = com.example.data.breed.BreedDatabase.searchBreeds("Chihuahua", null)
        assertTrue(chihuahua.isNotEmpty())
        assertEquals("Chihuahua", chihuahua.first().nameGerman)

        val berner = com.example.data.breed.BreedDatabase.findBreedByName("Berner Sennenhund")
        assertNotNull(berner)

        assertTrue(com.example.data.encyclopedia.PetEncyclopedia.articles.size >= 15)
    }

    @Test
    fun testAskPetAdviceRecognizesLemonAndPfoten() = runBlocking {
        val repo = LocalEthologyAiRepository()
        val lemon = repo.askPetAdvice(PetSpecies.DOG, "Darf mein Hund Zitrone essen?")
        assertTrue(lemon.contains("Zitrus") || lemon.contains("Zitrone") || lemon.contains("Citronensäure"))
        assertTrue(lemon.contains("VORSICHT") || lemon.contains("Gefahr") || lemon.contains("Unverträglich"))

        val paws = repo.askPetAdvice(PetSpecies.DOG, "Warum leckt mein Hund die Pfoten?")
        assertTrue(paws.contains("Pfotenlecken") || paws.contains("Pfote"))
    }

    @Test
    fun testPetFoodCatalogAndFediafAnalyticsEstimator() {
        val dogBrands = com.example.data.food.PetFoodCatalog.search("Josera", PetSpecies.DOG)
        assertTrue(dogBrands.isNotEmpty())
        assertTrue(dogBrands.all { it.species == PetSpecies.DOG })

        val catWet = com.example.data.food.PetFoodCatalog.search("Carny", PetSpecies.CAT, "Nassfutter")
        assertTrue(catWet.isNotEmpty())

        // Typical dry dog food: 24% protein, 12% fat, 2.5% fiber, 7% ash, 9% moisture -> ~345 kcal/100g
        val dryEst = com.example.data.food.PetFoodCatalog.estimateKcalPer100gFromAnalytics(
            proteinPercent = 24.0,
            fatPercent = 12.0,
            fiberPercent = 2.5,
            ashPercent = 7.0,
            moisturePercent = 9.0
        )
        assertTrue(dryEst in 320.0..380.0)

        // Typical wet cat food: 11% protein, 6% fat, 0.5% fiber, 2% ash, 79% moisture -> ~95 kcal/100g
        val wetEst = com.example.data.food.PetFoodCatalog.estimateKcalPer100gFromAnalytics(
            proteinPercent = 11.0,
            fatPercent = 6.0,
            fiberPercent = 0.5,
            ashPercent = 2.0,
            moisturePercent = 79.0
        )
        assertTrue(wetEst in 80.0..120.0)

        // Portion calculation: 720 kcal daily with 360 kcal/100g -> 200 g
        assertEquals(200, com.example.data.food.PetFoodCatalog.calculateDailyGrams(720, 360.0))
        assertEquals(0, com.example.data.food.PetFoodCatalog.calculateDailyGrams(720, 0.0))
    }
}
