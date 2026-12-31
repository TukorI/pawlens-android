package com.example.data.ai

import android.content.Context
import android.net.Uri
import com.example.data.food.ToxicFoodDatabase
import com.example.data.network.OpenVisionService
import com.example.data.privacy.ImageProcessingUtils
import com.example.model.BehaviorAnalysisResult
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import com.example.model.ToxicityLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.ImageClassifier

data class VisionStatus(
    val isLocalModelReady: Boolean = false,
    val localModelName: String? = null,
    val isRemoteVisionReady: Boolean = false,
    val remoteProviderLabel: String? = null,
    val remoteProvider: VisionProvider = VisionProvider.NONE
) {
    val hasAnyVisionEngine: Boolean
        get() = isLocalModelReady || isRemoteVisionReady

    val shortBadgeDe: String
        get() = shortBadge(isGerman = true)

    fun localizedRemoteProviderLabel(isGerman: Boolean): String? = when {
        !isRemoteVisionReady -> null
        remoteProvider != VisionProvider.NONE -> remoteProvider.label(isGerman)
        else -> remoteProviderLabel
    }

    fun shortBadge(isGerman: Boolean): String = when {
        isRemoteVisionReady -> if (isGerman) "Externe Bilderkennung aktiv" else "External image recognition active"
        isLocalModelReady -> if (isGerman) "Offline-Fotoerkennung aktiv" else "Offline photo recognition active"
        else -> if (isGerman) "Ohne automatische Fotoerkennung" else "Manual behavior assessment"
    }
}

interface AiRepository {
    suspend fun analyzePetBehavior(
        observation: PostureObservation,
        isGerman: Boolean = true
    ): BehaviorAnalysisResult
    suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri? = null,
        isGerman: Boolean = true
    ): BehaviorAnalysisResult
    suspend fun askPetAdvice(
        species: PetSpecies,
        query: String,
        isGerman: Boolean = true
    ): String
    fun isLocalVisionModelAvailable(): Boolean = false
    fun getVisionStatus(): VisionStatus = VisionStatus()
    fun close()
}

