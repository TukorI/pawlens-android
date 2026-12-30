package com.example.data.encyclopedia

import com.example.model.PetSpecies

data class EncyclopediaArticle(
    val id: String,
    val titleGerman: String,
    val subtitleGerman: String,
    val species: PetSpecies,
    val category: String, // "KÖRPERSPRACHE", "LAUTE", "PSYCHOLOGIE", "GESUNDHEIT", "TRAINING"
    val summary: String,
    val fullExplanation: String,
    val practicalTip: String,
    val sourceLabel: String = "Verhaltens- & Alltagswissen",
    val lastReviewed: String = "Redaktionelle Zusammenstellung",
    val reviewStatus: String = "Kein Tierarzt-Ersatz"
)

object PetEncyclopedia {

    val articles = listOf(
        // --- KÖRPERSPRACHE & VERHALTEN HUND ---
        EncyclopediaArticle(
            id = "dog_calming_signals",
            titleGerman = "Beschwichtigungssignale (Calming Signals)",
            subtitleGerman = "Die feine Diplomatensprache des Hundes nach Turid Rugaas",
            species = PetSpecies.DOG,
            category = "KÖRPERSPRACHE",
            summary = "Hunde nutzen subtile Signale wie Kopf abwenden, Blinzeln und Lippenlecken, um Konflikte im Keim zu ersticken.",
            fullExplanation = "Lange bevor ein Hund knurrt oder schnappt, sendet er Dutzende Beschwichtigungssignale aus. Dazu gehören das Abwenden des Blicks, das Lecken über die eigene Schnauze ('Nose Lick'), das Verlangsamen der Bewegung, das Einfrieren ('Freeze') oder das Laufen in einem weiten Bogen um andere Hunde. Diese Signale dienen nicht nur der Deeskalation gegenüber Artgenossen und Menschen, sondern helfen dem Hund auch, sein eigenes inneres Erregungsniveau zu senken.",
            practicalTip = "Achte auf Lippenlecken und Blickabwenden beim Tierarzt oder beim Kraulen am Kopf: Zeigt dein Hund diese Signale, bittet er höflich um etwas mehr Abstand. Belohne diese feine Kommunikation, indem du ihm Raum gibst."
        ),
        EncyclopediaArticle(
            id = "dog_shake",
            titleGerman = "Das Ausschütteln nach der Aufregung",
            subtitleGerman = "Der biologische 'Nervensystem-Reset' des Hundes",
            species = PetSpecies.DOG,
            category = "KÖRPERSPRACHE",
            summary = "Wenn Hunde sich trocken schütteln, bauen sie akuten Stress und Adrenalin blitzschnell ab.",
            fullExplanation = "Beobachte deinen Hund nach einer Hundebegegnung, einem Tierarztbesuch oder nachdem eine fremde Person ihn berührt hat: Oft schüttelt er sich von der Schnauze bis zur Schwanzspitze, obwohl er gar nicht nass ist. In der Verhaltensbiologie nennt man das eine Entlastungs- oder Übersprungshandlung. Der Parasympathikus übernimmt wieder das Ruder, der Muskeltonus lockert sich und der Puls sinkt.",
            practicalTip = "Freue dich über das Ausschütteln! Es zeigt dir: 'Die Situation war gerade anstrengend, aber ich habe sie erfolgreich verarbeitet und bin wieder im Gleichgewicht.'"
        ),
        EncyclopediaArticle(
            id = "dog_yawn",
            titleGerman = "Gähnen: Müde oder im Stress?",
            subtitleGerman = "Thermoregulation des Gehirns und Deeskalationssignal",
            species = PetSpecies.DOG,
            category = "KÖRPERSPRACHE",
            summary = "Gähnt ein Hund in einer aktiven Situation, ist er selten schläfrig – er bittet um Ruhe und kühlt sein Gehirn.",
            fullExplanation = "Wenn du dich frontal über deinen Hund beugst, ihn fest umarmst oder ein fremdes Kind ihn bedrängt und er gähnt, signalisiert er Unbehagen. Das Einatmen kühler Luft kühlt zudem das Gehirn und reguliert die sympathische Erregung herunter.",
            practicalTip = "Gähne ruhig selbst einmal und wende den Blick ab, wenn dein Hund gestresst ist. Hunde verstehen dieses Signal auch von Menschen und entspannen sich spürbar!"
        ),
        EncyclopediaArticle(
            id = "dog_zoomies",
            titleGerman = "Die 'Zoomies' (FRAPs)",
            subtitleGerman = "Frenetische Aktivitätsperioden: Woher der rasante Renn-Anfall kommt",
            species = PetSpecies.DOG,
            category = "PSYCHOLOGIE",
            summary = "Rasendes Im-Kreis-Rennen nach dem Baden oder Spaziergang ist ein gesundes Ventil des Nervensystems.",
            fullExplanation = "Die Wissenschaft nennt sie 'Frenetic Random Activity Periods' (FRAPs). Sie treten auf, wenn der Hund angestauten Stress (z. B. nach einem unangenehmen Bad oder langem Stillsitzen) oder plötzliche pure Euphorie in motorische Energie umwandelt. Es ist ein vollkommen gesundes physiologisches Ventil.",
            practicalTip = "Einfach schmunzeln und den Weg frei räumen, damit er nicht gegen Glastüren oder rutschige Kanten prallt. Nicht versuchen, ihn festzuhalten – nach 1-2 Minuten legt sich die Energie von selbst."
        ),
        EncyclopediaArticle(
            id = "dog_head_tilt",
            titleGerman = "Kopf schieflegen beim Sprechen",
            subtitleGerman = "Warum Hunde so herzerweichend den Kopf neigen",
            species = PetSpecies.DOG,
            category = "PSYCHOLOGIE",
            summary = "Hunde neigen den Kopf, um Schallquellen exakt zu orten und unsere Mimik ungehindert zu sehen.",
            fullExplanation = "Erstens ermöglicht das Neigen den Ohrmuscheln, die genaue Frequenz und Richtung von Geräuschen (vor allem hohe, interessante Stimmlagen) optimal abzugleichen. Zweitens verdeckt die lange Hundeschnauze bei frontaler Sicht die untere Mundpartie des Menschen – das Neigen gibt den Blick auf unsere Lippen frei, um unsere Mimik zu lesen!",
            practicalTip = "Wenn dein Hund den Kopf schieflegt, versucht er hochkonzentriert zu verstehen, was du von ihm möchtest. Lobe ihn für diese wunderbare Aufmerksamkeit."
        ),
        EncyclopediaArticle(
            id = "dog_separation_anxiety",
            titleGerman = "Alleinbleiben & Trennungsstress",
            subtitleGerman = "Wie Hunde lernen, gelassen allein zu Hause zu entspannen",
            species = PetSpecies.DOG,
            category = "TRAINING",
            summary = "Echtes Alleinbleiben bedeutet nicht 'Aushalten', sondern dass der Hund entspannt schläft.",
            fullExplanation = "Hunde sind hochsoziale Rudeltiere. Alleinsein widerspricht ihrem Urinstinkt, es sei denn, sie haben in winzigen Mikroschritten gelernt, dass Alleinsein vollkommen sicher ist. Trennungsangst äußert sich durch Heulen, Zerstören an Türen, Speicheln oder Urinieren.",
            practicalTip = "Beginne mit Sekunden: Verlasse das Zimmer, schließe die Tür und kehre nach 5 Sekunden ruhig zurück, bevor der Hund unruhig wird. Steigere die Zeit erst, wenn er vollkommen tiefenentspannt liegen bleibt."
        ),
        EncyclopediaArticle(
            id = "dog_resource_guarding",
            titleGerman = "Ressourcenverteidigung: Warum Bestrafung schadet",
            subtitleGerman = "Kauknochen und Spielzeug tauschen statt wegnehmen",
            species = PetSpecies.DOG,
            category = "TRAINING",
            summary = "Wer dem Hund Futter gewaltsam entreißt, verstärkt seine Angst vor Verlust und provoziert Beißvorfälle.",
            fullExplanation = "Aus Hundesicht ist es vollkommen natürlich, eine gefundene Beute zu sichern. Wenn Menschen dem Hund regelmäßig Futter wegnehmen ('um Dominanz zu zeigen'), lernt der Hund nur eines: Menschen sind unberechenbare Futterdiebe. Das Knurren ist eine höfliche Warnung, die man niemals bestrafen darf.",
            practicalTip = "Übe das 'Tauschspiel': Biete dem Hund ein noch besseres Leckerli (z. B. ein Stück Wurst oder Käse) an. Erst wenn er die Beute freiwillig ablegt, nimmst du sie auf, belohnst ihn und gibst sie ihm oft sofort wieder zurück."
        ),

        // --- KÖRPERSPRACHE & VERHALTEN KATZE ---
        EncyclopediaArticle(
            id = "cat_purr",
            titleGerman = "Das Geheimnis des Schnurrens",
            subtitleGerman = "Heilfrequenzen von 25 bis 150 Hertz für Knochen und Gewebe",
            species = PetSpecies.CAT,
            category = "LAUTE",
            summary = "Katzen schnurren bei Zufriedenheit – aber auch bei Schmerzen und Angst zur Selbstheilung.",
            fullExplanation = "Die niederfrequenten Vibrationen (ca. 25–150 Hz) beim Schnurren stimulieren nachweislich das Knochenwachstum, lindern Schmerzen und fördern die Regeneration von Sehnen und Gewebe. Katzen nutzen das Schnurren als körpereigene 'Therapie'. Schnurrt eine Katze beim Tierarzt oder bei Verletzungen, ist das ein Signal extremer Schmerzbewältigung und Beschwichtigung.",
            practicalTip = "Achte auf den Gesamtzustand: Liegt die Katze entspannt schnurrend auf deinem Schoß? -> Pure Zufriedenheit. Liegt sie verkrampft in der Ecke und schnurrt ununterbrochen? -> Sofort Tierarzt aufsuchen!"
        ),
        EncyclopediaArticle(
            id = "cat_kneading",
            titleGerman = "Der Milchtritt (Treteln / Kneten)",
            subtitleGerman = "Die Rückkehr ins paradiesische Kätzchen-Gefühl",
            species = PetSpecies.CAT,
            category = "PSYCHOLOGIE",
            summary = "Mit den Vorderpfoten rhythmisch Decken oder deinen Bauch kneten ist der höchste Vertrauensbeweis.",
            fullExplanation = "Neugeborene Kätzchen kneten instinktiv das Gesäuge der Mutterkatze, um den Milchfluss anzuregen. Da sich dieser Reflex tief in der neuronalen Belohnungsbahn verankert, zeigen auch erwachsene Hauskatzen dieses Verhalten, wenn sie sich zu 100 % geborgen und geliebt fühlen. An den Pfotenballen sitzen zudem Duftdrüsen, mit denen sie dich liebevoll als 'ihr Zuhause' markieren.",
            practicalTip = "Lege eine weiche Decke über deine Beine, damit die spitzen Krallen beim Kneten keine Kratzer hinterlassen. Bestrafe die Katze niemals dafür – es ist pure Liebe."
        ),
        EncyclopediaArticle(
            id = "feline_slow_blink",
            titleGerman = "Der Katzenkuss (Slow Blink)",
            subtitleGerman = "Wie du mit deinen Augen 'Ich liebe dich' auf Katzisch sagst",
            species = PetSpecies.CAT,
            category = "KÖRPERSPRACHE",
            summary = "Langsames Blinzeln signalisiert einer Katze Friedfertigkeit und tiefes Vertrauen.",
            fullExplanation = "Im Raubtierreich bedeutet ununterbrochenes Starren eine direkte Kriegserklärung oder die Vorbereitung zum Beuteangriff. Wenn eine Katze die Augen schließt und langsam wieder öffnet, verzichtet sie bewusst auf optische Kontrolle – ein Beweis, dass sie dich für absolut sicher und freundlich hält.",
            practicalTip = "Schau deine Katze mit weichem Blick an, schließe für zwei Sekunden langsam die Augen und öffne sie wieder. Oft wird sie sofort zurückblinzeln und zu dir schnurren."
        ),
        EncyclopediaArticle(
            id = "cat_tail_language",
            titleGerman = "Die Schwanzsprache der Katze",
            subtitleGerman = "Vom aufrechten Fragezeichen bis zur peitschenden Lauerhaltung",
            species = PetSpecies.CAT,
            category = "KÖRPERSPRACHE",
            summary = "Der Schwanz ist das zuverlässigste Stimmungsbarometer jeder Hauskatze.",
            fullExplanation = "Ein senkrecht aufgerichteter Schwanz mit leicht gekrümmter Spitze bedeutet: 'Hallo Freund, ich freue mich sehr, dich zu sehen!'. Wenn die Schwanzspitze leicht zuckt, ist die Katze fokussiert oder innerlich angespannt. Schlägt der ganze Schwanz von einer Seite zur anderen, herrscht höchste Reizüberflutung oder akute Abwehrbereitschaft.",
            practicalTip = "Höre sofort auf zu streicheln, sobald der Schwanz der Katze anfängt unruhig von links nach rechts zu peitschen – sonst folgt binnen Sekunden ein Abwehrschnappen."
        ),
        EncyclopediaArticle(
            id = "cat_petting_aggression",
            titleGerman = "Überreizung beim Streicheln (Petting-Induced Aggression)",
            subtitleGerman = "Warum Katzen plötzlich beim Kraulen zubeißen",
            species = PetSpecies.CAT,
            category = "PSYCHOLOGIE",
            summary = "Das plötzliche Schnappen beim Kraulen ist keine Bosheit, sondern ein neurophysiologischer Reizüberlauf.",
            fullExplanation = "Katzen besitzen hochsensible Nervenenden in den Haarfollikeln. Wiederholtes Streicheln über dieselbe Stelle (vor allem an Bauch, Flanken und Schwanzansatz) wechselt im Nervensystem der Katze plötzlich von 'angenehm' zu 'schmerzhaft elektrisierend'. Vor dem Biss kündigt die Katze dies an: Die Ohren drehen sich seitlich, die Pupillen weiten sich, und die Schwanzspitze zuckt.",
            practicalTip = "Kraulen am Kopf, an den Wangen und unter dem Kinn lieben die meisten Katzen dauerhaft. Den empfindlichen Bauch solltest du nur berühren, wenn du die Warnsignale deiner Katze perfekt lesen kannst."
        ),

        // --- GESUNDHEIT & ERSTE HILFE ---
        EncyclopediaArticle(
            id = "first_aid_tpr",
            titleGerman = "Erste Hilfe: Die T-P-R-Vitalwerte",
            subtitleGerman = "Temperatur, Puls und Atmung beim Hund und bei der Katze",
            species = PetSpecies.DOG,
            category = "GESUNDHEIT",
            summary = "Im Notfall entscheiden wenige Minuten: So überprüfst du Puls, Atmung und Kreislauf deines Tieres.",
            fullExplanation = "Normwerte beim erwachsenen Hund: Temperatur 37,5–39,0°C, Puls 70–120 Schläge/Min (große Hunde langsamer, Welpen schneller), Atmung 15–30 Züge/Min. Bei der Katze: Temperatur 38,0–39,2°C, Puls 140–200 Schläge/Min, Atmung 20–30 Züge/Min. Die kapilläre Füllungszeit (Druck auf das Zahnfleisch mit dem Finger) muss unter 2 Sekunden liegen.",
            practicalTip = "Prüfe den Puls an der Innenseite des Oberschenkels in der Schenkelspalte (Femoralarterie). Übe das Tasten in entspannten Zeiten, damit du im Notfall geübt bist!"
        ),
        EncyclopediaArticle(
            id = "gastric_torsion",
            titleGerman = "Magendrehung beim Hund (Torsio ventriculi)",
            subtitleGerman = "Der lebensgefährliche Notfall: Minuten entscheiden",
            species = PetSpecies.DOG,
            category = "GESUNDHEIT",
            summary = "Aufgasender, trommelharter Bauch und erfolgloses Würgen sind Alarmsignale für eine sofortige Not-OP.",
            fullExplanation = "Besonders große Rassen mit tiefem Brustkorb (Deutsche Dogge, Schäferhund, Retriever, Boxer) sind gefährdet. Der Magen dreht sich um seine Längsachse, schnürt Blutgefäße ab und gast rasant auf. Typische Zeichen: Der Hund versucht vergeblich zu erbrechen (nur weißer Schleim), hechelt panisch, wandert unruhig umher und die Flanken blähen sich asymmetrisch auf.",
            practicalTip = "SOFORT in die nächste Tierklinik fahren und vorab telefonisch ankündigen! Niemals nach dem Fressen toben lassen, sondern 2 Stunden strikte Ruhe verordnen."
        ),
        EncyclopediaArticle(
            id = "poison_emergency",
            titleGerman = "Giftnotfall: Sofortmaßnahmen",
            subtitleGerman = "Was tun, wenn das Haustier Schokolade, Xylit oder Gift gefressen hat?",
            species = PetSpecies.DOG,
            category = "GESUNDHEIT",
            summary = "Niemals eigenmächtig Erbrechen auslösen – sofort Verpackung sichern und Tierklinik kontaktieren.",
            fullExplanation = "Bei Vergiftungen zählt jede Viertelstunde. Erbrechen darf nur vom Tierarzt medikamentös ausgelöst werden, da ätzende Stoffe die Speiseröhre sonst ein zweites Mal zerstören. Wichtige Angaben für den Tierarzt: Was wurde gefressen? Wann genau? Wie viel wiegt das Tier? Verpackung oder Reste unbedingt mitnehmen.",
            practicalTip = "Speichere die Telefonnummer der nächsten 24h-Tierklinik und des tierärztlichen Notdienstes als Notfallkontakt in PawLens ein!"
        ),
        EncyclopediaArticle(
            id = "moro_soup",
            titleGerman = "Die Morosche Karottensuppe",
            subtitleGerman = "Das geniale, wissenschaftliche Naturheilmittel bei Durchfall",
            species = PetSpecies.DOG,
            category = "GESUNDHEIT",
            summary = "1 Stunde gekochte Karotten bilden Oligogalakturonide, die Durchfallbakterien im Darm binden.",
            fullExplanation = "Benannt nach dem Heidelberger Kinderarzt Ernst Moro: Durch das mindestens 60-minütige Kochen von 500g Karotten in 1 Liter Wasser entstehen spezielle Zuckermoleküle. Diese ähneln den Rezeptoren der Darmwand so stark, dass krankmachende Bakterien (wie E. coli) an den Karottenmolekülen andocken und einfach mit dem Kot ausgeschieden werden, statt die Darmwand zu schädigen.",
            practicalTip = "Rezept: 500g Karotten 60-90 Min. in 1 Liter Wasser köcheln, fein pürieren, mit Wasser auf 1 Liter auffüllen und 1 TL Salz zugeben. Vor den Mahlzeiten in kleinen Portionen lauwarm anbieten."
        ),
        EncyclopediaArticle(
            id = "senior_pet_care",
            titleGerman = "Senioren-Fürsorge: Demenz & Arthrose",
            subtitleGerman = "Wie du älteren Hunden und Katzen ihren Lebensabend erleichtern kannst",
            species = PetSpecies.DOG,
            category = "GESUNDHEIT",
            summary = "Nächtliches Wandern und Verwirrung sind oft Zeichen des kognitiven Dysfunktionssyndroms (CDS).",
            fullExplanation = "Ähnlich wie beim Menschen altern Gehirn und Gelenke. Ältere Tiere brauchen rutschfeste Teppiche auf glatten Böden, Rampen ins Auto oder aufs Sofa, erhöhte Futternäpfe und eine geduldige Begleitung. Nahrungsergänzungen mit Omega-3-Fettsäuren (EPA/DHA) und Antioxidantien unterstützen Gehirn und Bewegungsapparat spürbar.",
            practicalTip = "Lass bei älteren Katzen ab 8 Jahren jährlich den Blutdruck und die Nierenwerte (SDMA/Kreatinin) prüfen. Bei Hunden helfen physiotherapeutische Übungen, Muskulatur trotz Arthrose zu erhalten."
        ),
        EncyclopediaArticle(
            id = "dog_cat_integration",
            titleGerman = "Hund und Katze aneinander gewöhnen",
            subtitleGerman = "Schrittweises Kennenlernen ohne Jagdszenen und Kratzer",
            species = PetSpecies.CAT,
            category = "TRAINING",
            summary = "Geruchsaustausch und sichere Rückzugsorte für die Katze sind der Schlüssel zum harmonischen Zusammenleben.",
            fullExplanation = "Katzen und Hunde sprechen eine gegensätzliche Körpersprache: Ein wedelnder Schwanz bedeutet beim Hund Erregung/Freude, bei der Katze Verärgerung. Eine langsame Annäherung über Dufttücher, Trenngitter und kontrollierte Begegnungen an der Leine verhindert, dass der Hund die Katze als Beute begreift.",
            practicalTip = "Die Katze muss immer erhöhte Fluchtwege (Regale, Kratzbäume) haben, die der Hund nicht erreichen kann. Belohne den Hund jedes Mal, wenn er die Katze ruhig anschaut und sich dann entspannt zu dir umwendet."
        )
    )

    fun localize(article: EncyclopediaArticle, isGerman: Boolean): EncyclopediaArticle =
        if (isGerman) article else PetEncyclopediaEnglishData.localize(article)

    fun searchArticles(
        query: String,
        species: PetSpecies?,
        isGerman: Boolean = true
    ): List<EncyclopediaArticle> {
        val q = query.trim().lowercase()
        val matches = articles.filter { article ->
            val matchesSpecies = species == null || article.species == species
            val matchesQuery = q.isEmpty() ||
                article.titleGerman.lowercase().contains(q) ||
                article.subtitleGerman.lowercase().contains(q) ||
                article.summary.lowercase().contains(q) ||
                article.fullExplanation.lowercase().contains(q) ||
                article.category.lowercase().contains(q) ||
                PetEncyclopediaEnglishData.matchesEnglish(article.id, q)
            matchesSpecies && matchesQuery
        }
        return if (isGerman) matches else matches.map { PetEncyclopediaEnglishData.localize(it) }
    }
}
