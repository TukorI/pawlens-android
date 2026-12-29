package com.example.model

enum class PetSpecies(val displayName: String, val germanName: String) {
    DOG("Dog", "Hund"),
    CAT("Cat", "Katze")
}

enum class EarPosture(val labelDe: String, val descriptionDe: String) {
    RELAXED("Entspannt und neutral", "Ohren locker in natürlicher Stellung"),
    PRICKED_FORWARD("Aufmerksam nach vorne", "Konzentriert, neugierig oder gespannt"),
    PINNED_BACK("Eng nach hinten angelegt", "Angst, Unterwerfung oder starker Stress"),
    FLATTENED_AIRPLANE("Seitlich angelegt", "Unbehagen, Verunsicherung oder Abwehr"),
    ROTATING("Unruhig drehend", "Lauscht aufmerksam oder ist reizüberflutet")
}

enum class TailPosture(val labelDe: String, val descriptionDe: String) {
    NEUTRAL_LOOSE("Locker und entspannt", "Ruhig und ausgeglichen"),
    HIGH_STIFF_WAG("Hoch und steif wedelnd", "Hohe Erregung, Anspannung oder Imponierverhalten"),
    LOW_SWEEPING_WAG("Tief und weit wedelnd", "Freundliche Begrüßung oder Beschwichtigung"),
    TUCKED_BETWEEN_LEGS("Eingezogen unter dem Bauch", "Angst, Unsicherheit oder Schmerz"),
    QUESTION_MARK_UP("Aufrecht mit leichter Spitze", "Freundliche, neugierige Begrüßung (typisch für Katzen)"),
    TWITCHING_TIP("Spitze zuckt rhythmisch", "Beginnende Reizüberflutung oder Lauerhaltung"),
    PUFFED_UP("Buschig aufgestellt", "Starker Schreck oder ausgeprägte Abwehrhaltung")
}

enum class EyePosture(val labelDe: String, val descriptionDe: String) {
    SOFT_BLINKING("Weicher Blick, langsames Blinzeln", "Vertrauen, Wohlbefinden und Zuneigung"),
    HARD_STARE("Fixierender Blick", "Herausforderung, Warnung oder starker Fokus"),
    WHALE_EYE("Weißes im Auge sichtbar", "Deutlicher Stress, Engegefühl oder Angst"),
    DILATED_PUPILS("Stark geweitete Pupillen", "Hohe Anspannung, Angst oder Jagderregung")
}

enum class MouthPosture(val labelDe: String, val descriptionDe: String) {
    RELAXED_PANTING("Leicht geöffnet, lockeres Hecheln", "Ausgeglichen oder normales Abkühlen"),
    TIGHT_LIP_CURL("Lippen hochgezogen, Zähne sichtbar", "Deutliche Warnung: bitte Abstand halten"),
    FREQUENT_YAWNING("Häufiges Gähnen oder Lippenlecken", "Typisches Beschwichtigungssignal bei Stress"),
    CLOSED_TIGHT("Maul fest geschlossen", "Anspannung oder hohe Konzentration"),
    PURRING_OPEN("Schnurren oder Schnattern", "Zufriedenheit oder Aufregung beim Beobachten")
}

enum class BodyPosture(val labelDe: String, val descriptionDe: String) {
    LOOSE_WIGGLY("Locker und beweglich", "Freude, Entspannung und Spielbereitschaft"),
    PLAY_BOW("Vorderkörper tief", "Typische Einladung zum gemeinsamen Spiel"),
    STIFF_FROZEN("Angespannt und erstarrt", "Starke Warnung: das Tier fühlt sich bedroht"),
    CROUCHED_LOW("Geduckt am Boden", "Unsicherheit, Fluchtbereitschaft oder Pirsch"),
    ARCHED_BACK("Buckel mit aufgestelltem Fell", "Abwehrdrohung: bitte nicht nähern")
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

enum class ToxicityLevel(val labelDe: String, val colorHex: Long) {
    TOXIC("Hochgiftig / Notfall", 0xFFD32F2F),
    CAUTION("Gefahr / Unverträglich", 0xFFF57C00),
    SAFE("Sicher / Gesunder Snack", 0xFF388E3C)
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