class LocalEthologyAiRepository(
    context: Context? = null,
    private val openVisionService: OpenVisionService = OpenVisionService()
) : AiRepository {

    companion object {
        const val LOCAL_MODEL_ASSET_NAME = "efficientnet_lite0_fp32.tflite"
        const val LOCAL_MODEL_ASSET_PATH = "models/$LOCAL_MODEL_ASSET_NAME"
    }

    private data class ImageLabel(
        val label: String,
        val score: Float
    )

    private val appContext: Context? = context?.applicationContext
    private val localModelManager: LocalModelManager? = appContext?.let { LocalModelManager(it) }
    private val visionSettingsStore: VisionSettingsStore? = appContext?.let { VisionSettingsStore(it) }
    private val classifierLock = Any()
    private var imageClassifier: ImageClassifier? = null
    private var loadedModelKey: String? = null

    override fun isLocalVisionModelAvailable(): Boolean {
        return localModelManager?.isAnyLocalModelAvailable() == true
    }

    override fun getVisionStatus(): VisionStatus {
        val localInfo = localModelManager?.getActiveModel()
        val remoteConfig = visionSettingsStore?.loadConfig()
        val remoteReady = remoteConfig?.isReadyForRemoteAnalysis == true
        return VisionStatus(
            isLocalModelReady = localInfo != null,
            localModelName = localInfo?.displayName,
            isRemoteVisionReady = remoteReady,
            remoteProviderLabel = if (remoteReady) remoteConfig.provider.labelDe else null,
            remoteProvider = if (remoteReady) remoteConfig.provider else VisionProvider.NONE
        )
    }

    private fun getOrCreateClassifierLocked(): Pair<LocalModelInfo, ImageClassifier>? {
        val manager = localModelManager ?: return null
        val activeInfo = manager.getActiveModel() ?: return null
        val cacheKey = "${activeInfo.source}:${activeInfo.modelPathOrAsset}:${activeInfo.displayName}"
        val current = imageClassifier
        if (current != null && loadedModelKey == cacheKey) {
            return activeInfo to current
        }
        imageClassifier?.close()
        imageClassifier = null
        val created = manager.createClassifier(maxResults = 5, scoreThreshold = 0.05f) ?: return null
        loadedModelKey = cacheKey
        imageClassifier = created.second
        return created
    }

    override fun close() {
        synchronized(classifierLock) {
            imageClassifier?.close()
            imageClassifier = null
            loadedModelKey = null
        }
    }

    override suspend fun analyzePetBehavior(
        observation: PostureObservation,
        isGerman: Boolean
    ): BehaviorAnalysisResult {
        val baseResult = if (observation.species == PetSpecies.DOG) {
            analyzeDog(observation, isGerman)
        } else {
            analyzeCat(observation, isGerman)
        }
        val breedInfo = observation.breedName?.let {
            com.example.data.breed.BreedDatabase.findBreedByName(
                name = it,
                isGerman = isGerman,
                species = observation.species
            )
        }
        return if (breedInfo != null) {
            val breedNote = if (isGerman) {
                "Rasse-Besonderheit (${breedInfo.nameGerman}, aus deiner Auswahl): ${breedInfo.typicalBodyLanguageQuirks}"
            } else {
                "Breed note (${breedInfo.nameGerman}, from your selection): ${breedInfo.typicalBodyLanguageQuirks}"
            }
            baseResult.copy(
                breedName = breedInfo.nameGerman,
                breedQuirks = breedInfo.typicalBodyLanguageQuirks,
                summaryGerman = "${baseResult.summaryGerman}\n\n$breedNote"
            )
        } else {
            baseResult
        }
    }

    private suspend fun classifyImageTopMatches(uri: Uri, isGerman: Boolean): Pair<LocalModelInfo, List<ImageLabel>>? = withContext(Dispatchers.IO) {
        val ctx = appContext ?: return@withContext null
        if (!isLocalVisionModelAvailable()) return@withContext null

        try {
            val decodedBitmap = ImageProcessingUtils.decodeSampledOrientedBitmap(
                context = ctx,
                uri = uri,
                maxDimensionPx = 1024
            ) ?: return@withContext null

            try {
                val externalLabels = localModelManager?.readImportedLabels().orEmpty()
                synchronized(classifierLock) {
                    val pair = getOrCreateClassifierLocked() ?: return@withContext null
                    val categories = pair.second
                        .classify(TensorImage.fromBitmap(decodedBitmap))
                        .firstOrNull()
                        ?.categories
                        ?.sortedByDescending { it.score }
                        .orEmpty()
                    val mapped = categories.map { cat ->
                        val fallbackLabel = if (isGerman) "Klasse ${cat.index}" else "Class ${cat.index}"
                        val resolvedLabel = cat.label.trim().ifBlank {
                            externalLabels.getOrNull(cat.index) ?: fallbackLabel
                        }
                        ImageLabel(label = resolvedLabel, score = cat.score)
                    }
                    pair.first to mapped
                }
            } finally {
                decodedBitmap.recycle()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri?,
        isGerman: Boolean
    ): BehaviorAnalysisResult {
        val ctx = appContext
        val remoteConfig = visionSettingsStore?.loadConfig()

        // 1) Opt-in external open Vision provider (Ollama, OpenRouter, Mistral Pixtral, Hugging Face, Custom)
        if (imageUri != null && ctx != null && remoteConfig?.isReadyForRemoteAnalysis == true) {
            val apiKey = visionSettingsStore.loadApiKeyFor(remoteConfig.provider)
            val remoteOutcome = openVisionService.analyzePetImage(
                context = ctx,
                config = remoteConfig,
                apiKey = apiKey,
                species = species,
                imageDescription = imageDescription,
                imageUri = imageUri,
                isGerman = isGerman
            )
            return remoteOutcome.getOrElse { err ->
                if (isGerman) BehaviorAnalysisResult(
                    emotionTitle = "Externe Bildanalyse fehlgeschlagen",
                    emotionCategory = "UNKLAR",
                    confidencePercent = 0,
                    stressLevel = 0,
                    summaryGerman = err.message ?: "Die Anfrage an ${remoteConfig.provider.labelDe} konnte nicht abgeschlossen werden.",
                    detailedMeaning = "Prüfe in den Einstellungen die Server-URL, den Modellnamen, deinen API-Schlüssel und die Internet- bzw. Netzwerkverbindung.",
                    whatToDo = listOf(
                        "In den „Einstellungen → Fotoerkennung“ auf „Verbindung prüfen“ tippen.",
                        "Alternativ ein lokales .tflite-Modell nutzen oder die Körpermerkmale manuell einschätzen."
                    ),
                    whatToAvoid = listOf(
                        "Aus einer fehlgeschlagenen Anfrage keine Rasse oder Stimmung ableiten."
                    ),
                    expertBioInsight = "Anbieter: ${remoteConfig.provider.labelDe} (von dir aktiviert, ohne Google).",
                    isOfflineEngine = false
                ) else AiEnglishCopy.remoteAnalysisFailed(remoteConfig.provider.label(false), err.message)
            }
        }

        // 2) No local model and no remote provider configured
        if (imageUri != null && !isLocalVisionModelAvailable()) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Kein Bildmodell eingerichtet",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = "Dein Foto wurde nur lokal geöffnet – es wurde keine Rasse und kein Verhalten automatisch aus dem Bild erkannt.",
                detailedMeaning = "Du kannst in den Einstellungen entweder ein lokales .tflite-Rassenmodell importieren (z. B. Stanford Dogs oder Oxford-IIIT Pet) oder optional einen eigenen Bilddienst wie Ollama, OpenRouter, Mistral Pixtral oder Hugging Face aktivieren.",
                whatToDo = listOf(
                    "Öffne „Einstellungen → Fotoerkennung“, um ein .tflite-Modell oder einen freien Bilddienst einzurichten.",
                    "Alternativ nutze den Tab „Merkmale“ für eine sofortige Einschätzung ohne Internet.",
                    "Wähle die Rasse deines Tieres bei Bedarf manuell aus der Rassenliste."
                ),
                whatToAvoid = listOf(
                    "Aus einem Foto allein keine sichere Verhaltens- oder Rasseaussage ableiten.",
                    "Dein Tier nicht unnötig weiter fotografieren oder bedrängen."
                ),
                expertBioInsight = "Wikipedia und DuckDuckGo sind reine Textdienste und können keine hochgeladenen Fotos auswerten.",
                isOfflineEngine = true
            ) else AiEnglishCopy.noImageModelConfigured()
        }

        // 3) Local .tflite model inference (bundled or imported)
        val localResult = imageUri?.let { classifyImageTopMatches(it, isGerman) }
        if (imageUri != null && localResult == null) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Foto konnte nicht ausgewertet werden",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = "Das ausgewählte Bild konnte mit dem lokalen Modell nicht gelesen oder klassifiziert werden.",
                detailedMeaning = "Es wurde keine Verhaltens- oder Rasseneinschätzung erstellt. Mögliche Ursachen sind ein nicht unterstütztes Bildformat oder ein inkompatibles .tflite-Modell.",
                whatToDo = listOf(
                    "Ein anderes JPEG- oder PNG-Foto auswählen.",
                    "In den Einstellungen prüfen, ob das importierte .tflite-Modell gültig ist.",
                    "Die Beobachtung im Tab „Merkmale“ manuell eintragen."
                ),
                whatToAvoid = listOf(
                    "Keine Einschätzung aus einer fehlgeschlagenen Bildprüfung ableiten.",
                    "Das Tier nicht durch wiederholtes Fotografieren unter Druck setzen."
                ),
                expertBioInsight = "Eine fehlgeschlagene Bildprüfung liefert keinen verlässlichen Hinweis auf Stimmung oder Rasse.",
                isOfflineEngine = true
            ) else AiEnglishCopy.localModelReadFailed()
        }

        if (localResult != null) {
            val (_, rawMatches) = localResult
            val petMatches = rawMatches.filter { BreedLabelMapper.isLikelyPetLabel(it.label) }
            val speciesMatches = petMatches.filter {
                if (species == PetSpecies.DOG) BreedLabelMapper.looksLikeDog(it.label)
                else BreedLabelMapper.looksLikeCat(it.label)
            }
            val relevantMatches = speciesMatches.ifEmpty { petMatches }
            val topMatch = relevantMatches.firstOrNull()

            if (topMatch == null) {
                return if (isGerman) BehaviorAnalysisResult(
                    emotionTitle = "Kein Tier eindeutig im Bild erkannt",
                    emotionCategory = "UNKLAR",
                    confidencePercent = 0,
                    stressLevel = 0,
                    summaryGerman = "Auf dem Foto konnte keine Hunde- oder Katzenrasse zuverlässig erkannt werden. Oft passiert das bei ungünstigem Licht, großer Entfernung oder wenn viel Hintergrund (z. B. Sofa oder Decke) zu sehen ist.",
                    detailedMeaning = "Allgemeine Offline-Bildmodelle kennen nur typische Fotos reinrassiger Tiere und verwechseln Alltagsgegenstände leicht mit dem Hintergrund. Stimmung oder Verhalten lassen sich daraus ohnehin nicht ablesen.",
                    whatToDo = listOf(
                        "Ein näheres, helles Foto von Kopf und Körper vor ruhigem Hintergrund wählen.",
                        "Im Tab „Merkmale“ die Körperhaltung deines Tieres direkt einordnen.",
                        "Für bessere Rasse- und Verhaltenserkennung optional einen Bilddienst in den Einstellungen aktivieren."
                    ),
                    whatToAvoid = listOf(
                        "Aus einem unsicheren Foto keine voreilige Rasse- oder Verhaltenseinschätzung ableiten."
                    ),
                    expertBioInsight = "Die Prüfung lief vollständig offline auf deinem Gerät.",
                    isOfflineEngine = true
                ) else AiEnglishCopy.noPetDetected()
            }

            val topPercent = (topMatch.score * 100).toInt().coerceIn(1, 99)
            if (topPercent < 20) {
                return if (isGerman) BehaviorAnalysisResult(
                    emotionTitle = "Erkennung zu unsicher",
                    emotionCategory = "UNKLAR",
                    confidencePercent = topPercent,
                    stressLevel = 0,
                    summaryGerman = "Die Ähnlichkeit im Foto war zu gering, um seriös eine Rasse vorzuschlagen.",
                    detailedMeaning = "Bei Mischlingen, Welpen, seitlichen Aufnahmen oder unruhigem Hintergrund verteilt sich die Wahrscheinlichkeit auf zu viele ähnliche Klassen.",
                    whatToDo = listOf(
                        "Ein schärferes Foto von vorne bei Tageslicht probieren.",
                        "Die Rasse bei Bedarf manuell oben im Profil auswählen.",
                        "Die aktuelle Stimmung einfach im Tab „Merkmale“ einschätzen."
                    ),
                    whatToAvoid = listOf(
                        "Niedrige Prozentwerte nicht als Rassen-Nachweis werten."
                    ),
                    expertBioInsight = "Vollständig offline verarbeitet – ohne Datenübertragung.",
                    isOfflineEngine = true
                ) else AiEnglishCopy.lowConfidence(topPercent)
            }

            val matchedBreed = BreedLabelMapper.matchBreed(topMatch.label)?.let {
                com.example.data.breed.BreedDatabase.localize(it, isGerman)
            }
            val topDisplayName = matchedBreed?.nameGerman ?: BreedLabelMapper.displayNameForLabel(topMatch.label, isGerman)
            val formattedAlternatives = relevantMatches.take(3).joinToString(" • ") {
                val pct = (it.score * 100).toInt()
                val altName = BreedLabelMapper.matchBreed(it.label)
                    ?.let { b -> com.example.data.breed.BreedDatabase.localize(b, isGerman).nameGerman }
                    ?: BreedLabelMapper.displayNameForLabel(it.label, isGerman)
                if (isGerman) "$altName ($pct %)" else "$altName ($pct%)"
            }
            val isMixedHint = topPercent < 70 ||
                (relevantMatches.size >= 2 && (topMatch.score - relevantMatches[1].score) < 0.2f)

            val summaryText = buildString {
                if (isGerman) {
                    append("Mögliche Ähnlichkeit: $topDisplayName ($topPercent %).")
                    if (isMixedHint) {
                        append("\nHinweis: Weil das Ergebnis nicht eindeutig ist, könnte es sich auch um einen Mischling oder eine ähnliche Rasse handeln.")
                    }
                    if (matchedBreed != null) {
                        append("\n\nRasse-Hinweis (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}")
                    }
                } else {
                    append("Possible similarity: $topDisplayName ($topPercent%).")
                    if (isMixedHint) {
                        append("\nNote: Because the result is not definitive, your pet could also be a mixed breed or a similar breed.")
                    }
                    if (matchedBreed != null) {
                        append("\n\nBreed note (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}")
                    }
                }
            }

            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Rassen-Vermutung – Verhalten bitte manuell prüfen",
                emotionCategory = "UNKLAR",
                confidencePercent = topPercent,
                stressLevel = 0,
                summaryGerman = summaryText,
                detailedMeaning = "Mögliche Treffer: $formattedAlternatives.\n\nHinweis: Ein lokales Offline-Modell vergleicht nur das Aussehen mit bekannten Rassen – es erkennt weder Mischlinge noch Gefühle oder Stress.",
                whatToDo = listOf(
                    "Nutze den Tab „Merkmale“, um die aktuelle Stimmung deines Tieres einzuordnen.",
                    "Für Mischlinge oder eine echte Beschreibung des Verhaltens kannst du in den Einstellungen optional einen eigenen Bilddienst aktivieren."
                ),
                whatToAvoid = listOf(
                    "Die Prozentzahl nicht als gesicherten Rassennachweis werten.",
                    "Nicht allein aus einem Standbild auf Stress oder Wohlbefinden schließen."
                ),
                expertBioInsight = "Vollständig offline auf deinem Gerät ausgewertet.",
                isOfflineEngine = true,
                breedName = matchedBreed?.nameGerman ?: topDisplayName,
                breedQuirks = matchedBreed?.typicalBodyLanguageQuirks
            ) else BehaviorAnalysisResult(
                emotionTitle = "Breed guess — check behavior manually",
                emotionCategory = "UNKLAR",
                confidencePercent = topPercent,
                stressLevel = 0,
                summaryGerman = summaryText,
                detailedMeaning = "Possible matches: $formattedAlternatives.\n\nNote: A local offline model only compares appearance against known breeds — it does not recognize mixed breeds, feelings, or stress.",
                whatToDo = listOf(
                    "Use the Features tab to evaluate your pet's current mood.",
                    "For mixed breeds or real behavioral descriptions, you can optionally enable a vision provider in Settings."
                ),
                whatToAvoid = listOf(
                    "Do not treat the percentage as confirmed breed proof.",
                    "Do not judge stress or well-being from a single still photo."
                ),
                expertBioInsight = "Evaluated completely offline on your device.",
                isOfflineEngine = true,
                breedName = matchedBreed?.nameGerman ?: topDisplayName,
                breedQuirks = matchedBreed?.typicalBodyLanguageQuirks
            )
        }

        // Text-based situation fallback when no photo was selected
        val lower = imageDescription.lowercase()
        return when {
            lower.contains("wedeln") || lower.contains("spiel") || lower.contains("glücklich") ||
                lower.contains("wag") || lower.contains("play") || lower.contains("happy") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PRICKED_FORWARD,
                        tail = TailPosture.LOW_SWEEPING_WAG,
                        eyes = EyePosture.SOFT_BLINKING,
                        mouth = MouthPosture.RELAXED_PANTING,
                        body = BodyPosture.PLAY_BOW
                    ),
                    isGerman = isGerman
                )
            }
            lower.contains("angst") || lower.contains("zitter") || lower.contains("geduckt") || lower.contains("ohren hinten") || lower.contains("gähn") || lower.contains("lippenleck") ||
                lower.contains("fear") || lower.contains("trembl") || lower.contains("crouch") || lower.contains("yawn") || lower.contains("lip lick") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PINNED_BACK,
                        tail = TailPosture.TUCKED_BETWEEN_LEGS,
                        eyes = EyePosture.WHALE_EYE,
                        mouth = MouthPosture.FREQUENT_YAWNING,
                        body = BodyPosture.CROUCHED_LOW
                    ),
                    isGerman = isGerman
                )
            }
            lower.contains("seitlich") || lower.contains("flugzeug") || lower.contains("kraul") ||
                lower.contains("airplane") || lower.contains("twitch") || lower.contains("petting") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.FLATTENED_AIRPLANE,
                        tail = TailPosture.TWITCHING_TIP,
                        eyes = EyePosture.DILATED_PUPILS,
                        mouth = MouthPosture.CLOSED_TIGHT,
                        body = BodyPosture.CROUCHED_LOW
                    ),
                    isGerman = isGerman
                )
            }
            lower.contains("knurr") || lower.contains("zähne") || lower.contains("starr") || lower.contains("steif") || lower.contains("fixier") ||
                lower.contains("growl") || lower.contains("teeth") || lower.contains("stare") || lower.contains("stiff") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PRICKED_FORWARD,
                        tail = TailPosture.HIGH_STIFF_WAG,
                        eyes = EyePosture.HARD_STARE,
                        mouth = MouthPosture.TIGHT_LIP_CURL,
                        body = BodyPosture.STIFF_FROZEN
                    ),
                    isGerman = isGerman
                )
            }
            else -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.RELAXED,
                        tail = if (species == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP,
                        eyes = EyePosture.SOFT_BLINKING,
                        mouth = MouthPosture.RELAXED_PANTING,
                        body = BodyPosture.LOOSE_WIGGLY
                    ),
                    isGerman = isGerman
                )
            }
        }
    }

    private fun analyzeDog(obs: PostureObservation, isGerman: Boolean): BehaviorAnalysisResult {
        // High Alert / Defensive Threat
        if (obs.mouth == MouthPosture.TIGHT_LIP_CURL || (obs.eyes == EyePosture.HARD_STARE && obs.body == BodyPosture.STIFF_FROZEN)) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Warnung und Distanzforderung",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 96,
                stressLevel = 9,
                summaryGerman = "Dein Hund fühlt sich stark bedrängt oder bedroht und bittet deutlich um Abstand.",
                detailedMeaning = "Sichtbare Zähne, eine steife Körperhaltung und ein starrer Blick sind ernste Warnsignale. Der Hund möchte keinen Konflikt, sondern dass die unangenehme Situation sofort beendet wird.",
                whatToDo = listOf(
                    "Sofort Abstand vergrößern und dich leicht seitlich abwenden",
                    "Den Blickkontakt ruhig lösen und den Hund nicht anstarren",
                    "Mit ruhiger, tiefer Stimme sprechen und die Situation entspannen",
                    "Kinder oder Gäste ruhig zurücktreten lassen"
                ),
                whatToAvoid = listOf(
                    "Knurren oder Zähnezeigen niemals bestrafen – es ist eine wichtige Vorwarnung",
                    "Nicht auf den Hund zugehen oder dich über ihn beugen",
                    "Keine hektischen Bewegungen und keine laute Stimme"
                ),
                expertBioInsight = "Gut zu wissen: Knurren gehört zur normalen Kommunikation. Wird es unterdrückt, verliert der Hund eine wichtige Möglichkeit, rechtzeitig zu warnen.",
                isOfflineEngine = true
            ) else AiEnglishCopy.dogWarning()
        }

        // Playful Invitation
        if (obs.body == BodyPosture.PLAY_BOW || (obs.tail == TailPosture.LOW_SWEEPING_WAG && obs.body == BodyPosture.LOOSE_WIGGLY)) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Spielfreude und Einladung",
                emotionCategory = "SPIEL_AUFREGUNG",
                confidencePercent = 94,
                stressLevel = 2,
                summaryGerman = "Dein Hund ist gut gelaunt und lädt dich oder andere Hunde zum Spielen ein.",
                detailedMeaning = "Der tief abgesenkte Vorderkörper zusammen mit weichem Blick und lockerer Bewegung bedeutet bei Hunden fast immer: „Was jetzt folgt, ist nur Spaß.“",
                whatToDo = listOf(
                    "Die Einladung ruhig mit einem Lieblingsspielzeug erwidern",
                    "Freundlich und entspannt loben",
                    "Zwischendurch kleine Such- oder Zerrspiele einbauen"
                ),
                whatToAvoid = listOf(
                    "Das Spiel nicht abrupt und verärgert abbrechen",
                    "Den Hund nicht überdrehen lassen – bei starkem Hecheln eine kurze Trinkpause einlegen"
                ),
                expertBioInsight = "Gut zu wissen: Das tiefe Verbeugen vor dem Spielen ist eines der am besten untersuchten Signale in der Hundekommunikation.",
                isOfflineEngine = true
            ) else AiEnglishCopy.dogPlay()
        }

        // Fear & Calming Signals
        if (obs.tail == TailPosture.TUCKED_BETWEEN_LEGS || obs.eyes == EyePosture.WHALE_EYE || obs.ears == EarPosture.PINNED_BACK || obs.mouth == MouthPosture.FREQUENT_YAWNING) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Stress und Beschwichtigung",
                emotionCategory = "STRESS_BESCHWICHTIGUNG",
                confidencePercent = 91,
                stressLevel = 7,
                summaryGerman = "Dein Hund fühlt sich unwohl oder verunsichert und versucht, die Situation zu beruhigen.",
                detailedMeaning = "Gähnen ohne Müdigkeit, sichtbares Augenweiß und eine eingezogene Rute sind klassische Beschwichtigungssignale nach Turid Rugaas. Dein Hund wünscht sich mehr Ruhe und Raum.",
                whatToDo = listOf(
                    "Den Auslöser (etwa Lärm, Besuch oder Enge) erkennen und Abstand schaffen",
                    "Einen geschützten Rückzugsort wie Körbchen oder Box anbieten",
                    "Den Hund selbst entscheiden lassen, ob er Nähe sucht",
                    "Sanft an der Brust streicheln, nur wenn er von sich aus Kontakt hält"
                ),
                whatToAvoid = listOf(
                    "Nicht von oben über den Kopf streicheln",
                    "Nicht laut werden oder für Unsicherheit tadeln",
                    "Den Hund nicht festhalten oder zum Aushalten zwingen"
                ),
                expertBioInsight = "Gut zu wissen: Hunde setzen über 30 verschiedene Beschwichtigungssignale ein, um Spannungen friedlich abzubauen. Kurzes Lippenlecken und Gähnen gehören zu den häufigsten.",
                isOfflineEngine = true
            ) else AiEnglishCopy.dogStress()
        }

        // High Stiff Wag / Territorial Tension
        if (obs.tail == TailPosture.HIGH_STIFF_WAG && obs.ears == EarPosture.PRICKED_FORWARD) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Hohe Erregung und Anspannung",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 88,
                stressLevel = 6,
                summaryGerman = "Eine hoch getragene, steif wedelnde Rute bedeutet nicht automatisch Freude, sondern oft deutliche Anspannung.",
                detailedMeaning = "Nicht jedes Wedeln ist freundlich gemeint. Steht die Rute senkrecht nach oben und bewegt sich kurz und fest, zeigt der Hund hohe Wachsamkeit oder mögliche Konfliktbereitschaft.",
                whatToDo = listOf(
                    "Den Hund ruhig aus dem starren Blick lösen und ansprechen",
                    "Die Aufmerksamkeit mit einem bekannten Signal wie „Schau“ umlenken",
                    "Einen kleinen Bogen gehen, statt frontal auf den Reiz zuzulaufen"
                ),
                whatToAvoid = listOf(
                    "Nicht einfach davon ausgehen, dass er „nur Hallo sagen“ möchte",
                    "Nicht ruckartig an der Leine ziehen – das verstärkt die Spannung oft"
                ),
                expertBioInsight = "Gut zu wissen: Verhaltensstudien zeigen, dass die Richtung des Wedelns eine Rolle spielt – lockeres Wedeln nach rechts deutet häufiger auf Neugier hin, steifes Wedeln nach links eher auf Zurückhaltung.",
                isOfflineEngine = true
            ) else AiEnglishCopy.dogStiffWag()
        }

        // Default Relaxed Contentment
        return if (isGerman) BehaviorAnalysisResult(
            emotionTitle = "Entspannt und zufrieden",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 95,
            stressLevel = 1,
            summaryGerman = "Dein Hund wirkt sicher, entspannt und rundum wohl.",
            detailedMeaning = "Weiche Gesichtszüge, eine locker getragene Rute und entspannte Muskeln sprechen für einen ruhigen Zustand. Dein Hund fühlt sich in seiner Umgebung geborgen.",
            whatToDo = listOf(
                "Diesen ruhigen Moment einfach genießen",
                "Sanfte Streicheleinheiten anbieten, wenn er sie annimmt",
                "Ausreichend Ruhezeiten ermöglichen (erwachsene Hunde schlafen oft 16 bis 18 Stunden täglich)"
            ),
            whatToAvoid = listOf(
                "Den Hund im Tiefschlaf nicht unnötig stören",
                "Nicht plötzlich oder hektisch aufwecken"
            ),
            expertBioInsight = "Gut zu wissen: Wenn ein Hund entspannt auf der Seite oder dem Rücken schläft und den Bauch ungeschützt lässt, zeigt das großes Vertrauen.",
            isOfflineEngine = true
        ) else AiEnglishCopy.dogRelaxed()
    }

    private fun analyzeCat(obs: PostureObservation, isGerman: Boolean): BehaviorAnalysisResult {
        // High Distress / Arched Back
        if (obs.body == BodyPosture.ARCHED_BACK || obs.tail == TailPosture.PUFFED_UP) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Starke Abwehr und Angst",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 97,
                stressLevel = 10,
                summaryGerman = "Deine Katze ist in höchster Alarmbereitschaft und versucht, größer zu wirken.",
                detailedMeaning = "Der gewölbte Rücken mit buschig aufgestelltem Schwanz dient der Abschreckung. Die Katze fühlt sich akut bedroht und kann sich bei weiterer Annäherung mit Krallen oder Zähnen wehren.",
                whatToDo = listOf(
                    "Sofort stehen bleiben und langsam zwei bis drei Schritte zurückgehen",
                    "Einen freien Fluchtweg nach oben oder in einen ruhigen Raum lassen",
                    "Kinder und andere Tiere ruhig aus dem Raum führen",
                    "Abwarten, bis sich Fell und Atmung von selbst beruhigen"
                ),
                whatToAvoid = listOf(
                    "Die Katze jetzt niemals anfassen oder hochheben",
                    "Sie nicht bedrängen oder in eine Ecke treiben"
                ),
                expertBioInsight = "Gut zu wissen: Das Aufstellen des Fells erfolgt reflexartig durch winzige Muskeln an den Haarwurzeln, sobald Stresshormone ausgeschüttet werden.",
                isOfflineEngine = true
            ) else AiEnglishCopy.catDefense()
        }

        // Irritation / Overstimulation
        if (obs.ears == EarPosture.FLATTENED_AIRPLANE || obs.tail == TailPosture.TWITCHING_TIP) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Reizüberflutung und Unruhe",
                emotionCategory = "STRESS_BESCHWICHTIGUNG",
                confidencePercent = 92,
                stressLevel = 6,
                summaryGerman = "Deine Katze zeigt erste Zeichen von Überreizung – häufig kurz vor einem abwehrenden Schnappen oder Krallenhieb.",
                detailedMeaning = "Wenn die Schwanzspitze unruhig zuckt oder die Ohren seitlich abkippen, schlägt Wohlbefinden schnell in Anspannung um. Berührungen können sich dann unangenehm anfühlen.",
                whatToDo = listOf(
                    "Das Streicheln oder Bürsten ruhig beenden",
                    "Die Hände langsam wegnehmen und Raum geben",
                    "Die Katze selbst gehen lassen, wenn sie möchte"
                ),
                whatToAvoid = listOf(
                    "Nicht weiter streicheln, nur weil sie noch schnurrt – Katzen schnurren gelegentlich auch bei Stress",
                    "Den empfindlichen Bauch nicht anfassen, wenn die Ohren unruhig werden"
                ),
                expertBioInsight = "Gut zu wissen: Viele Katzen reagieren nach einigen Minuten intensiven Streichelns empfindlich auf Berührungen. Ein kurzes Innehalten beugt Konflikten zuverlässig vor.",
                isOfflineEngine = true
            ) else AiEnglishCopy.catOverstimulation()
        }

        // Question mark tail & slow blink
        if (obs.tail == TailPosture.QUESTION_MARK_UP || obs.eyes == EyePosture.SOFT_BLINKING) {
            return if (isGerman) BehaviorAnalysisResult(
                emotionTitle = "Zuneigung und Vertrauen",
                emotionCategory = "WOHLBEFINDEN",
                confidencePercent = 96,
                stressLevel = 1,
                summaryGerman = "Deine Katze begrüßt dich freundlich und zeigt deutliches Vertrauen.",
                detailedMeaning = "Ein aufrecht getragener Schwanz mit leicht gebogener Spitze ist ein typisches Begrüßungssignal. Langsames Blinzeln gilt in der Katzensprache als Zeichen von Entspannung und Zuneigung.",
                whatToDo = listOf(
                    "Langsam zurückblinzeln, um Freundlichkeit zu erwidern",
                    "Den Handrücken oder einen Finger zum Schnuppern anbieten",
                    "Sanft an Wangen oder Kinn kraulen, sofern sie es sucht"
                ),
                whatToAvoid = listOf(
                    "Nicht starr und ohne Blinzeln ansehen",
                    "Nicht hektisch nach ihr greifen"
                ),
                expertBioInsight = "Gut zu wissen: Verhaltensstudien aus dem Jahr 2020 zeigen, dass Katzen deutlich häufiger auf Menschen zugehen, die sie zuvor langsam anblinzeln.",
                isOfflineEngine = true
            ) else AiEnglishCopy.catAffection()
        }

        // Default Relaxed Cat
        return if (isGerman) BehaviorAnalysisResult(
            emotionTitle = "Ruhig und ausgeglichen",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 93,
            stressLevel = 1,
            summaryGerman = "Deine Katze wirkt entspannt und genießt die ruhige Umgebung.",
            detailedMeaning = "Die Ohren sind locker ausgerichtet, die Atmung geht gleichmäßig und die Pfoten sind oft bequem unter dem Körper eingerollt.",
            whatToDo = listOf(
                "Den ruhigen Moment respektieren",
                "Einen warmen, sonnigen oder erhöhten Ruheplatz anbieten"
            ),
            whatToAvoid = listOf(
                "Keine plötzlichen lauten Geräusche direkt neben dem Schlafplatz"
            ),
            expertBioInsight = "Gut zu wissen: Ausgewachsene Katzen schlafen durchschnittlich 12 bis 16 Stunden pro Tag, ältere Tiere oft noch etwas länger.",
            isOfflineEngine = true
        ) else AiEnglishCopy.catRelaxed()
    }

    override suspend fun askPetAdvice(
        species: PetSpecies,
        query: String,
        isGerman: Boolean
    ): String {
        val q = query.lowercase().trim()
        val isDog = species == PetSpecies.DOG

        // 1. Spezifische Futter- & Giftstoffabfrage (DE + EN) ohne Substring-Fehlalarme (z. B. "eat" in "heatstroke")
        val wordTokens = Regex("[a-zäöüß]+").findAll(q).map { it.value }.toSet()

        val exactFoodTokens = setOf(
            "gum", "nut", "nuts", "oat", "oats", "bone", "bones", "milk", "rice", "meat",
            "fish", "beer", "wine", "lime", "cola", "cake", "pork", "beef", "ham", "egg", "eggs",
            "bier", "wein", "reis", "brot", "huhn", "rind", "pilz", "pilze", "nuss", "nuesse", "nüsse",
            "lauch", "keks", "kekse", "mett", "toast", "chips", "fries", "candy", "sugar", "bread",
            "pasta", "cream", "apple", "apples", "berry", "berries", "onion", "onions", "grape", "grapes",
            "lily", "lilies", "lilie", "lilien", "cheese", "yogurt", "garlic", "leek", "chive", "chives",
            "lemon", "lemons", "orange", "oranges", "citrus", "carrot", "carrots", "tomato", "tomatoes",
            "potato", "potatoes", "pepper", "peppers", "spinach", "pumpkin", "banana", "bananas",
            "salmon", "chicken", "coffee", "cocoa", "cookie", "cookies", "walnut", "walnuts", "raisin", "raisins",
            "pizza", "burger", "salami", "pommes", "salat"
        )
        val compoundFoodKeywords = listOf(
            "zitrone", "mandarine", "zitrus", "grapefruit", "limette",
            "schokolade", "chocolate", "kakao", "theobromin", "praline", "nutella",
            "xylit", "xylitol", "birkenzucker", "kaugummi", "suessstoff", "süßstoff", "sweetener", "sorbit",
            "zwiebel", "knoblauch", "schnittlauch", "baerlauch", "bärlauch",
            "weintraube", "traube", "rosine", "korinthe",
            "avocado", "persin", "macadamia", "walnuss", "haselnuss", "erdnuss",
            "kaffee", "espresso", "koffein", "caffeine", "energy drink",
            "alkohol", "alcohol", "schnaps",
            "knochen", "graete", "gräte", "rippchen", "gefluegelknochen", "geflügelknochen",
            "milch", "sahne", "kaese", "käse", "joghurt", "laktose",
            "kartoffel", "nudel", "haferflocken", "fleisch", "lachs", "fisch", "schwein",
            "apfel", "banane", "beere", "erdbeere", "strawberry", "heidelbeere", "blueberry", "himbeere", "raspberry",
            "karotte", "moehre", "möhre", "gurke", "cucumber", "zucchini", "kuerbis", "kürbis",
            "paprika", "tomate", "aubergine", "spinat", "mangold", "mushroom",
            "doener", "döner", "currywurst", "gummibaer", "gummibär", "bonbon", "zucker", "kuchen",
            "ibuprofen", "paracetamol", "aspirin", "monstera", "oleander", "eibe"
        )
        val looksLikeHealthOrBehaviorTopic = listOf(
            "pfote", "lecken", "paw", "lick", "transportbox", "kiste", "carrier", "crate",
            "gewitter", "silvester", "feuerwerk", "firework", "thunder", "storm", "panik", "angst", "anxious", "anxiety",
            "unsauber", "pinkelt", "klo", "harn", "litter", "pee", "urin",
            "magendrehung", "bloat", "gdv", "durchfall", "morosch", "schonkost", "diarrhea",
            "gras", "grass", "knurren", "beissen", "beißen", "aggression", "growl", "bite",
            "schnurren", "purr", "entwurmen", "wurm", "parasit", "zecke", "deworm", "tick",
            "heatstroke", "hitzschlag", "bett", "bed", "frisst nicht", "won't eat", "not eating"
        ).any { q.contains(it) }

        val hasSpecificFoodTerm = exactFoodTokens.any { it in wordTokens } ||
            compoundFoodKeywords.any { q.contains(it) } ||
            ToxicFoodDatabase.search(q, species, isGerman = isGerman).isNotEmpty()

        val hasExplicitToxinIntent = !looksLikeHealthOrBehaviorTopic && (
            "giftig" in wordTokens ||
                "toxic" in wordTokens ||
                "poison" in wordTokens ||
                "poisonous" in wordTokens ||
                "vergiftung" in wordTokens
            )

        val looksLikeFoodQuery = hasSpecificFoodTerm || hasExplicitToxinIntent

        if (looksLikeFoodQuery) {
            val eval = ToxicFoodDatabase.evaluateFoodQuery(q, species, isGerman = isGerman)
            return if (isGerman) {
                val levelBadge = when (eval.level) {
                    ToxicityLevel.TOXIC -> "🚨 HOCHGIFTIG / NOTFALL"
                    ToxicityLevel.CAUTION -> "⚠️ VORSICHT / UNVERTRÄGLICH"
                    ToxicityLevel.SAFE -> "✅ UNBEDENKLICH / GESUNDER SNACK"
                }
                buildString {
                    appendLine("$levelBadge: ${eval.nameGerman}")
                    appendLine("• Bewertung für ${species.germanName}: ${eval.level.labelDe}")
                    appendLine("• Inhaltsstoff / Gefahr: ${eval.toxicAgent}")
                    appendLine("• Typische Symptome: ${eval.symptoms}")
                    appendLine("• Tierärztlicher Rat: ${eval.emergencyAdvice}")
                    if (!eval.safeServingTip.isNullOrBlank()) {
                        appendLine("• Fütterungshinweis: ${eval.safeServingTip}")
                    }
                }.trim()
            } else {
                val levelBadge = when (eval.level) {
                    ToxicityLevel.TOXIC -> "🚨 HIGHLY TOXIC / EMERGENCY"
                    ToxicityLevel.CAUTION -> "⚠️ CAUTION / INTOLERANCE"
                    ToxicityLevel.SAFE -> "✅ SAFE / HEALTHY SNACK"
                }
                buildString {
                    appendLine("$levelBadge: ${eval.nameGerman}")
                    appendLine("• Assessment for ${species.localizedName(false)}: ${eval.level.label(false)}")
                    appendLine("• Compound / Hazard: ${eval.toxicAgent}")
                    appendLine("• Typical symptoms: ${eval.symptoms}")
                    appendLine("• Veterinary advice: ${eval.emergencyAdvice}")
                    if (!eval.safeServingTip.isNullOrBlank()) {
                        appendLine("• Serving tip: ${eval.safeServingTip}")
                    }
                }.trim()
            }
        }

        if (!isGerman) {
            return AiEnglishCopy.adviceReply(species, q)
        }

        // 2. Fundierte Verhaltens-, Gesundheits- und Alltagsberatung (Deutsch)
        return when {
            q.contains("pfote") || q.contains("lecken") -> {
                if (isDog) {
                    "Intensives Pfotenlecken beim Hund kann mehrere Ursachen haben: 1. Allergien (Grasmilben, Futtermittelallergie), 2. Mechanische Reizung (Streusalz im Winter, Dornen, eingewachsene Haare/Fremdkörper), 3. Stress oder Langeweile (Übersprungsverhalten/Leckdermatitis). Untersuche vorsichtig die Zehenzwischenräume auf Rötungen und wasche die Pfoten nach dem Spaziergang mit lauwarmem Wasser ab."
                } else {
                    "Katzen betreiben intensive Fellpflege. Wenn die Pfote jedoch kahlgeleckt wird oder Schwellungen sichtbar sind, liegt häufig eine Verletzung der Kralle, ein Insektenstich oder eine schmerzhafte Gelenkentzündung (Arthrose) vor. Bei geröteter Haut tierärztlich abklären lassen."
                }
            }
            q.contains("transportbox") || q.contains("kiste") || q.contains("box") -> {
                "Tipp für entspanntes Boxentraining: 1. Die Transportbox nicht im Keller verstecken, sondern dauerhaft offen im Wohnraum als gemütliche Schlafhöhle aufstellen. 2. Eine vertraut riechende Kuscheldecke und gelegentlich ein Lieblingsleckerli hineinlegen. 3. Erst wenn das Tier freiwillig darin schläft, die Tür für wenige Sekunden schließen, belohnen und sofort wieder öffnen. So wird die Box nicht mehr automatisch mit dem Tierarztbesuch verknüpft."
            }
            q.contains("gewitter") || q.contains("silvester") || q.contains("feuerwerk") || q.contains("panik") || q.contains("angst") -> {
                "Bei akuter Geräuschangst (${species.germanName}): 1. Einen abgedunkelten, fensterlosen Rückzugsort anbieten (z. B. Bad oder Schrankecke mit Decken). 2. Rollos schließen, beruhigende Musik oder leises weißes Rauschen laufen lassen. 3. Nicht in Panik übermäßig trösten (kann die Angst bestätigen), sondern ruhige, souveräne Präsenz zeigen. 4. Bei extremer Phobie rechtzeitig mit dem Tierarzt über tiergerechte Entspannungshilfen (z. B. Pheromone oder Adaptogene) sprechen."
            }
            q.contains("unsauber") || q.contains("pinkelt") || q.contains("klo") || q.contains("harn") -> {
                if (isDog) {
                    "Plötzliche Unsauberkeit beim Hund ist oft medizinisch bedingt (Blasenentzündung, Nierenprobleme oder Inkontinenz). Bitte immer zuerst eine Urinprobe beim Tierarzt untersuchen lassen, bevor an Verhaltensursachen wie Trennungsstress gedacht wird."
                } else {
                    "Katzenunsauberkeit ist ein Alarmsignal: 1. Zu 70 % steckt eine schmerzhafte Blasenentzündung (FLUTD / Harngrieß) dahinter – sofort tierärztlich prüfen! 2. Klomanagement: Faustregel „Anzahl Katzen + 1“ Klos, offene Schalen ohne Haube, feine klumpende Sandstreu ohne Duftstoffe. 3. Verunreinigte Stellen ausschließlich mit Enzymreiniger (ohne Ammoniak) reinigen."
                }
            }
            q.contains("magendrehung") || q.contains("bauch") && (q.contains("hart") || q.contains("aufgeblaeht")) -> {
                "🚨 LEBENSGEFAHR MAGENDREHUNG: Symptome sind erfolgloses Würgen/Erbrechen, starker Speichelfluss, unruhiges Umherwandern, flache Atmung und ein trommelartig aufgeblähter, steinharter Bauch. Das ist ein absoluter Notfall – binnen 30 bis 60 Minuten droht Kreislaufversagen! Sofort ohne Zeitverlust die nächste Tierklinik anfahren und telefonisch vorankündigen."
            }
            q.contains("durchfall") || q.contains("morosch") || q.contains("schonkost") -> {
                "Bewährte Erste-Hilfe bei akutem Magen-Darm-Infekt: Die „Morosche Karottensuppe“. Rezept: 500 g geschälte Karotten genau 60 Minuten in 1 Liter Wasser kochen, fein pürieren, 3 g Kochsalz hinzufügen und wieder mit abgekochtem Wasser auf 1 Liter auffüllen. Die beim langen Kochen entstehenden Oligosaccharide blockieren die Rezeptoren an der Darmwand, sodass Keime abgleiten. Bei Fieber, Blut im Stuhl oder Apathie sofort zum Tierarzt!"
            }
            q.contains("gras") -> {
                "Hunde und Katzen fressen instinktiv frisches Gras: 1. Es liefert wichtige Rohfaserstoffe und Folsäure, 2. regt die Darmmotorik an und 3. hilft Katzen, verschluckte Haarballen (Trichobezoare) hochzuwürgen. Solange das Gras ungespritzt ist und kein Dauererbrechen oder Blut auftritt, ist das Verhalten vollkommen normal."
            }
            q.contains("knurren") || q.contains("beissen") || q.contains("aggression") -> {
                "Wichtiges Ethologie-Grundwissen: Knurren ist ein unverzichtbares, deeskalierendes Warnsignal und bedeutet: „Ich fühle mich bedroht, bitte halte Abstand!“. Knurren niemals bestrafen! Ein bestrafter Hund lernt nur, die Warnstufe zu überspringen, und beißt beim nächsten Mal ohne Vorwarnung zu. Die richtige Reaktion: Reizquelle sofort stoppen, Abstand herstellen und die Ursache analysieren."
            }
            q.contains("schnurren") -> {
                "Katzen schnurren nicht nur bei Wohlbefinden und Entspannung! Sie nutzen das Schnurren (im Frequenzbereich 20 bis 50 Hz) auch zur Selbstberuhigung bei starken Schmerzen, Geburten oder Todesangst. Wissenschaftlich belegt ist, dass diese Vibrationen die Knochenregeneration und Wundheilung beschleunigen."
            }
            q.contains("entwurmen") || q.contains("wurm") || q.contains("parasit") || q.contains("zecke") -> {
                "Empfehlung für Parasitenvorsorge: Freigänger-Katzen und stöbernde Hunde haben ein hohes Risiko für Band- und Spulwürmer. Tierärzte empfehlen entweder alle 3 Monate eine Entwurmung oder alternativ alle 3 Monate eine 3-Tage-Sammelkotprobe im Labor testen zu lassen, um Medikamente nur gezielt bei Befall zu geben."
            }
            else -> {
                "Tipp für ${species.germanName}: Ausgeglichenheit entsteht durch das Zusammenspiel aus artgerechter Beschäftigung, artreiner Ernährung und geschützten Ruhezonen. Schau für ausführliche Praxishilfen auch in die Fachartikel im Tab „Signale“ oder nutze den Gift-Prüfer im Menü „Futter“."
            }
        }
    }
}
