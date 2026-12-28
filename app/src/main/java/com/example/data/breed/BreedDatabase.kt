package com.example.data.breed

import com.example.model.PetSpecies

data class BreedInfo(
    val id: String,
    val species: PetSpecies,
    val nameGerman: String,
    val originCountry: String,
    val category: String,
    val characterTraits: List<String>,
    val energyLevel: Int, // 1 - 5
    val sheddingLevel: Int, // 1 - 5
    val temperamentDescription: String,
    val typicalBodyLanguageQuirks: String,
    val typicalVocalizations: String,
    val healthPredispositions: List<String>,
    val exerciseNeedsGerman: String,
    val groomingNeedsGerman: String,
    val wikipediaTitle: String
)

object BreedDatabase {

    val breeds: List<BreedInfo> = listOf(
        // DOGS
        BreedInfo(
            id = "golden_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Golden Retriever",
            originCountry = "Großbritannien",
            category = "FCI Gruppe 8: Apportier- & Stöberhunde",
            characterTraits = listOf("Freundlich", "Intelligent", "Sanftmütig", "Will to please", "Kinderlieb"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Äußerst ausgeglichen, lernwillig und anpassungsfähig. Verzeiht Erziehungsfehler gut und liebt familiären Anschluss über alles.",
            typicalBodyLanguageQuirks = "Trägt gerne Spielzeuge oder Hausschuhe im Maul bei der Begrüßung zur Aufregungs-Regulation ('Submissive Carrying'). Zeigt sehr weiche Augen ('Soft Eyes') und ausgeprägte Beißhemmung ('Soft Mouth').",
            typicalVocalizations = "Bellt selten ohne Grund; gibt bei Freude oft freudige Brumm- und Gurr-Laute von sich.",
            healthPredispositions = listOf("Hüftdysplasie (HD)", "Ellbogendysplasie (ED)", "Progressive Retinaatrophie (PRA)"),
            exerciseNeedsGerman = "Hoch: Täglich mindestens 1,5 bis 2 Stunden Auslauf, liebt Schwimmen und Dummy-Training.",
            groomingNeedsGerman = "Regelmäßiges Bürsten (2-3x pro Woche), besonders zur Fellwechsel-Zeit.",
            wikipediaTitle = "Golden_Retriever"
        ),
        BreedInfo(
            id = "labrador_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Labrador Retriever",
            originCountry = "Kanada / Großbritannien",
            category = "FCI Gruppe 8: Apportierhunde",
            characterTraits = listOf("Aktiv", "Lebensfroh", "Verfressen", "Geduldig", "Wasserverrückt"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Unglaublich loyaler Familien- und Arbeitshund mit legendärem Appetit. Stets optimistisch und menschenbezogen.",
            typicalBodyLanguageQuirks = "Wedelt oft mit dem ganzen Hinterteil ('Whole-Body-Wag'). Kann im Überschwang der Begrüßung stürmisch anspringen.",
            typicalVocalizations = "Kurzes forderndes Bellen, wenn Futter zubereitet wird.",
            healthPredispositions = listOf("Neigung zu Übergewicht", "Gelenkprobleme (HD/ED)", "Exercise Induced Collapse (EIC)"),
            exerciseNeedsGerman = "Sehr hoch: Such- und Apportierspiele, Nasenarbeit und viel Bewegung verhindern Übergewicht.",
            groomingNeedsGerman = "Pflegeleichtes, aber stark haarendes Stockhaar mit dichter Unterwolle.",
            wikipediaTitle = "Labrador_Retriever"
        ),
        BreedInfo(
            id = "schaeferhund",
            species = PetSpecies.DOG,
            nameGerman = "Deutscher Schäferhund",
            originCountry = "Deutschland",
            category = "FCI Gruppe 1: Schäfer- & Treibhunde",
            characterTraits = listOf("Aufmerksam", "Wachsam", "Arbeitsfreudig", "Treu", "Nervenstark"),
            energyLevel = 5,
            sheddingLevel = 5,
            temperamentDescription = "Hochintelligenter Dienst- und Begleithund mit starkem Schutztrieb und tiefer Bindung an seine primäre Bezugsperson.",
            typicalBodyLanguageQuirks = "Extrem aufmerksame Ohrenhaltung; scannt die Umgebung unablässig. Neigt bei Unterforderung zu stereotypem Kreisdrehen oder Bellen.",
            typicalVocalizations = "Deutliches Meldebellen an der Haustür, stimmlich sehr expressiv bei der Arbeit.",
            healthPredispositions = listOf("Hüft- und Ellbogendysplasie", "Degenerative Myelopathie (DM)", "Magen-Darm-Sensibilität"),
            exerciseNeedsGerman = "Sehr hoch: Benötigt täglich mentale Auslastung (Fährtenarbeit, Mantrailing, Obedience) und viel Bewegung.",
            groomingNeedsGerman = "Tägliches Ausbürsten der dichten Unterwolle im Frühjahr und Herbst.",
            wikipediaTitle = "Deutscher_Schäferhund"
        ),
        BreedInfo(
            id = "franz_bulldogge",
            species = PetSpecies.DOG,
            nameGerman = "Französische Bulldogge (Bully)",
            originCountry = "Frankreich",
            category = "FCI Gruppe 9: Gesellschafts- & Begleithunde",
            characterTraits = listOf("Clownesk", "Anhänglich", "Verspielt", "Dickköpfig", "Gemütlich"),
            energyLevel = 2,
            sheddingLevel = 2,
            temperamentDescription = "Liebenswerter Charmeur und Sofakuschler mit gelegentlichem 'Terrier-Dickkopf'. Liebt menschliche Nähe.",
            typicalBodyLanguageQuirks = "Aufgrund der kurzen Rute und flachen Schnauze ist die Körpersprache für andere Hunde oft schwerer lesbar. Die charakteristischen 'Fledermausohren' sind stets aufgerichtet.",
            typicalVocalizations = "Typische Schnarch-, Grunz- und Schnaufgeräusche bedingt durch das brachyzephale Profil.",
            healthPredispositions = listOf("Brachyzephales Atemnotsyndrom (BOAS)", "Bandscheibenvorfall (Keilwirbel)", "Hautfalten-Entzündungen"),
            exerciseNeedsGerman = "Moderat: Kurze, abwechslungsreiche Gassirunden. Bei Hitze im Sommer unbedingt vor Überhitzung schützen!",
            groomingNeedsGerman = "Regelmäßiges Reinigen der Gesichtsfalten mit feuchtem Tuch und Trockentupfen.",
            wikipediaTitle = "Französische_Bulldogge"
        ),
        BreedInfo(
            id = "dackel",
            species = PetSpecies.DOG,
            nameGerman = "Dackel / Teckel / Dachshund",
            originCountry = "Deutschland",
            category = "FCI Gruppe 4: Dachshunde",
            characterTraits = listOf("Mutig", "Eigenständig", "Jagdtriebig", "Treue Seele", "Selbstbewusst"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Großer Hund im kleinen Körper. Gezüchtet für die selbstständige Baujagd auf Fuchs und Dachs, daher sehr willensstark.",
            typicalBodyLanguageQuirks = "Stellt sich bei Wildspuren steif auf, Rute bildet eine Linie mit dem Rücken. Zeigt stolze, aufrechte Brust.",
            typicalVocalizations = "Erstaunlich tiefe, durchdringende Stimme ('Standlaut') beim Anzeigen von Beute.",
            healthPredispositions = listOf("Dackellähme (Bandscheibenvorfall)", "Übergewicht", "Herzklappen-Erkrankungen"),
            exerciseNeedsGerman = "Mittel bis hoch: Schnüffelspaziergänge und Fährtenspiele; Treppensteigen sollte minimiert werden.",
            groomingNeedsGerman = "Je nach Fellart (Kurzhaar, Rauhaar, Langhaar): Rauhaar muss 2-3x jährlich getrimmt werden.",
            wikipediaTitle = "Dackel"
        ),
        BreedInfo(
            id = "australian_shepherd",
            species = PetSpecies.DOG,
            nameGerman = "Australian Shepherd (Aussie)",
            originCountry = "USA",
            category = "FCI Gruppe 1: Hütehunde",
            characterTraits = listOf("Hochentwickelter Geist", "Blitzschnell", "Sensibel", "Hütetrieb", "Aktiv"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Arbeits-Junkie und Denker. Braucht klare Führung, da er sonst selbstständig anfängt, Jogger, Kinder oder Autos zu 'hüten'.",
            typicalBodyLanguageQuirks = "Typisches Hüte-Kriechen ('Crouching'): Senkt den Kopf auf Schulterhöhe und fixiert Bewegungsreize ununterbrochen.",
            typicalVocalizations = "Kann bei mangelnder Impulskontrolle zum Kläffen und Frustbellen neigen.",
            healthPredispositions = listOf("MDR1-Gendefekt (Medikamenten-Unverträglichkeit)", "HD/ED", "Augenerkrankungen (CEA)"),
            exerciseNeedsGerman = "Extrem hoch: Agility, Flyball, Tricktraining, mentale Ruheübungen sind Pflicht.",
            groomingNeedsGerman = "Dichtes, wetterfestes Fell wöchentlich gründlich bürsten.",
            wikipediaTitle = "Australian_Shepherd"
        ),
        BreedInfo(
            id = "jack_russell",
            species = PetSpecies.DOG,
            nameGerman = "Jack Russell Terrier",
            originCountry = "Großbritannien / Australien",
            category = "FCI Gruppe 3: Terrier",
            characterTraits = listOf("Furchtlos", "Energiebündel", "Passioniert", "Schnell", "Clever"),
            energyLevel = 5,
            sheddingLevel = 3,
            temperamentDescription = "Ein Vulkan auf vier Pfoten. Nie müde, hochintelligent und immer auf der Suche nach einem Abenteuer.",
            typicalBodyLanguageQuirks = "Hüpft bei Vorfreude federnd senkrecht in die Luft. Rute steht fast immer hoch aufgerichtet.",
            typicalVocalizations = "Helles, aufgeregtes Bellen und Jagdlaute.",
            healthPredispositions = listOf("Patellaluxation (Kniescheibe)", "Taubheit bei vorwiegend weißen Hunden", "Augenkrankheiten"),
            exerciseNeedsGerman = "Sehr hoch: Braucht fordernde Denkspiele, Ball-Apportieren und konsequente Ruhe-Phasen.",
            groomingNeedsGerman = "Glatthaar haart ganzjährig; Rauhaar muss regelmäßig von Hand getrimmt werden.",
            wikipediaTitle = "Jack_Russell_Terrier"
        ),
        BreedInfo(
            id = "border_collie",
            species = PetSpecies.DOG,
            nameGerman = "Border Collie",
            originCountry = "Großbritannien",
            category = "FCI Gruppe 1: Hütehunde",
            characterTraits = listOf("Das Genie unter den Hunden", "Hyperfokussiert", "Sensibel", "Workaholic"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Gilt als die lernfähigste Hunderasse der Welt. Verknüpft Signale rasant, lernt aber auch unerwünschtes Verhalten sekundenschnell.",
            typicalBodyLanguageQuirks = "Der berüchtigte 'Eye'-Blick: Fixiert Objekte im geduckten Schleichgang wie eine Raubkatze.",
            typicalVocalizations = "Reagiert sensibel auf Pfiffe und Tonschwankungen; meldet Umweltveränderungen rasch.",
            healthPredispositions = listOf("MDR1-Defekt", "Collie Eye Anomaly (CEA)", "Epilepsie"),
            exerciseNeedsGerman = "Maximal: Benötigt echte Kopfarbeit (Hütetraining, Obedience, Dog Dance) und striktes Erlernen von Ruhe.",
            groomingNeedsGerman = "Mehrmals wöchentlich kämmen, um Verfilzungen hinter den Ohren und an den Beinen zu verhindern.",
            wikipediaTitle = "Border_Collie"
        ),
        BreedInfo(
            id = "mischling_hund",
            species = PetSpecies.DOG,
            nameGerman = "Mischling / Mix (Hund)",
            originCountry = "Weltweit",
            category = "Individuelles Unikat",
            characterTraits = listOf("Einzigartig", "Vielseitig", "Überraschungspaket", "Anpassungsfähig"),
            energyLevel = 3,
            sheddingLevel = 3,
            temperamentDescription = "Vereint die besten Gene verschiedener Rassen. Oft robuster gegen spezifische Rassekrankheiten (Heterosis-Effekt).",
            typicalBodyLanguageQuirks = "Kombiniert Merkmale der beteiligten Vorfahren. Die Einzelfallbeobachtung von Ohren- und Rutenhaltung ist hier der verlässlichste Schlüssel.",
            typicalVocalizations = "Individuell nach Elterntieren.",
            healthPredispositions = listOf("Allgemeine Vorsorge: Regelmäßige Zahn- und Gelenkkontrolle"),
            exerciseNeedsGerman = "Orientiert sich an Größe und Energielevel des individuellen Hundes.",
            groomingNeedsGerman = "Passend zur jeweiligen Fellstruktur (kurz, drahtig oder seidig).",
            wikipediaTitle = "Mischling"
        ),

        // CATS
        BreedInfo(
            id = "europaeisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Europäisch Kurzhaar (Hauskatze)",
            originCountry = "Europa",
            category = "Kurzhaar-Rasse",
            characterTraits = listOf("Robust", "Guter Jäger", "Anhänglich", "Neugierig", "Selbstständig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Die klassische europäische Haus- und Bauernhofkatze. Äußerst gesund, nervenstark und treu gegenüber ihren Menschen.",
            typicalBodyLanguageQuirks = "Gekonnte Pirschhaltung mit wackelndem Hintern vor dem Sprung. Begrüßt Bezugspersonen mit steilem Fragezeichen-Schwanz.",
            typicalVocalizations = "Großes Repertoire: Vom freundlichen 'Miau' zur Begrüßung bis zum Schnattern am Fenster bei Vögeln.",
            healthPredispositions = listOf("Sehr robuste Rasse; auf Nierengesundheit und Zahnstein im Alter achten"),
            exerciseNeedsGerman = "Freigänger jagen gern stundenlang; Wohnungskatzen brauchen aktive Spielzeiten mit Angeln und Bällen.",
            groomingNeedsGerman = "Sehr pflegeleicht: Katze putzt sich selbstständig, wöchentliches Bürsten stärkt die Bindung.",
            wikipediaTitle = "Europäisch_Kurzhaar"
        ),
        BreedInfo(
            id = "britisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Britisch Kurzhaar (BKH)",
            originCountry = "Großbritannien",
            category = "Kurzhaar-Rasse (Teddy-Optik)",
            characterTraits = listOf("Ruhig", "Gelassen", "Bärig", "Unaufdringlich", "Familienfreundlich"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Die gemütliche Aristokratin unter den Katzen. Liebt Gesellschaft, liegt aber lieber neben ihren Menschen als auf dem Arm getragen zu werden.",
            typicalBodyLanguageQuirks = "Rollt sich gerne in der 'Katzenbrot'-Haltung mit eingeklappten Pfoten zusammen. Zeigt Stress eher durch stummen Rückzug als durch Aggression.",
            typicalVocalizations = "Sehr leise, zarte Pieps-Stimme im Kontrast zum kräftigen Körperbau.",
            healthPredispositions = listOf("Hypertrophe Kardiomyopathie (HCM)", "Polyzystische Nierenerkrankung (PKD)", "Übergewicht"),
            exerciseNeedsGerman = "Gemütlich: Muss durch Intelligenzspielzeug und Federangeln zu Bewegung animiert werden.",
            groomingNeedsGerman = "Dichtes 'Plüschfell' mit viel Unterwolle; während des Fellwechsels 2x pro Woche bürsten.",
            wikipediaTitle = "Britisch_Kurzhaar"
        ),
        BreedInfo(
            id = "maine_coon",
            species = PetSpecies.CAT,
            nameGerman = "Maine Coon ('Der sanfte Riese')",
            originCountry = "USA (Maine)",
            category = "Waldkatzen / Halblanghaar",
            characterTraits = listOf("Hundefreundlich", "Wasserliebend", "Sanftmütig", "Gesprächig", "Groß"),
            energyLevel = 3,
            sheddingLevel = 4,
            temperamentDescription = "Eine der größten Hauskatzenrassen der Welt. Gilt als 'Hundekatze', weil sie oft apportiert und ihren Menschen überallhin folgt.",
            typicalBodyLanguageQuirks = "Schaufelt oft mit der Pfote im Wassernapf herum, bevor sie trinkt. Schläft gerne ausgestreckt auf dem Rücken.",
            typicalVocalizations = "Berühmt für das fröhliche 'Trillern' und gurrende Begrüßungslaute anstelle eines lauten Miaus.",
            healthPredispositions = listOf("HCM (Herzwand-Verdickung)", "Hüftdysplasie (wegen enormer Körpergröße)", "Spinale Muskelatrophie (SMA)"),
            exerciseNeedsGerman = "Braucht extrem stabile, große Kratzbäume und Platz zum Klettern und Toben.",
            groomingNeedsGerman = "Regelmäßiges Kämmen des buschigen Halblanghaarfells gegen Knötchenbildung.",
            wikipediaTitle = "Maine-Coon-Katze"
        ),
        BreedInfo(
            id = "ragdoll",
            species = PetSpecies.CAT,
            nameGerman = "Ragdoll ('Stoffpuppe')",
            originCountry = "USA",
            category = "Point-Katzen / Halblanghaar",
            characterTraits = listOf("Tiefenentspannt", "Blauäugig", "Kuschelbedürftig", "Sanft", "Vertrauensvoll"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Bekannt dafür, dass sie sich beim Hochheben wie eine weiche Stoffpuppe ('Ragdoll') völlig entspannt hängen lässt.",
            typicalBodyLanguageQuirks = "Folgt dem Menschen auf Schritt und Tritt. Hat oft eine sehr geringe Abwehrbereitschaft; ungeeignet für ungesicherten Freigang.",
            typicalVocalizations = "Sehr leise, melodische Laute.",
            healthPredispositions = listOf("HCM", "Chronische Niereninsuffizienz"),
            exerciseNeedsGerman = "Mäßig: Reine Wohnungskatze oder gesicherter Garten; liebt Kuschelrunden.",
            groomingNeedsGerman = "Seidiges Fell ohne viel Unterwolle; neigt seltener zu Verfilzungen als andere Langhaarrassen.",
            wikipediaTitle = "Ragdoll-Katze"
        ),
        BreedInfo(
            id = "bengal",
            species = PetSpecies.CAT,
            nameGerman = "Bengalkatze (Mini-Leopard)",
            originCountry = "USA",
            category = "Hybridrasse (Asiatische Leopardkatze)",
            characterTraits = listOf("Wildkatzen-Look", "Akrobatisch", "Hochenergetisch", "Wassernarr", "Lautstark"),
            energyLevel = 5,
            sheddingLevel = 1,
            temperamentDescription = "Atemberaubend schönes Fellmuster (Rosetten). Ein Raubtier im Miniaturformat: blitzschnell, neugierig und fordernd.",
            typicalBodyLanguageQuirks = "Springt mühelos aus dem Stand auf Türblätter und Schränke. Geht oft freiwillig mit unter die Dusche oder ins Waschbecken.",
            typicalVocalizations = "Reibeisige, laute, fast exotisch klingende Vokalisierung, wenn sie Aufmerksamkeit einfordert.",
            healthPredispositions = listOf("Progressive Retinaatrophie (PRA-b)", "Pyruvatkinasemangel (PK-def)", "HCM"),
            exerciseNeedsGerman = "Maximal: Benötigt raumhohe Kletterwände, Laufräder für Katzen und Clickertraining gegen Frust.",
            groomingNeedsGerman = "Seidig glänzendes Kurzhaarfell ('Glitter-Effekt'), extrem pflegeleicht.",
            wikipediaTitle = "Bengal_(Katzenrasse)"
        ),
        BreedInfo(
            id = "siam",
            species = PetSpecies.CAT,
            nameGerman = "Siamkatze",
            originCountry = "Thailand",
            category = "Orientalische Katzen",
            characterTraits = listOf("Extrem mitteilsam", "Extrovertiert", "Hochintelligent", "Sensibel", "Sozial"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Die 'Plaudertasche' der Katzenwelt. Geht tiefe Bindungen ein und leidet stark, wenn sie allein ohne Artgenossen gehalten wird.",
            typicalBodyLanguageQuirks = "Schlanker, geschmeidiger Körperbau mit intensiven blauen Augen. Sucht ununterbrochen Körperkontakt und schläft gerne unter der Decke.",
            typicalVocalizations = "Berühmt für ihr lautes, rauchiges 'Baby-Schreien', mit dem sie ganze Konversationen mit dem Halter führt.",
            healthPredispositions = listOf("Schielen (Strabismus)", "Gastrointestinale Sensibilität", "Amyloidose"),
            exerciseNeedsGerman = "Sehr hoch: Liebt Fang- und Jagdspiele und braucht zwingend einen felinen Spielpartner.",
            groomingNeedsGerman = "Sehr kurzes Fell ohne Unterwolle, kaum Haarausfall.",
            wikipediaTitle = "Siamkatze"
        ),
        BreedInfo(
            id = "mischling_katze",
            species = PetSpecies.CAT,
            nameGerman = "Mischling / Mix (Katze)",
            originCountry = "Weltweit",
            category = "Einzigartiges Haustier",
            characterTraits = listOf("Individuell", "Widerstandsfähig", "Charmant", "Liebenswert"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Jede Mix-Katze ist ein unverwechselbares Persönlichkeits-Kunstwerk mit oft robuster Konstitution.",
            typicalBodyLanguageQuirks = "Körpersprache ist der ehrlichste Spiegel ihres Charakters. Die Ohren- und Schwanzsignale der App passen perfekt zu ihr.",
            typicalVocalizations = "Individuelles Repertoire.",
            healthPredispositions = listOf("Regelmäßige Impfungen, Wurmkur und Zahnsteinkontrolle"),
            exerciseNeedsGerman = "Je nach Alter und Temperament; Laserpointer, Kartons und Catnip sind immer beliebt.",
            groomingNeedsGerman = "Gelegentliches Bürsten zur Fellwechselzeit.",
            wikipediaTitle = "Hauskatze"
        )
    )

    fun searchBreeds(query: String, species: PetSpecies?): List<BreedInfo> {
        val q = query.trim().lowercase()
        return breeds.filter { b ->
            val matchSpecies = species == null || b.species == species
            val matchQuery = q.isEmpty() ||
                b.nameGerman.lowercase().contains(q) ||
                b.characterTraits.any { it.lowercase().contains(q) } ||
                b.temperamentDescription.lowercase().contains(q)
            matchSpecies && matchQuery
        }
    }

    fun findBreedByName(name: String): BreedInfo? {
        val q = name.trim().lowercase()
        return breeds.firstOrNull { it.nameGerman.lowercase() == q || it.nameGerman.lowercase().contains(q) }
    }
}
