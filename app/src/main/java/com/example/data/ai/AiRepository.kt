package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.BehaviorAnalysisResult
import com.example.model.BodyPosture
import com.example.model.EarPosture
import com.example.model.EyePosture
import com.example.model.MouthPosture
import com.example.model.PetSpecies
import com.example.model.PostureObservation
import com.example.model.TailPosture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.classifier.ImageClassifier
import java.io.IOException

interface AiRepository {
    suspend fun analyzePetBehavior(observation: PostureObservation): BehaviorAnalysisResult
    suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri? = null
    ): BehaviorAnalysisResult
    suspend fun askPetAdvice(species: PetSpecies, query: String): String
    fun close()
}

class LocalEthologyAiRepository(
    private val context: Context? = null
) : AiRepository {

    private data class ImageLabel(
        val label: String,
        val score: Float
    )

    private var imageClassifier: ImageClassifier? = null

    private fun getImageClassifier(appContext: Context): ImageClassifier {
        return imageClassifier ?: ImageClassifier.createFromFileAndOptions(
            appContext,
            "models/efficientnet_lite0_fp32.tflite",
            ImageClassifier.ImageClassifierOptions.builder()
                .setMaxResults(5)
                .setScoreThreshold(0.05f)
                .build()
        ).also { imageClassifier = it }
    }

    override fun close() {
        imageClassifier?.close()
        imageClassifier = null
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
                summaryGerman = "${baseResult.summaryGerman}\n\n🔍 Rasse-Besonderheit (${breedInfo.nameGerman}): ${breedInfo.typicalBodyLanguageQuirks}"
            )
        } else {
            baseResult
        }
    }

    private suspend fun classifyImage(uri: Uri): ImageLabel? = withContext(Dispatchers.IO) {
        val appContext = context ?: return@withContext null

        try {
            val decodedBitmap = appContext.contentResolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input)
            } ?: return@withContext null
            val bitmap: Bitmap = decodedBitmap

            try {
                val classifier = getImageClassifier(appContext)
                val category = classifier
                    .classify(TensorImage.fromBitmap(bitmap))
                    .firstOrNull()
                    ?.categories
                    ?.maxByOrNull { it.score }

                category?.let {
                    ImageLabel(label = it.label, score = it.score)
                }
            } finally {
                bitmap.recycle()
            }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override suspend fun analyzePhoto(
        species: PetSpecies,
        imageDescription: String,
        imageUri: Uri?
    ): BehaviorAnalysisResult {
        val imageLabel = imageUri?.let { classifyImage(it) }
        val safeLabel = imageLabel?.label?.trim().orEmpty()
        val labelLooksLikeDog = safeLabel.isNotBlank() && (
            safeLabel.contains("dog", ignoreCase = true) ||
                safeLabel.contains("hound", ignoreCase = true) ||
                safeLabel.contains("retriever", ignoreCase = true) ||
                safeLabel.contains("terrier", ignoreCase = true) ||
                safeLabel.contains("spaniel", ignoreCase = true)
            )
        val labelLooksLikeCat = safeLabel.isNotBlank() && (
                safeLabel.contains("cat", ignoreCase = true) ||
                safeLabel.contains("kitten", ignoreCase = true) ||
                safeLabel.contains("tabby", ignoreCase = true) ||
                safeLabel.contains("siamese", ignoreCase = true)
            )
        val labelLooksLikeSelectedPet =
            (species == PetSpecies.DOG && labelLooksLikeDog) ||
                (species == PetSpecies.CAT && labelLooksLikeCat)

        if (imageUri != null && imageLabel == null) {
            return BehaviorAnalysisResult(
                emotionTitle = "Fotoauswertung nicht verfügbar",
                emotionCategory = "UNKLAR",
                confidencePercent = 0,
                stressLevel = 0,
                summaryGerman = "Das ausgewählte Foto konnte lokal nicht gelesen oder ausgewertet werden.",
                detailedMeaning = "Es wurde keine Verhaltensdiagnose erstellt. Dies kann an einem nicht unterstützten Bildformat, einer widerrufenen Freigabe oder einem nicht geladenen Modell liegen.",
                whatToDo = listOf(
                    "Ein anderes JPEG- oder PNG-Foto auswählen.",
                    "Die Beobachtung in den Haltungsfeldern manuell ergänzen.",
                    "Bei akuten Beschwerden einen Tierarzt kontaktieren."
                ),
                whatToAvoid = listOf(
                    "Keine Diagnose aus einer fehlgeschlagenen Fotoauswertung ableiten.",
                    "Das Tier nicht erneut unnötig fotografieren oder bedrängen."
                ),
                expertBioInsight = "Eine fehlgeschlagene Bildanalyse liefert keinen ethologischen Befund.",
                isOfflineEngine = true
            )
        }

        if (imageLabel != null && labelLooksLikeSelectedPet) {
            val petKind = if (species == PetSpecies.CAT) "Katzenmotiv" else "Hundemotiv"
            return BehaviorAnalysisResult(
                emotionTitle = "Tier erkannt - Verhaltensstatus unklar",
                emotionCategory = "UNKLAR",
                confidencePercent = (imageLabel.score * 100).toInt().coerceIn(1, 99),
                stressLevel = 0,
                summaryGerman = "Das lokale Modell erkennt auf dem Foto wahrscheinlich ein $petKind (${safeLabel}). Eine sichere Auswertung von Ohren-, Ruten-, Augen- oder Körperhaltung ist daraus noch nicht möglich.",
                detailedMeaning = "EfficientNet Lite0 ist ein allgemeines Bildklassifikationsmodell. Es kann bekannte Tier- oder Gegenstandsklassen erkennen, aber keine verlässliche ethologische Verhaltensanalyse durchführen.",
                whatToDo = listOf(
                    "Die Beobachtung in den Haltungsfeldern manuell ergänzen.",
                    "Mehrere eindeutige Fotos oder eine Live-Beobachtung aus sicherem Abstand verwenden.",
                    "Bei Schmerzen oder akuter Bedrohung einen Tierarzt oder qualifizierte Fachperson hinzuziehen."
                ),
                whatToAvoid = listOf(
                    "Nicht aus einem einzelnen Foto auf Angst, Aggression oder Wohlbefinden schließen.",
                    "Das Tier nicht zum weiteren Fotoaufnehmen bedrängen.",
                    "Keine medizinische Diagnose aus der Klassifikation ableiten."
                ),
                expertBioInsight = "Lokale Bildklassifizierung ist ein technischer Hinweis, kein ethologischer Befund.",
                isOfflineEngine = true
            )
        }

        // Multi-modal photo behavior interpretation fallback
        val lower = imageDescription.lowercase()
        return when {
            lower.contains("wedeln") || lower.contains("spiel") || lower.contains("glücklich") -> {
                analyzePetBehavior(PostureObservation(
                    species = species,
                    ears = EarPosture.PRICKED_FORWARD,
                    tail = TailPosture.LOW_SWEEPING_WAG,
                    eyes = EyePosture.SOFT_BLINKING,
                    mouth = MouthPosture.RELAXED_PANTING,
                    body = BodyPosture.PLAY_BOW
                ))
            }
            lower.contains("angst") || lower.contains("zitter") || lower.contains("geduckt") || lower.contains("ohren hinten") -> {
                analyzePetBehavior(PostureObservation(
                    species = species,
                    ears = EarPosture.PINNED_BACK,
                    tail = TailPosture.TUCKED_BETWEEN_LEGS,
                    eyes = EyePosture.WHALE_EYE,
                    mouth = MouthPosture.FREQUENT_YAWNING,
                    body = BodyPosture.CROUCHED_LOW
                ))
            }
            lower.contains("knurr") || lower.contains("zähne") || lower.contains("starr") || lower.contains("steif") -> {
                analyzePetBehavior(PostureObservation(
                    species = species,
                    ears = EarPosture.PRICKED_FORWARD,
                    tail = TailPosture.HIGH_STIFF_WAG,
                    eyes = EyePosture.HARD_STARE,
                    mouth = MouthPosture.TIGHT_LIP_CURL,
                    body = BodyPosture.STIFF_FROZEN
                ))
            }
            else -> {
                // Default relaxed friendly observation
                analyzePetBehavior(PostureObservation(
                    species = species,
                    ears = EarPosture.RELAXED,
                    tail = if (species == PetSpecies.DOG) TailPosture.NEUTRAL_LOOSE else TailPosture.QUESTION_MARK_UP,
                    eyes = EyePosture.SOFT_BLINKING,
                    mouth = MouthPosture.RELAXED_PANTING,
                    body = BodyPosture.LOOSE_WIGGLY
                ))
            }
        }
    }

    private fun analyzeDog(obs: PostureObservation): BehaviorAnalysisResult {
        // High Alert / Defensive Threat
        if (obs.mouth == MouthPosture.TIGHT_LIP_CURL || (obs.eyes == EyePosture.HARD_STARE && obs.body == BodyPosture.STIFF_FROZEN)) {
            return BehaviorAnalysisResult(
                emotionTitle = "Warnung & Distanzforderung",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 96,
                stressLevel = 9,
                summaryGerman = "Dein Hund fühlt sich akut bedrängt oder bedroht und fordert dringend Abstand ein.",
                detailedMeaning = "Das Zeigen der Zähne, die Muskelstarre und der fixierende Blick sind die letzte Stufe der Deeskalationsleiter vor einem Abwehrschnappen. Der Hund will keinen Kampf, sondern will, dass die Bedrohung sofort weicht.",
                whatToDo = listOf(
                    "Sofort Distanz vergrößern und seitlich abwenden (nicht frontal stehen)",
                    "Den Hund nicht direkt anstarren – Blickkontakt abbrechen",
                    "Ruhig mit tiefer, gelassener Stimme sprechen und Situation deeskalieren",
                    "Kindern oder Fremden sofort sagen, ruhig zurückzutreten"
                ),
                whatToAvoid = listOf(
                    "Niemals das Knurren oder Zähneblecken bestrafen (das schaltet nur die Vorwarnung aus!)",
                    "Nicht auf den Hund zubewegen oder über ihn beugen",
                    "Keine hektischen Bewegungen oder lauten Schreie"
                ),
                expertBioInsight = "Ethologie-Fakt: Knurren und Lippenkräuseln sind überlebenswichtige Kommunikationssignale. Hunde, deren Knurren bestraft wird, beißen später ohne jede Vorwarnung zu.",
                isOfflineEngine = true
            )
        }

        // Play Bow / Exuberant Play
        if (obs.body == BodyPosture.PLAY_BOW || (obs.tail == TailPosture.LOW_SWEEPING_WAG && obs.body == BodyPosture.LOOSE_WIGGLY)) {
            return BehaviorAnalysisResult(
                emotionTitle = "Verspielte Lebensfreude & Einladung",
                emotionCategory = "SPIEL_AUFREGUNG",
                confidencePercent = 94,
                stressLevel = 2,
                summaryGerman = "Dein Hund ist in bester Spiellaune und lädt dich oder Artgenossen zu Interaktion ein.",
                detailedMeaning = "Die typische 'Vorderkörpertiefstellung' (Play Bow) in Kombination mit weichen Augen und lockeren Körperbewegungen ist das universelle Metasignal der Hunde für: 'Alles was jetzt folgt, ist nur Spaß und kein Ernst!'.",
                whatToDo = listOf(
                    "Spielaufforderung mit Spielzeug oder Rennspiel erwidern",
                    "Mit lockeren, fröhlichen Worten belohnen",
                    "Gemeinsames Zerr- oder Suchspiel starten"
                ),
                whatToAvoid = listOf(
                    "Das Spiel nicht abrupt durch Ärger unterbrechen",
                    "Nicht überdrehen lassen: Bei zu starkem Hecheln kurze Trinkpause anbieten"
                ),
                expertBioInsight = "Ethologie-Fakt: Beim Spielbeugen senken Hunde den Vorderkörper, halten aber den Blickkontakt aufrecht. Es ist eines der am besten erforschten Signale im Wolfs- und Hundeverhalten.",
                isOfflineEngine = true
            )
        }

        // Fear & Calming Signals
        if (obs.tail == TailPosture.TUCKED_BETWEEN_LEGS || obs.eyes == EyePosture.WHALE_EYE || obs.ears == EarPosture.PINNED_BACK || obs.mouth == MouthPosture.FREQUENT_YAWNING) {
            return BehaviorAnalysisResult(
                emotionTitle = "Stress & Beschwichtigungssignal",
                emotionCategory = "STRESS_BESCHWICHTIGUNG",
                confidencePercent = 91,
                stressLevel = 7,
                summaryGerman = "Dein Hund empfindet Unbehagen oder Angst und versucht, die Situation zu beruhigen.",
                detailedMeaning = "Gähnen außerhalb der Müdigkeit, das 'Halbmond-Auge' (Whale Eye, bei dem das Weiße im Auge sichtbar ist) und die eingezogene Rute sind klassische Beschwichtigungssignale nach Dr. Turid Rugaas. Dein Hund bittet um Entlastung.",
                whatToDo = listOf(
                    "Den Auslöser (z.B. Lärm, fremde Person, bedrängende Situation) identifizieren und Abstand schaffen",
                    "Dem Hund einen sicheren Rückzugsort (Körbchen, Box) anbieten",
                    "Ihn nicht zwingen, die Situation 'auszuhalten'",
                    "Ruhig und sanft an der Brust kraulen, wenn er Körperkontakt sucht"
                ),
                whatToAvoid = listOf(
                    "Nicht von oben über den Kopf streicheln (wirkt bedrohlich)",
                    "Nicht laut werden oder für Unsicherheit schimpfen",
                    "Ihn nicht bedrängen oder festhalten"
                ),
                expertBioInsight = "Ethologie-Fakt: Hunde nutzen über 30 verschiedene Beschwichtigungssignale (Calming Signals), um Konflikte friedlich zu verhindern. Zungenschnipsen und Gähnen sind die häufigsten.",
                isOfflineEngine = true
            )
        }

        // High Stiff Wag / Territorial Tension
        if (obs.tail == TailPosture.HIGH_STIFF_WAG && obs.ears == EarPosture.PRICKED_FORWARD) {
            return BehaviorAnalysisResult(
                emotionTitle = "Hohe Erregung & Anspannung",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 88,
                stressLevel = 6,
                summaryGerman = "Achtung: Eine hoch aufgerichtete, steif vibrierende Rute bedeutet NICHT pure Freude, sondern hohe Anspannung!",
                detailedMeaning = "Ein weit verbreiteter Irrtum ist, dass jedes Wedeln Freude bedeutet. Wenn die Rute senkrecht nach oben steht und kurz getaktet wie eine Antenne vibriert, signalisiert das Imponierverhalten, Statusanspruch oder Bereitschaft zur Konfrontation.",
                whatToDo = listOf(
                    "Hund ruhig und bestimmt aus der Fixierung abrufen",
                    "Blickkontakt zu Reizen durch ein alternatives Signal ('Schau mich an') unterbrechen",
                    "Aus der direkten Konfrontationslinie gehen"
                ),
                whatToAvoid = listOf(
                    "Nicht einfach annehmen, dass er 'nur Hallo sagen will'",
                    "Kein ruckartiges Ziehen an der Leine, das die Anspannung weiter triggert"
                ),
                expertBioInsight = "Neurowissenschaftlicher Fakt: Studien zeigen, dass Rutenwedeln nach rechts tendenziell positive Emotionen (linke Gehirnhälfte) spiegelt, während Wedeln nach links eher Rückzug/Skepsis anzeigt.",
                isOfflineEngine = true
            )
        }

        // Default Relaxed Contentment
        return BehaviorAnalysisResult(
            emotionTitle = "Entspanntes Wohlbefinden",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 95,
            stressLevel = 1,
            summaryGerman = "Dein Hund fühlt sich rundum sicher, geborgen und zufrieden.",
            detailedMeaning = "Die weiche Muskulatur, die locker getragene Rute und der sanfte Blick zeigen einen ausgeglichenen Parasympathikus-Zustand. Dein Hund tankt Energie und vertraut seiner Umgebung vollkommen.",
            whatToDo = listOf(
                "Diesen schönen Ruhezustand einfach genießen",
                "Sanfte Kuscheleinheiten anbieten, falls erwünscht",
                "Regelmäßige Ruhephasen beibehalten (Hunde brauchen 16-18h Schlaf pro Tag)"
            ),
            whatToAvoid = listOf(
                "Keine unnötigen Störungen im Tiefschlaf",
                "Nicht abrupt aufwecken"
            ),
            expertBioInsight = "Ethologie-Fakt: Ein schlafender Hund, der auf dem Rücken liegt und alle vier Pfoten von sich streckt, zeigt maximales Vertrauen in seine Umwelt, da der verletzliche Bauch völlig ungeschützt ist.",
            isOfflineEngine = true
        )
    }

    private fun analyzeCat(obs: PostureObservation): BehaviorAnalysisResult {
        // High Distress / Arched Back Halloween Cat
        if (obs.body == BodyPosture.ARCHED_BACK || obs.tail == TailPosture.PUFFED_UP) {
            return BehaviorAnalysisResult(
                emotionTitle = "Extreme Abwehrdrohung & Furcht",
                emotionCategory = "WARNUNG_DISTANZ",
                confidencePercent = 97,
                stressLevel = 10,
                summaryGerman = "Deine Katze befindet sich im Alarmmodus und versucht sich optisch maximal aufzuplustern.",
                detailedMeaning = "Der Katzenbuckel mit buschigem 'Flaschenbürsten-Schwanz' und seitlicher Körperhaltung dient dazu, optisch doppelt so groß zu wirken. Sie fühlt sich akut bedroht und wird sich bei weiterer Annäherung mit Krallen und Zähnen verteidigen.",
                whatToDo = listOf(
                    "Sofort stehen bleiben und langsam 2-3 Schritte zurücktreten",
                    "Der Katze einen freien Fluchtweg nach oben oder in einen anderen Raum lassen",
                    "Andere Haustiere und Kinder sofort aus dem Raum bringen",
                    "Warten, bis sich das Fell von selbst wieder glättet"
                ),
                whatToAvoid = listOf(
                    "Niemals versuchen, die Katze jetzt anzufassen oder auf den Arm zu nehmen!",
                    "Nicht bedrängen, nicht in die Ecke treiben"
                ),
                expertBioInsight = "Biologie-Fakt: Die Piloerektion (Aufstellen der Haare) wird durch mikroskopische Arrector-Pili-Muskeln an den Haarfollikeln durch den Schock-Botenstoff Noradrenalin gesteuert.",
                isOfflineEngine = true
            )
        }

        // Irritation / Overstimulation (Airplane ears or whipping tail)
        if (obs.ears == EarPosture.FLATTENED_AIRPLANE || obs.tail == TailPosture.TWITCHING_TIP) {
            return BehaviorAnalysisResult(
                emotionTitle = "Reizüberflutung & Beginnende Frustration",
                emotionCategory = "STRESS_BESCHWICHTIGUNG",
                confidencePercent = 92,
                stressLevel = 6,
                summaryGerman = "Achtung: Deine Katze signalisiert Reizüberflutung – oft kurz vor dem Streichel-Biss!",
                detailedMeaning = "Zuckt die Schwanzspitze wie eine Peitsche oder drehen sich die Ohren zur Seite ('Flugzeug-Ohren'), schlägt die Stimmung von Wohlgefühl in Nervosität um. Die Nervenenden in der Haut sind überstimuliert.",
                whatToDo = listOf(
                    "Das Streicheln oder Bürsten sofort sanft beenden",
                    "Hände ruhig vom Tier wegbewegen",
                    "Katze den Raum verlassen lassen, wenn sie möchte"
                ),
                whatToAvoid = listOf(
                    "Nicht weiter streicheln ('sie schnurrt doch noch' – Katzen schnurren manchmal auch bei Stress!)",
                    "Den Bauch nicht berühren, wenn die Ohren unruhig werden"
                ),
                expertBioInsight = "Ethologie-Fakt: Das Phänomen 'Petting-Induced Aggression' tritt auf, weil Katzen ein sehr sensibles sensorisches System haben. Nach wenigen Minuten wird die Berührung für sie schmerzhaft intensiv.",
                isOfflineEngine = true
            )
        }

        // Question mark tail & slow blink (Loving greeting)
        if (obs.tail == TailPosture.QUESTION_MARK_UP || obs.eyes == EyePosture.SOFT_BLINKING) {
            return BehaviorAnalysisResult(
                emotionTitle = "Herzliche Zuneigung & Vertrauen",
                emotionCategory = "WOHLBEFINDEN",
                confidencePercent = 96,
                stressLevel = 1,
                summaryGerman = "Deine Katze sagt 'Ich liebe dich' und begrüßt dich mit maximalem Wohlwollen.",
                detailedMeaning = "Der senkrecht aufgerichtete Schwanz mit der leicht gekrümmten Spitze (Fragezeichen) ist das schönste Begrüßungssignal der Katze. Das langsame Schließen und Öffnen der Augen ('Katzen-Kuss') bedeutet bedingungsloses Vertrauen.",
                whatToDo = listOf(
                    "Langsam zurückblinzeln (das menschliche Pendant zu 'Ich mag dich auch')",
                    "Den ausgestreckten Finger zum Beschnuppern hinhalten",
                    "Wangen- und Kinnregion kraulen (dort sitzen die Wohlfühl-Duftdrüsen)"
                ),
                whatToAvoid = listOf(
                    "Nicht direkt anstarren ohne zu blinzeln (wirkt wie ein Raubtierblick)",
                    "Nicht hektisch nach dem Tier greifen"
                ),
                expertBioInsight = "Wissenschaftlicher Fakt: Studien der Universitäten Sussex und Portsmouth zeigten 2020, dass Katzen deutlich eher auf Menschen zugehen, die sie zuvor langsam anblinzeln.",
                isOfflineEngine = true
            )
        }

        // Default Relaxed Cat
        return BehaviorAnalysisResult(
            emotionTitle = "Entspannte Gelassenheit",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 93,
            stressLevel = 1,
            summaryGerman = "Deine Katze ruht in sich und genießt die friedliche Atmosphäre.",
            detailedMeaning = "Die Ohren sind nach vorne ausgerichtet, die Pfoten oft unter dem Körper eingerollt ('Katzenbrot-Haltung') und die Atmung ist gleichmäßig ruhig.",
            whatToDo = listOf(
                "Den warmen, friedlichen Moment teilen",
                "Ihr einen warmen, sonnigen oder erhöhten Platz gönnen"
            ),
            whatToAvoid = listOf(
                "Keine lauten Staubsauger- oder Haushaltsgeräusche direkt neben dem Schlafplatz"
            ),
            expertBioInsight = "Biologie-Fakt: Hauskatzen schlafen im Schnitt 12 bis 16 Stunden pro Tag, ältere Tiere bis zu 18 Stunden, um Energie für kurze Jagd- und Spielsprints zu sparen.",
            isOfflineEngine = true
        )
    }

    override suspend fun askPetAdvice(species: PetSpecies, query: String): String {
        val q = query.lowercase()
        return when {
            q.contains("gras") -> {
                "Hunde und Katzen fressen häufig Gras, um Ballaststoffe aufzunehmen, die Verdauung anzuregen oder unverdaute Haarballen bzw. Fremdkörper durch Erbrechen loszuwerden. Solange das Gras ungespritzt ist und kein Dauererbrechen auftritt, ist es ein völlig natürliches Verhalten."
            }
            q.contains("schokolade") -> {
                "ACHTUNG: Schokolade enthält Theobromin, das für Hunde und Katzen lebensgefährlich giftig ist! Je dunkler die Schokolade, desto gefährlicher. Sofort den Tierarzt anrufen und Grammzahl sowie Kakaoanteil bereithalten!"
            }
            q.contains("entwurmen") || q.contains("wurm") -> {
                "Tierärzte empfehlen für Freigänger-Katzen und Hunde mit viel Kontakt alle 3 Monate eine Entwurmung oder alternativ alle 3 Monate eine Kotuntersuchung auf Wurmeier, um unnötige Medikamente zu vermeiden."
            }
            q.contains("katze leckt") || q.contains("ablecken") -> {
                "Wenn deine Katze dich ableckt ('Allogrooming'), ist das ein starker Vertrauensbeweis. Sie markiert dich mit ihrem Gruppengeruch und festigt die soziale Bindung zu dir wie zu einem Familienmitglied."
            }
            else -> {
                "Haustier-Tipp für $species: Eine ausgewogene Routine aus artgerechter Beschäftigung, hochwertiger Ernährung und verlässlichen Ruhezeiten stärkt das Urvertrauen deines Tieres am nachhaltigsten. (Hinweis: Vollständige dynamische KI-Antworten können über Firebase AI Logic aktiviert werden)."
            }
        }
    }
}
