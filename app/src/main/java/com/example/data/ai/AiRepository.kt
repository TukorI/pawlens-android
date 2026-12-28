package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.food.ToxicFoodDatabase
import com.example.data.network.OpenVisionService
import com.example.model.BehaviorAnalysisResult
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import com.example.model.ToxicityLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import java.io.IOException

data class VisionStatus(
    val isLocalModelReady: Boolean = false,
    val localModelName: String? = null,
    val isRemoteVisionReady: Boolean = false,
    val remoteProviderLabel: String? = null
) {
    val hasAnyVisionEngine: Boolean
        get() = isLocalModelReady || isRemoteVisionReady

    val shortBadgeDe: String
        get() = when {
            isRemoteVisionReady -> "Externe Bilderkennung aktiv: ${remoteProviderLabel.orEmpty()}"
            isLocalModelReady -> "Lokales Bildmodell aktiv: ${localModelName.orEmpty()}"
            else -> "Kein Bildmodell aktiv"
        }
}

interface AiRepository {
    suspend fun analyzePetBehavior(observation: PostureObservation): BehaviorAnalysisResult
    suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri? = null
    ): BehaviorAnalysisResult
    suspend fun askPetAdvice(species: PetSpecies, query: String): String
    fun isLocalVisionModelAvailable(): Boolean = false
    fun getVisionStatus(): VisionStatus = VisionStatus()
    fun close()
}

