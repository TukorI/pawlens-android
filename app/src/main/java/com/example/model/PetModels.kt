package com.example.model

enum class PetSpecies(val displayName: String, val germanName: String) {
    DOG("Dog", "Hund"),
    CAT("Cat", "Katze")
}

enum class EarPosture(val labelDe: String, val descriptionDe: String) {
    RELAXED("Entspannt / Neutral", "Ohren locker in natürlicher Position"),
    PRICKED_FORWARD("Aufmerksam nach vorne", "Fokussiert, neugierig oder gespannt"),
    PINNED_BACK("Eng nach hinten angelegt", "Angst, Unterwerfung oder starker Stress"),
    FLATTENED_AIRPLANE("Flugzeug-Ohren (Seitlich)", "Frustration, Verunsicherung oder Abwehr"),
    ROTATING("Aktiv drehend / Unruhig", "Lauscht Geräuschen, reizüberflutet")
}

enum class TailPosture(val labelDe: String, val descriptionDe: String) {
    NEUTRAL_LOOSE("Locker hängend / Entspannt", "Ruhig, ausgeglichen"),
    HIGH_STIFF_WAG("Hoch & steif wedelnd", "Hohe Erregung, evtl. Territorial oder Anspannung"),
    LOW_SWEEPING_WAG("Tief & weit wedelnd", "Freundliche Begrüßung, Beschwichtigung"),
    TUCKED_BETWEEN_LEGS("Eingezogen unter Bauch", "Angst, Furcht, Schmerz"),
    QUESTION_MARK_UP("Aufrecht mit Fragezeichen-Haken", "Freundlich, neugierig, Katze in bester Laune"),
    TWITCHING_TIP("Spitze zuckt rhythmisch", "Beginnende Reizüberflutung oder Lauerhaltung"),
    PUFFED_UP("Buschig aufgestellt / Bürste", "Schock, extreme Abwehrhaltung, Schrecken")
}

enum class EyePosture(val labelDe: String, val descriptionDe: String) {
    SOFT_BLINKING("Weicher Blick / Langsames Blinzeln", "Vertrauen, Wohlbefinden, Zuneigung"),
    HARD_STARE("Fixierender Starrblick", "Herausforderung, Warnung oder Beutefokus"),
    WHALE_EYE("Halbmond-Auge (Weißes sichtbar)", "Erheblicher Stress, Engegefühl, Angst"),
    DILATED_PUPILS("Stark geweitete Pupillen", "Adrenalinkick, Angst oder Jagdfieber")
}

enum class MouthPosture(val labelDe: String, val descriptionDe: String) {
    RELAXED_PANTING("Leicht geöffnet, lockeres Hecheln", "Ausgeglichen, normales Abkühlen"),
    TIGHT_LIP_CURL("Lippen hochgezogen (Zähne sichtbar)", "Deutliche Warnung: Distanz vergrößern!"),
    FREQUENT_YAWNING("Gähnen / Zunge lecken", "Klassisches Beschwichtigungssignal bei Stress"),
    CLOSED_TIGHT("Lippen fest zusammengepresst", "Anspannung, Konzentration vor Reaktion"),
    PURRING_OPEN("Schnurrend / Schnattern", "Zufriedenheit oder Beute-Frustration")
}

enum class BodyPosture(val labelDe: String, val descriptionDe: String) {
    LOOSE_WIGGLY("Locker & geschmeidig", "Freude, Entspannung, Spielbereitschaft"),
    PLAY_BOW("Vorderkörper tief (Spielaufforderung)", "Reine Lebensfreude und Einladung zum Spiel"),
    STIFF_FROZEN("Eingefroren & stocksteif", "Alarmstufe Rot: Tier fühlt sich bedroht"),
    CROUCHED_LOW("Geduckt am Boden / Flach", "Unsicherheit, Fluchtbereitschaft oder Pirsch"),
    ARCHED_BACK("Buckel mit aufgestelltem Fell", "Abwehrdrohung: 'Komm mir nicht zu nah!'")
}

data class PostureObservation(
    val species: PetSpecies = PetSpecies.DOG,
    val breedName: String? = null,
    val ears: EarPosture = EarPosture.RELAXED,
    val tail: TailPosture = TailPosture.NEUTRAL_LOOSE,
    val eyes: EyePosture = EyePosture.SOFT_BLINKING,
    val mouth: MouthPosture = MouthPosture.RELAXED_PANTING,
    val body: BodyPosture = BodyPosture.LOOSE_WIGGLY,
    val vocalization: String = "Kein Laut / Still",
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
    val emergencyAdvice: String,
    val safeServingTip: String? = null,
    val sourceLabel: String = "Quellenstatus: fachlich zu prüfen",
    val lastReviewed: String = "Noch nicht fachlich geprüft",
    val reviewStatus: String = "Nicht freigegeben"
)
