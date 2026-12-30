package com.example.model

enum class PetSpecies(val displayName: String, val germanName: String) {
    DOG("Dog", "Hund"),
    CAT("Cat", "Katze");

    fun localizedName(isGerman: Boolean): String = if (isGerman) germanName else displayName
}

enum class EarPosture(
    val labelDe: String,
    val descriptionDe: String,
    val labelEn: String,
    val descriptionEn: String
) {
    RELAXED(
        "Entspannt und neutral",
        "Ohren locker in natürlicher Stellung",
        "Relaxed and neutral",
        "Ears resting loosely in a natural position"
    ),
    PRICKED_FORWARD(
        "Aufmerksam nach vorne",
        "Konzentriert, neugierig oder gespannt",
        "Alert and forward",
        "Focused, curious, or attentive"
    ),
    PINNED_BACK(
        "Eng nach hinten angelegt",
        "Angst, Unterwerfung oder starker Stress",
        "Pinned flat back",
        "Fear, submission, or high stress"
    ),
    FLATTENED_AIRPLANE(
        "Seitlich angelegt",
        "Unbehagen, Verunsicherung oder Abwehr",
        "Flattened to the side",
        "Discomfort, uncertainty, or defensiveness"
    ),
    ROTATING(
        "Unruhig drehend",
        "Lauscht aufmerksam oder ist reizüberflutet",
        "Swiveling restlessly",
        "Listening closely or feeling overstimulated"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun description(isGerman: Boolean): String = if (isGerman) descriptionDe else descriptionEn
}

enum class TailPosture(
    val labelDe: String,
    val descriptionDe: String,
    val labelEn: String,
    val descriptionEn: String
) {
    NEUTRAL_LOOSE(
        "Locker und entspannt",
        "Ruhig und ausgeglichen",
        "Loose and relaxed",
        "Calm and balanced"
    ),
    HIGH_STIFF_WAG(
        "Hoch und steif wedelnd",
        "Hohe Erregung, Anspannung oder Imponierverhalten",
        "High, stiff wag",
        "High arousal, tension, or assertiveness"
    ),
    LOW_SWEEPING_WAG(
        "Tief und weit wedelnd",
        "Freundliche Begrüßung oder Beschwichtigung",
        "Low, sweeping wag",
        "Friendly greeting or appeasement"
    ),
    TUCKED_BETWEEN_LEGS(
        "Eingezogen unter dem Bauch",
        "Angst, Unsicherheit oder Schmerz",
        "Tucked under the belly",
        "Fear, insecurity, or pain"
    ),
    QUESTION_MARK_UP(
        "Aufrecht mit leichter Spitze",
        "Freundliche, neugierige Begrüßung (typisch für Katzen)",
        "Upright with curved tip",
        "Friendly, curious greeting (classic cat signal)"
    ),
    TWITCHING_TIP(
        "Spitze zuckt rhythmisch",
        "Beginnende Reizüberflutung oder Lauerhaltung",
        "Rhythmically twitching tip",
        "Rising overstimulation or stalking focus"
    ),
    PUFFED_UP(
        "Buschig aufgestellt",
        "Starker Schreck oder ausgeprägte Abwehrhaltung",
        "Puffed up / bottle-brush",
        "Strong startle or clear defensive posture"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun description(isGerman: Boolean): String = if (isGerman) descriptionDe else descriptionEn
}

enum class EyePosture(
    val labelDe: String,
    val descriptionDe: String,
    val labelEn: String,
    val descriptionEn: String
) {
    SOFT_BLINKING(
        "Weicher Blick, langsames Blinzeln",
        "Vertrauen, Wohlbefinden und Zuneigung",
        "Soft gaze, slow blinking",
        "Trust, comfort, and affection"
    ),
    HARD_STARE(
        "Fixierender Blick",
        "Herausforderung, Warnung oder starker Fokus",
        "Hard, fixed stare",
        "Challenge, warning, or intense focus"
    ),
    WHALE_EYE(
        "Weißes im Auge sichtbar",
        "Deutlicher Stress, Engegefühl oder Angst",
        "Whale eye (whites showing)",
        "Clear stress, discomfort, or fear"
    ),
    DILATED_PUPILS(
        "Stark geweitete Pupillen",
        "Hohe Anspannung, Angst oder Jagderregung",
        "Widely dilated pupils",
        "High tension, fear, or hunting excitement"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun description(isGerman: Boolean): String = if (isGerman) descriptionDe else descriptionEn
}

enum class MouthPosture(
    val labelDe: String,
    val descriptionDe: String,
    val labelEn: String,
    val descriptionEn: String
) {
    RELAXED_PANTING(
        "Leicht geöffnet, lockeres Hecheln",
        "Ausgeglichen oder normales Abkühlen",
        "Slightly open, relaxed panting",
        "Relaxed or normal cooling down"
    ),
    TIGHT_LIP_CURL(
        "Lippen hochgezogen, Zähne sichtbar",
        "Deutliche Warnung: bitte Abstand halten",
        "Lips curled, teeth bared",
        "Clear warning: please give space"
    ),
    FREQUENT_YAWNING(
        "Häufiges Gähnen oder Lippenlecken",
        "Typisches Beschwichtigungssignal bei Stress",
        "Frequent yawning or lip licking",
        "Classic calming signal under stress"
    ),
    CLOSED_TIGHT(
        "Maul fest geschlossen",
        "Anspannung oder hohe Konzentration",
        "Mouth tightly closed",
        "Tension or intense concentration"
    ),
    PURRING_OPEN(
        "Schnurren oder Schnattern",
        "Zufriedenheit oder Aufregung beim Beobachten",
        "Purring or chattering",
        "Contentment or excitement while watching"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun description(isGerman: Boolean): String = if (isGerman) descriptionDe else descriptionEn
}

enum class BodyPosture(
    val labelDe: String,
    val descriptionDe: String,
    val labelEn: String,
    val descriptionEn: String
) {
    LOOSE_WIGGLY(
        "Locker und beweglich",
        "Freude, Entspannung und Spielbereitschaft",
        "Loose and wiggly",
        "Joy, relaxation, and readiness to play"
    ),
    PLAY_BOW(
        "Vorderkörper tief",
        "Typische Einladung zum gemeinsamen Spiel",
        "Play bow (front low)",
        "Classic invitation to play"
    ),
    STIFF_FROZEN(
        "Angespannt und erstarrt",
        "Starke Warnung: das Tier fühlt sich bedroht",
        "Stiff and frozen",
        "Strong warning: the pet feels threatened"
    ),
    CROUCHED_LOW(
        "Geduckt am Boden",
        "Unsicherheit, Fluchtbereitschaft oder Pirsch",
        "Crouched low",
        "Insecurity, ready to flee, or stalking"
    ),
    ARCHED_BACK(
        "Buckel mit aufgestelltem Fell",
        "Abwehrdrohung: bitte nicht nähern",
        "Arched back with raised fur",
        "Defensive threat: do not approach"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun description(isGerman: Boolean): String = if (isGerman) descriptionDe else descriptionEn
}

data class PostureObservation(
    val species: PetSpecies = PetSpecies.DOG,
    val breedName: String? = null,
    val ears: EarPosture = EarPosture.RELAXED,
    val tail: TailPosture = TailPosture.NEUTRAL_LOOSE,
    val eyes: EyePosture = EyePosture.SOFT_BLINKING,
    val mouth: MouthPosture = MouthPosture.RELAXED_PANTING,
    val body: BodyPosture = BodyPosture.LOOSE_WIGGLY,
    val vocalization: String = "Kein Laut",
    val contextNotes: String = ""
)

data class BehaviorAnalysisResult(
    val emotionTitle: String,
    val emotionCategory: String, // "WOHLBEFINDEN", "STRESS_BESCHWICHTIGUNG", "ANGST_RÜCKZUG", "WARNUNG_DISTANZ", "SPIEL_AUFREGUNG"
    val confidencePercent: Int,
    val stressLevel: Int, // 1 to 10
    val summaryGerman: String,
    val detailedMeaning: String,
    val whatToDo: List<String>,
    val whatToAvoid: List<String>,
    val expertBioInsight: String,
    val isOfflineEngine: Boolean = true,
    val breedName: String? = null,
    val breedQuirks: String? = null
)

enum class ToxicityLevel(val labelDe: String, val labelEn: String, val colorHex: Long) {
    TOXIC("Hochgiftig / Notfall", "Highly Toxic / Emergency", 0xFFD32F2F),
    CAUTION("Gefahr / Unverträglich", "Caution / Unsafe", 0xFFF57C00),
    SAFE("Sicher / Gesunder Snack", "Safe / Healthy Snack", 0xFF388E3C);

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
}

data class ToxicFoodItem(
    val id: String,
    val nameGerman: String,
    val appliesTo: PetSpecies?, // null = both dogs and cats
    val level: ToxicityLevel,
    val toxicAgent: String,
    val symptoms: String,
    val emergencyAdvice: String = "Bei Unwohlsein oder Verzehr größerer Mengen tierärztlichen Rat einholen.",
    val safeServingTip: String? = null,
    val sourceLabel: String = "Allgemeine Orientierungshilfe",
    val lastReviewed: String = "Redaktionelle Zusammenstellung",
    val reviewStatus: String = "Kein Tierarzt-Ersatz"
)