class LocalEthologyAiRepository(
    private val context: Context? = null,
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

    private val localModelManager: LocalModelManager? = context?.let { LocalModelManager(it) }
    private val visionSettingsStore: VisionSettingsStore? = context?.let { VisionSettingsStore(it) }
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
            remoteProviderLabel = if (remoteReady) remoteConfig?.provider?.labelDe else null
        )
    }

    private fun getOrCreateClassifier(): Pair<LocalModelInfo, ImageClassifier>? {
        val manager = localModelManager ?: return null
        val activeInfo = manager.getActiveModel() ?: return null
        val cacheKey = "${activeInfo.source}:${activeInfo.modelPathOrAsset}:${activeInfo.displayName}"
        val current = imageClassifier
        if (current != null && loadedModelKey == cacheKey) {
            return activeInfo to current
        }
        imageClassifier?.close()
        imageClassifier = null
        val created = manager.createClassifier(maxResults = 3, scoreThreshold = 0.08f) ?: return null
        loadedModelKey = cacheKey
        imageClassifier = created.second
        return created
    }

    override fun close() {
        imageClassifier?.close()
        imageClassifier = null
        loadedModelKey = null
    }

    override suspend fun analyzePetBehavior(observation: PostureObservation): BehaviorAnalysisResult {
        val baseResult = if (observation.species == PetSpecies.DOG) {
            analyzeDog(observation)
        } else {
            analyzeCat(observation)
        }
        val breedInfo = observation.breedName?.let { com.example.data.breed.BreedDatabase.findBreedByName(it) }
        return if (breedInfo != null) {
            baseResult.copy(
                breedName = breedInfo.nameGerman,
                breedQuirks = breedInfo.typicalBodyLanguageQuirks,
                summaryGerman = "${baseResult.summaryGerman}\n\nRasse-Besonderheit (${breedInfo.nameGerman}, aus deiner Auswahl): ${breedInfo.typicalBodyLanguageQuirks}"
            )
        } else {
            baseResult
        }
    }

    private suspend fun classifyImageTopMatches(uri: Uri): Pair<LocalModelInfo, List<ImageLabel>>? = withContext(Dispatchers.IO) {
        val appContext = context ?: return@withContext null
        if (!isLocalVisionModelAvailable()) return@withContext null

        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2
            }
            val decodedBitmap: Bitmap = appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
            } ?: return@withContext null

            try {
                val pair = getOrCreateClassifier() ?: return@withContext null
                val categories = pair.second
                    .classify(TensorImage.fromBitmap(decodedBitmap))
                    .firstOrNull()
                    ?.categories
                    ?.sortedByDescending { it.score }
                    .orEmpty()
                val externalLabels = localModelManager?.readImportedLabels().orEmpty()
                val mapped = categories.map { cat ->
                    val resolvedLabel = cat.label.trim().ifBlank {
                        externalLabels.getOrNull(cat.index) ?: "Klasse ${cat.index}"
                    }
                    ImageLabel(label = resolvedLabel, score = cat.score)
                }
                pair.first to mapped
            } finally {
                decodedBitmap.recycle()
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: IllegalStateException) {
            null
        }
    }

    override suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri?
    ): BehaviorAnalysisResult {
        val appContext = context
        val remoteConfig = visionSettingsStore?.loadConfig()

        // 1) Opt-in external open Vision provider (Ollama, OpenRouter, Mistral Pixtral, Hugging Face, Custom)
        if (imageUri != null && appContext != null && remoteConfig?.isReadyForRemoteAnalysis == true) {
            val apiKey = visionSettingsStore.loadApiKeyFor(remoteConfig.provider)
            val remoteOutcome = openVisionService.analyzePetImage(
                context = appContext,
                config = remoteConfig,
                apiKey = apiKey,
                species = species,
                imageDescription = imageDescription,
                imageUri = imageUri
            )
            return remoteOutcome.getOrElse { err ->
                BehaviorAnalysisResult(
                    emotionTitle = "Externe Bildanalyse fehlgeschlagen",
                    emotionCategory = "UNKLAR",
                    confidencePercent = 0,
                    stressLevel = 0,
                    summaryGerman = err.message ?: "Die Anfrage an ${remoteConfig.provider.labelDe} konnte nicht abgeschlossen werden.",
                    detailedMeaning = "Prüfe unter „Privat“ die Server-URL, den Modellnamen, deinen API-Schlüssel und die Internet- bzw. Netzwerkverbindung.",
                    whatToDo = listOf(
                        "Unter „Privat → Fotoerkennung“ auf „Verbindung prüfen“ tippen.",
                        "Alternativ ein lokales .tflite-Modell nutzen oder die Körpermerkmale manuell einschätzen."
                    ),
                    whatToAvoid = listOf(
                        "Aus einer fehlgeschlagenen Anfrage keine Rasse oder Stimmung ableiten."
                    ),
                    expertBioInsight = "Provider: ${remoteConfig.provider.labelDe} (von dir aktiviert, ohne Google).",
                    isOfflineEngine = false
                )
            }
        }

        // 2) No local model and no remote provider configured
        if (imageUri != null && !isLocalVisionModelAvailable()) {
            return BehaviorAnalysisResult(
                emotionTitle = "Kein Bildmodell eingerichtet",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = "Dein Foto wurde nur lokal geöffnet – es wurde keine Rasse und kein Verhalten automatisch aus dem Bild erkannt.",
                detailedMeaning = "Du kannst unter „Privat“ entweder ein lokales .tflite-Rassenmodell importieren (z. B. Stanford Dogs oder Oxford-IIIT Pet) oder optional einen eigenen Bilddienst wie Ollama, OpenRouter, Mistral Pixtral oder Hugging Face aktivieren.",
                whatToDo = listOf(
                    "Öffne „Privat → Fotoerkennung“, um ein .tflite-Modell oder einen freien Bilddienst einzurichten.",
                    "Alternativ nutze den Tab „Merkmale“ für eine sofortige Einschätzung ohne Internet.",
                    "Wähle die Rasse deines Tieres bei Bedarf manuell aus der Rassenliste."
                ),
                whatToAvoid = listOf(
                    "Aus einem Foto allein keine sichere Verhaltens- oder Rasseaussage ableiten.",
                    "Dein Tier nicht unnötig weiter fotografieren oder bedrängen."
                ),
                expertBioInsight = "Wikipedia und DuckDuckGo sind reine Textdienste und können keine hochgeladenen Fotos auswerten.",
                isOfflineEngine = true
            )
        }

        // 3) Local .tflite model inference (bundled or imported)
        val localResult = imageUri?.let { classifyImageTopMatches(it) }
        if (imageUri != null && localResult == null) {
            return BehaviorAnalysisResult(
                emotionTitle = "Foto konnte nicht ausgewertet werden",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = "Das ausgewählte Bild konnte mit dem lokalen Modell nicht gelesen oder klassifiziert werden.",
                detailedMeaning = "Es wurde keine Verhaltens- oder Rasseneinschätzung erstellt. Mögliche Ursachen sind ein nicht unterstütztes Bildformat oder ein inkompatibles .tflite-Modell.",
                whatToDo = listOf(
                    "Ein anderes JPEG- oder PNG-Foto auswählen.",
                    "Im Bereich „Privat“ prüfen, ob das importierte .tflite-Modell gültig ist.",
                    "Die Beobachtung im Tab „Merkmale“ manuell eintragen."
                ),
                whatToAvoid = listOf(
                    "Keine Einschätzung aus einer fehlgeschlagenen Bildprüfung ableiten.",
                    "Das Tier nicht durch wiederholtes Fotografieren unter Druck setzen."
                ),
                expertBioInsight = "Eine fehlgeschlagene Bildprüfung liefert keinen verlässlichen Hinweis auf Stimmung oder Rasse.",
                isOfflineEngine = true
            )
        }

        if (localResult != null) {
            val (modelInfo, matches) = localResult
            val topMatch = matches.firstOrNull()
            if (topMatch == null) {
                return BehaviorAnalysisResult(
                    emotionTitle = "Kein eindeutiger Treffer im Modell",
                    emotionCategory = "UNKLAR",
                    confidencePercent = 0,
                    stressLevel = 0,
                    summaryGerman = "Das lokale Modell (${modelInfo.displayName}) hat kein passendes Tiermerkmal mit ausreichender Sicherheit erkannt.",
                    detailedMeaning = "Sorge für gutes Licht, einen ruhigen Hintergrund und eine klare Aufnahme von Kopf oder Körper.",
                    whatToDo = listOf(
                        "Ein schärferes, gut beleuchtetes Foto wählen.",
                        "Die Körpermerkmale im ersten Tab manuell eintragen."
                    ),
                    whatToAvoid = listOf(
                        "Bei unsicherem Modellergebnis keine Rasse unterstellen."
                    ),
                    expertBioInsight = "Lokales Modell: ${modelInfo.displayName}",
                    isOfflineEngine = true
                )
            }

            val topPercent = (topMatch.score * 100).toInt().coerceIn(1, 99)
            val matchedBreed = BreedLabelMapper.matchBreed(topMatch.label)
            val topDisplayName = BreedLabelMapper.displayNameForLabel(topMatch.label)
            val formattedAlternatives = matches.take(3).joinToString(" • ") {
                "${BreedLabelMapper.displayNameForLabel(it.label)} (${(it.score * 100).toInt()} %)"
            }
            val isMixedHint = topPercent < 70 || matches.size >= 2 && (topMatch.score - matches[1].score) < 0.2f

            val summaryText = buildString {
                append("Mögliche Einordnung laut lokalem Modell (${modelInfo.displayName}): $topDisplayName ($topPercent %).")
                if (isMixedHint) {
                    append("\nHinweis: Da die Wahrscheinlichkeit nicht eindeutig hoch ist, könnte es sich auch um einen Mischling (z. B. Cockapoo oder andere Kreuzung) handeln.")
                }
                if (matchedBreed != null) {
                    append("\n\nRasse-Hinweis (${matchedBreed.nameGerman}): ${matchedBreed.typicalBodyLanguageQuirks}")
                }
            }

            return BehaviorAnalysisResult(
                emotionTitle = "Lokale Rassen-Vermutung – Verhalten offen",
                emotionCategory = "UNKLAR",
                confidencePercent = topPercent,
                stressLevel = 0,
                summaryGerman = summaryText,
                detailedMeaning = "Top-Treffer: $formattedAlternatives.\n\nEin lokales Rassenmodell erkennt nur visuelle Ähnlichkeiten zu seinen trainierten Rassen – nicht das Verhalten und keine Mischlinge, die nicht als eigene Klasse trainiert wurden.",
                whatToDo = listOf(
                    "Nutze den Tab „Merkmale“, um die aktuelle Stimmung deines Tieres einzuordnen.",
                    "Für Mischlinge und eine feinere Beschreibung kannst du unter „Privat“ optional Ollama, OpenRouter, Mistral Pixtral oder Hugging Face aktivieren."
                ),
                whatToAvoid = listOf(
                    "Die Prozentzahl nicht als gesicherten Rassennachweis werten.",
                    "Nicht allein aus einem Standbild auf Stress oder Wohlbefinden schließen."
                ),
                expertBioInsight = "Vollständig offline verarbeitet mit ${modelInfo.displayName}.",
                isOfflineEngine = true,
                breedName = matchedBreed?.nameGerman ?: topDisplayName,
                breedQuirks = matchedBreed?.typicalBodyLanguageQuirks
            )
        }

        // Text-based situation fallback when no photo was selected
        val lower = imageDescription.lowercase()
        return when {
            lower.contains("wedeln") || lower.contains("spiel") || lower.contains("glücklich") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PRICKED_FORWARD,
                        tail = TailPosture.LOW_SWEEPING_WAG,
                        eyes = EyePosture.SOFT_BLINKING,
                        mouth = MouthPosture.RELAXED_PANTING,
                        body = BodyPosture.PLAY_BOW
                    )
                )
            }
            lower.contains("angst") || lower.contains("zitter") || lower.contains("geduckt") || lower.contains("ohren hinten") || lower.contains("gähn") || lower.contains("lippenleck") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PINNED_BACK,
                        tail = TailPosture.TUCKED_BETWEEN_LEGS,
                        eyes = EyePosture.WHALE_EYE,
                        mouth = MouthPosture.FREQUENT_YAWNING,
                        body = BodyPosture.CROUCHED_LOW
                    )
                )
            }
            lower.contains("seitlich") || lower.contains("flugzeug") || lower.contains("kraul") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.FLATTENED_AIRPLANE,
                        tail = TailPosture.TWITCHING_TIP,
                        eyes = EyePosture.DILATED_PUPILS,
                        mouth = MouthPosture.CLOSED_TIGHT,
                        body = BodyPosture.CROUCHED_LOW
                    )
                )
            }
            lower.contains("knurr") || lower.contains("zähne") || lower.contains("starr") || lower.contains("steif") || lower.contains("fixier") -> {
                analyzePetBehavior(
                    PostureObservation(
                        species = species,
                        ears = EarPosture.PRICKED_FORWARD,
                        tail = TailPosture.HIGH_STIFF_WAG,
                        eyes = EyePosture.HARD_STARE,
                        mouth = MouthPosture.TIGHT_LIP_CURL,
                        body = BodyPosture.STIFF_FROZEN
                    )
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
                    )
                )
            }
        }
    }

    private fun analyzeDog(obs: PostureObservation): BehaviorAnalysisResult {
        // High Alert / Defensive Threat
        if (obs.mouth == MouthPosture.TIGHT_LIP_CURL || (obs.eyes == EyePosture.HARD_STARE && obs.body == BodyPosture.STIFF_FROZEN)) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Playful Invitation
        if (obs.body == BodyPosture.PLAY_BOW || (obs.tail == TailPosture.LOW_SWEEPING_WAG && obs.body == BodyPosture.LOOSE_WIGGLY)) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Fear & Calming Signals
        if (obs.tail == TailPosture.TUCKED_BETWEEN_LEGS || obs.eyes == EyePosture.WHALE_EYE || obs.ears == EarPosture.PINNED_BACK || obs.mouth == MouthPosture.FREQUENT_YAWNING) {
            return BehaviorAnalysisResult(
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
            )
        }

        // High Stiff Wag / Territorial Tension
        if (obs.tail == TailPosture.HIGH_STIFF_WAG && obs.ears == EarPosture.PRICKED_FORWARD) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Default Relaxed Contentment
        return BehaviorAnalysisResult(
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
        )
    }

    private fun analyzeCat(obs: PostureObservation): BehaviorAnalysisResult {
        // High Distress / Arched Back
        if (obs.body == BodyPosture.ARCHED_BACK || obs.tail == TailPosture.PUFFED_UP) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Irritation / Overstimulation
        if (obs.ears == EarPosture.FLATTENED_AIRPLANE || obs.tail == TailPosture.TWITCHING_TIP) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Question mark tail & slow blink
        if (obs.tail == TailPosture.QUESTION_MARK_UP || obs.eyes == EyePosture.SOFT_BLINKING) {
            return BehaviorAnalysisResult(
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
            )
        }

        // Default Relaxed Cat
        return BehaviorAnalysisResult(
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
        )
    }

    override suspend fun askPetAdvice(species: PetSpecies, query: String): String {
        val q = query.lowercase().trim()
        val isDog = species == PetSpecies.DOG

        // 1. Spezifische Futter- & Giftstoffabfrage (z. B. Zitrone, Schokolade, Xylit, Weintrauben, Reis etc.)
        val foodKeywords = listOf(
            "zitrone", "orange", "mandarine", "zitrus", "grapefruit", "limette",
            "schokolade", "kakao", "theobromin", "praline", "nutella",
            "xylit", "birkenzucker", "kaugummi", "suessstoff", "sorbit",
            "zwiebel", "knoblauch", "lauch", "schnittlauch", "baerlauch",
            "traube", "rosine", "korinthe", "weintraube",
            "avocado", "persin", "nuss", "macadamia", "walnuss",
            "kaffee", "espresso", "koffein", "cola", "energy",
            "alkohol", "bier", "wein", "schnaps",
            "knochen", "graete", "rippchen", "gefluegelknochen",
            "milch", "sahne", "kaese", "joghurt", "laktose",
            "reis", "kartoffel", "nudel", "brot", "toast", "hafer",
            "fleisch", "huhn", "rind", "lachs", "fisch", "schwein", "mett",
            "apfel", "banane", "beere", "erdbeere", "heidelbeere", "himbeere",
            "karotte", "moehre", "gurke", "zucchini", "kuerbis", "salat",
            "paprika", "tomate", "aubergine", "spinat", "mangold", "pilz",
            "pizza", "doener", "burger", "pommes", "salami", "chips", "currywurst",
            "gummibaer", "bonbon", "zucker", "keks", "kuchen",
            "fressen", "essen", "futter", "giftig", "darf", "fress", "snack"
        )

        val looksLikeFoodQuery = foodKeywords.any { q.contains(it) } ||
            ToxicFoodDatabase.search(q, species).isNotEmpty()

        if (looksLikeFoodQuery) {
            val eval = ToxicFoodDatabase.evaluateFoodQuery(q, species)
            val levelBadge = when (eval.level) {
                ToxicityLevel.TOXIC -> "🚨 HOCHGIFTIG / NOTFALL"
                ToxicityLevel.CAUTION -> "⚠️ VORSICHT / UNVERTRÄGLICH"
                ToxicityLevel.SAFE -> "✅ UNBEDENKLICH / GESUNDER SNACK"
            }
            return buildString {
                appendLine("$levelBadge: ${eval.nameGerman}")
                appendLine("• Bewertung für ${species.germanName}: ${eval.level.labelDe}")
                appendLine("• Inhaltsstoff / Gefahr: ${eval.toxicAgent}")
                appendLine("• Typische Symptome: ${eval.symptoms}")
                appendLine("• Tierärztlicher Rat: ${eval.emergencyAdvice}")
                if (!eval.safeServingTip.isNullOrBlank()) {
                    appendLine("• Fütterungshinweis: ${eval.safeServingTip}")
                }
            }.trim()
        }

        // 2. Fundierte Verhaltens-, Gesundheits- und Alltagsberatung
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
                    "Katzenunsauberkeit ist ein Alarmsignal: 1. Zu 70 % steckt eine schmerzhafte Blasenentzündung (FLUTD / Harngrieß) dahinter – sofort tierärztlich prüfen! 2. Klomanagement: Faustregel 'Anzahl Katzen + 1' Klos, offene Schalen ohne Haube, feine klumpende Sandstreu ohne Duftstoffe. 3. Verunreinigte Stellen ausschließlich mit Enzymreiniger (ohne Ammoniak) reinigen."
                }
            }
            q.contains("magendrehung") || q.contains("bauch") && (q.contains("hart") || q.contains("aufgeblaeht")) -> {
                "🚨 LEBENSGEFAHR MAGENDREHUNG: Symptome sind erfolgloses Würgen/Erbrechen, starker Speichelfluss, unruhiges Umherwandern, flache Atmung und ein trommelartig aufgeblähter, steinharter Bauch. Das ist ein absoluter Notfall – binnen 30 bis 60 Minuten droht Kreislaufversagen! Sofort ohne Zeitverlust die nächste Tierklinik anfahren und telefonisch vorankündigen."
            }
            q.contains("durchfall") || q.contains("morosch") || q.contains("schonkost") -> {
                "Bewährte Erste-Hilfe bei akutem Magen-Darm-Infekt: Die 'Morosche Karottensuppe'. Rezept: 500 g geschälte Karotten genau 60 Minuten in 1 Liter Wasser kochen, fein pürieren, 3 g Kochsalz hinzufügen und wieder mit abgekochtem Wasser auf 1 Liter auffüllen. Die beim langen Kochen entstehenden Oligosaccharide blockieren die Rezeptoren an der Darmwand, sodass Keime abgleiten. Bei Fieber, Blut im Stuhl oder Apathie sofort zum Tierarzt!"
            }
            q.contains("gras") -> {
                "Hunde und Katzen fressen instinktiv frisches Gras: 1. Es liefert wichtige Rohfaserstoffe und Folsäure, 2. regt die Darmmotorik an und 3. hilft Katzen, verschluckte Haarballen (Trichobezoare) hochzuwürgen. Solange das Gras ungespritzt ist und kein Dauererbrechen oder Blut auftritt, ist das Verhalten vollkommen normal."
            }
            q.contains("knurren") || q.contains("beissen") || q.contains("aggression") -> {
                "Wichtiges Ethologie-Grundwissen: Knurren ist ein unverzichtbares, deeskalierendes Warnsignal und bedeutet: 'Ich fühle mich bedroht, bitte halte Abstand!'. Knurren niemals bestrafen! Ein bestrafter Hund lernt nur, die Warnstufe zu überspringen, und beißt beim nächsten Mal ohne Vorwarnung zu. Die richtige Reaktion: Reizquelle sofort stoppen, Abstand herstellen und die Ursache analysieren."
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
