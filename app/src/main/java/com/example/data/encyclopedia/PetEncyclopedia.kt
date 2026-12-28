package com.example.data.encyclopedia

import com.example.model.PetSpecies

data class EncyclopediaArticle(
    val id: String,
    val titleGerman: String,
    val subtitleGerman: String,
    val species: PetSpecies,
    val category: String, // "KÖRPERSPRACHE", "LAUTE", "PSYCHOLOGIE", "GESUNDHEIT"
    val summary: String,
    val fullExplanation: String,
    val practicalTip: String,
    val sourceLabel: String = "Quellenstatus: fachlich zu prüfen",
    val lastReviewed: String = "Noch nicht fachlich geprüft",
    val reviewStatus: String = "Nicht freigegeben"
)

object PetEncyclopedia {

    val articles = listOf(
        EncyclopediaArticle(
            id = "cat_purr",
            titleGerman = "Das Geheimnis des Schnurrens",
            subtitleGerman = "Mehr als nur Wohlgefühl: Heilfrequenzen von 25 bis 150 Hertz",
            species = PetSpecies.CAT,
            category = "LAUTE",
            summary = "Katzen schnurren bei Zufriedenheit – aber auch bei Schmerzen und Angst zur Selbstberuhigung.",
            fullExplanation = "Die niederfrequenten Vibrationen (ca. 25–150 Hz) beim Schnurren stimulieren nachweislich das Knochenwachstum, lindern Schmerzen und fördern die Regeneration von Sehnen und Gewebe. Katzen nutzen das Schnurren als körpereigene 'Therapie'. Schnurrt eine Katze beim Tierarzt oder bei Verletzungen, ist das ein Signal extremer Schmerzbewältigung und Beschwichtigung.",
            practicalTip = "Achte auf den Gesamtzustand: Liegt die Katze entspannt schnurrend auf deinem Schoß? -> Reine Liebe. Liegt sie verkrampft in der Ecke und schnurrt ununterbrochen? -> Sofort Tierarzt aufsuchen!"
        ),
        EncyclopediaArticle(
            id = "dog_shake",
            titleGerman = "Das Ausschütteln nach der Aufregung",
            subtitleGerman = "Der geniale biologische 'Nervensystem-Reset' des Hundes",
            species = PetSpecies.DOG,
            category = "KÖRPERSPRACHE",
            summary = "Wenn Hunde sich trocken schütteln, bauen sie akuten Stress und Adrenalin blitzschnell ab.",
            fullExplanation = "Beobachte deinen Hund nach einer Hundebegegnung, einem Tierarztbesuch oder nachdem eine fremde Person ihn berührt hat: Oft schüttelt er sich von der Schnauze bis zur Schwanzspitze, obwohl er gar nicht nass ist. In der Verhaltensbiologie nennt man das eine Übersprung- oder Entlastungshandlung. Der Parasympathikus übernimmt wieder das Ruder und senkt den Puls.",
            practicalTip = "Freue dich über das Ausschütteln! Es zeigt dir: 'Die Situation war gerade anstrengend, aber ich habe sie erfolgreich verarbeitet und bin wieder entspannt.'"
        ),
        EncyclopediaArticle(
            id = "cat_kneading",
            titleGerman = "Der Milchtritt (Treteln / Kneten)",
            subtitleGerman = "Die Rückkehr ins paradiesische Kätzchen-Gefühl",
            species = PetSpecies.CAT,
            category = "PSYCHOLOGIE",
            summary = "Mit den Vorderpfoten rhythmisch Decken oder deinen Bauch kneten ist der höchste Vertrauensbeweis.",
            fullExplanation = "Neugeborene Kätzchen kneten instinktiv das Gesäuge der Mutterkatze, um den Milchfluss anzuregen. Da sich dieser Reflex tief in der neuronalen Belohnungsbahn verankert, zeigen auch erwachsene Hauskatzen dieses Verhalten, wenn sie sich 100% geborgen und geliebt fühlen. An den Pfotenballen sitzen zudem Duftdrüsen, mit denen sie dich liebevoll als 'ihr Zuhause' markieren.",
            practicalTip = "Lege eine weiche Decke über deine Beine, damit die spitzen Krallen beim Kneten keine Kratzer hinterlassen. Bestrafe die Katze niemals dafür – es ist pure Liebe."
        ),
        EncyclopediaArticle(
            id = "dog_yawn",
            titleGerman = "Gähnen: Müde oder im Stress?",
            subtitleGerman = "Eines der wichtigsten Beschwichtigungssignale im Hundereich",
            species = PetSpecies.DOG,
            category = "KÖRPERSPRACHE",
            summary = "Gähnt ein Hund in einer aktiven Situation, ist er selten schläfrig – er bittet um Ruhe.",
            fullExplanation = "Wenn du dich über deinen Hund beugst, ihn frontal umarmst oder ein fremdes Kind ihn streichelt und er gähnt, signalisiert er: 'Ich fühle mich unwohl, bitte halte Abstand!'. Gähnen kühlt zudem das Gehirn und führt zu einer physiologischen Dämpfung des sympathischen Nervensystems.",
            practicalTip = "Gähne ruhig selbst einmal und wende den Blick ab, wenn dein Hund gestresst ist. Hunde verstehen dieses Signal auch von Menschen und beruhigen sich dadurch spürbar!"
        ),
        EncyclopediaArticle(
            id = "feline_slow_blink",
            titleGerman = "Der Katzenkuss (Slow Blink)",
            subtitleGerman = "Wie du mit deinen Augen 'Ich liebe dich' auf Katzisch sagst",
            species = PetSpecies.CAT,
            category = "KÖRPERSPRACHE",
            summary = "Langsames Blinzeln signalisiert einer Katze Friedfertigkeit und tiefes Vertrauen.",
            fullExplanation = "Im Raubtierreich bedeutet ununterbrochenes Starren eine direkte Kriegserklärung oder die Vorbereitung zum Beuteangriff. Wenn eine Katze die Augen schließt und langsam wieder öffnet, verzichtet sie bewusst auf optische Kontrolle – ein Beweis, dass sie dich für absolut sicher und freundlich hält.",
            practicalTip = "Schau deine Katze mit weichem Blick an, schließe für zwei Sekunden langsam die Augen und öffne sie wieder. Oft wird sie sofort zurückblinzeln und zu dir kommen."
        ),
        EncyclopediaArticle(
            id = "dog_zoomies",
            titleGerman = "Die 'Zoomies' (FRAPs)",
            subtitleGerman = "Frenetische Aktivitätsperioden: Woher der rasante Renn-Anfall kommt",
            species = PetSpecies.DOG,
            category = "PSYCHOLOGIE",
            summary = "Rasendes Im-Kreis-Rennen nach dem Baden oder Spaziergang ist ein gesunder Energieausbruch.",
            fullExplanation = "Die Wissenschaft nennt sie 'Frenetic Random Activity Periods' (FRAPs). Sie treten auf, wenn der Hund angestauten Stress (z.B. nach Baden oder langem Stillsitzen) oder plötzliche pure Euphorie in Bewegung umwandelt. Es ist ein vollkommen gesundes Ventil des Nervensystems.",
            practicalTip = "Einfach lachen und den Weg frei räumen, damit er nicht gegen Glastüren oder glatte Kanten prallt. Nicht versuchen, ihn festzuhalten – nach 2-3 Minuten ist der Spuk vorbei."
        ),
        EncyclopediaArticle(
            id = "dog_head_tilt",
            titleGerman = "Kopf schieflegen beim Sprechen",
            subtitleGerman = "Warum Hunde so herzerweichend den Kopf neigen",
            species = PetSpecies.DOG,
            category = "PSYCHOLOGIE",
            summary = "Hunde neigen den Kopf, um unsere Schallquellen zu orten und unsere Mimik besser zu sehen.",
            fullExplanation = "Erstens ermöglicht das Neigen den Ohrmuscheln, die genaue Frequenz und Richtung von Geräuschen (vor allem hohe, interessante Stimmlagen) besser abzugleichen. Zweitens verdeckt die lange Hundeschnauze bei frontaler Sicht die untere Mundpartie des Menschen – das Neigen gibt den Blick auf unsere Lippen und Zähne frei, um unsere Mimik zu lesen!",
            practicalTip = "Wenn dein Hund den Kopf schieflegt, versucht er hochkonzentriert zu verstehen, was du von ihm möchtest. Belohne diese wunderbare Aufmerksamkeit."
        )
    )

    fun searchArticles(query: String, species: PetSpecies?): List<EncyclopediaArticle> {
        val q = query.trim().lowercase()
        return articles.filter { article ->
            val matchesSpecies = species == null || article.species == species
            val matchesQuery = q.isEmpty() ||
                article.titleGerman.lowercase().contains(q) ||
                article.subtitleGerman.lowercase().contains(q) ||
                article.summary.lowercase().contains(q) ||
                article.fullExplanation.lowercase().contains(q)
            matchesSpecies && matchesQuery
        }
    }
}
