package com.example.data.breed

import com.example.model.PetSpecies
import java.util.Locale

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
    val wikipediaTitle: String,
    val aliases: List<String> = emptyList()
)

object BreedDatabase {

    val breeds: List<BreedInfo> = listOf(
        // ==========================================
        // HUNDE
        // ==========================================
        BreedInfo(
            id = "golden_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Golden Retriever",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 8: Apportierhunde",
            characterTraits = listOf("Freundlich", "Klug", "Sanft", "Kooperativ", "Kinderlieb"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Ausgeglichen, lernfreudig und sehr anpassungsfähig. Sucht engen Familienanschluss und arbeitet begeistert mit seinem Menschen zusammen.",
            typicalBodyLanguageQuirks = "Trägt zur Begrüßung oft Spielzeug oder Pantoffeln im Maul, um Aufregung abzubauen. Zeigt bei Freude ein sanftes, weites Rutenwedeln.",
            typicalVocalizations = "Bellt selten ohne triftigen Grund; gibt bei Freude leise Brumm- und Gurrlaute von sich.",
            healthPredispositions = listOf("Hüftdysplasie (HD)", "Ellbogendysplasie (ED)", "Augenerkrankungen (PRA)", "Neigung zu Hot Spots"),
            exerciseNeedsGerman = "Hoch: Mindestens 1,5 bis 2 Stunden Auslauf; schwimmt, apportiert und stöbert leidenschaftlich gern.",
            groomingNeedsGerman = "Zwei- bis dreimal pro Woche bürsten, im Fellwechsel täglich gründlich Unterwolle entfernen.",
            wikipediaTitle = "Golden_Retriever",
            aliases = listOf("Goldie", "Golden")
        ),
        BreedInfo(
            id = "labrador_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Labrador Retriever",
            originCountry = "Kanada / Großbritannien",
            category = "FCI-Gruppe 8: Apportierhunde",
            characterTraits = listOf("Aktiv", "Lebensfroh", "Verfressen", "Geduldig", "Wasserliebend"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Zuverlässiger, gut gelaunter Familienhund mit großem Appetit. Immer offen, gutmütig und sehr menschenbezogen.",
            typicalBodyLanguageQuirks = "Wedelt mit dem ganzen Hinterkörper vor Freude. 'Otterrute' schlägt kräftig gegen Beine und Möbel.",
            typicalVocalizations = "Kurzes, forderndes Bellen, wenn Futter oder Bälle im Spiel sind.",
            healthPredispositions = listOf("Neigung zu Fettleibigkeit", "Gelenkprobleme (HD/ED)", "Belastungskollaps (EIC)"),
            exerciseNeedsGerman = "Sehr hoch: Such- und Dummytraining sowie Schwimmen lasten ihn körperlich und geistig aus.",
            groomingNeedsGerman = "Kurzes Fell mit dichter Unterwolle; haart ganzjährig, wöchentlich bürsten.",
            wikipediaTitle = "Labrador_Retriever",
            aliases = listOf("Labbi", "Lab", "Labrador")
        ),
        BreedInfo(
            id = "schaeferhund",
            species = PetSpecies.DOG,
            nameGerman = "Deutscher Schäferhund",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 1: Schäfer- und Treibhunde",
            characterTraits = listOf("Aufmerksam", "Wachsam", "Arbeitsfreudig", "Treu", "Belastbar"),
            energyLevel = 5,
            sheddingLevel = 5,
            temperamentDescription = "Hochentwickelter Gebrauchs- und Familienhund mit ausgeprägtem Schutztrieb und starker Bindung an seine Bezugsperson.",
            typicalBodyLanguageQuirks = "Sehr ausdrucksstarke Stehohren, die jede Schallquelle fixieren. Beobachtet aufmerksam und liegt oft strategisch im Raum.",
            typicalVocalizations = "Kräftiges, klares Meldebellen an Tür und Gartenzaun.",
            healthPredispositions = listOf("Hüft- und Ellbogendysplasie", "Degenerative Myelopathie (DM)", "Empfindlicher Magen"),
            exerciseNeedsGerman = "Sehr hoch: Tägliches intensives Training, Gehorsamkeitsübungen und Fährtenarbeit erforderlich.",
            groomingNeedsGerman = "Im Frühjahr und Herbst massive Unterwolle; regelmäßig mit Unterwollrechen ausbürsten.",
            wikipediaTitle = "Deutscher_Schäferhund",
            aliases = listOf("DSH", "Schäferhund", "German Shepherd")
        ),
        BreedInfo(
            id = "chihuahua",
            species = PetSpecies.DOG,
            nameGerman = "Chihuahua",
            originCountry = "Mexiko",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Mutig", "Anhänglich", "Aufmerksam", "Selbstbewusst", "Lebhaft"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Der kleinste Rassehund der Welt mit dem Ego eines Riesen. Unterschätzt sich nie und sucht engen Körperkontakt zu seiner Lieblingsperson.",
            typicalBodyLanguageQuirks = "Typisches Zittern: Kann Kälte, aber vor allem hohe emotionale Erregung oder Spannung bedeuten. Richtet die großen Ohren wie Radarschüsseln auf.",
            typicalVocalizations = "Helles, wachsames Bellen; warnt vor jedem ungewöhnlichen Geräusch.",
            healthPredispositions = listOf("Patellaluxation (Kniescheibe)", "Zahnstein und Zahnengstand", "Trachealkollaps (Husten bei Halsband-Druck)"),
            exerciseNeedsGerman = "Mäßig, aber überraschend ausdauernd: Spaziergänge, Schnüffelspiele und mentale Aufgaben liebt er.",
            groomingNeedsGerman = "Kurzhaar pflegeleicht; Langhaar regelmäßig bürsten. Brustgeschirr statt Halsband verwenden!",
            wikipediaTitle = "Chihuahua_(Hunderasse)",
            aliases = listOf("Chi")
        ),
        BreedInfo(
            id = "mops",
            species = PetSpecies.DOG,
            nameGerman = "Mops",
            originCountry = "China / Großbritannien",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Fröhlich", "Charmant", "Anhänglich", "Friedlich", "Humorvoll"),
            energyLevel = 2,
            sheddingLevel = 4,
            temperamentDescription = "Lebensfroher, friedfertiger Begleiter mit ausgeprägtem Familiensinn. 'Viel Hund auf wenig Raum' – liebt Nähe und gemeinsame Entspannung.",
            typicalBodyLanguageQuirks = "Typische Kringelrute auf dem Rücken. Mimik durch Gesichtsspiegel oft missinterpretiert; neigt bei Hitze zu angestrengtem Hecheln.",
            typicalVocalizations = "Grunz-, Schnauf- und Schnarchlaute bedingt durch die Brachyzephalie (kurze Schnauze).",
            healthPredispositions = listOf("Brachyzephales Atemwegssyndrom (BOAS)", "Überhitzungsgefahr im Sommer", "Hornhautentzündungen der Augen"),
            exerciseNeedsGerman = "Gemütlich: Mehrere ruhige Spaziergänge am Tag; bei über 23°C Hitze schonen und Schatten suchen.",
            groomingNeedsGerman = "Haart stark; Nasenfalten täglich vorsichtig trocken und sauber wischen.",
            wikipediaTitle = "Mops",
            aliases = listOf("Pug")
        ),
        BreedInfo(
            id = "franz_bulldogge",
            species = PetSpecies.DOG,
            nameGerman = "Französische Bulldogge",
            originCountry = "Frankreich",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Verspielt", "Anhänglich", "Charmant", "Dickköpfig", "Gemütlich"),
            energyLevel = 2,
            sheddingLevel = 2,
            temperamentDescription = "Geselliger, menschenbezogener Begleiter mit eigener Meinung, der enge Bindung sucht und gerne zum Lachen bringt.",
            typicalBodyLanguageQuirks = "Fledermausohren immer aufgerichtet. Wegen kurzer Stummelrute ist die Ruten-Kommunikation mit Artgenossen eingeschränkt.",
            typicalVocalizations = "Schnarch- und Grunzgeräusche; bellt selten, 'redet' aber manchmal melodisch.",
            healthPredispositions = listOf("Atemnot (BOAS)", "Bandscheibenvorfälle (Keilwirbel)", "Hautfalten-Infektionen"),
            exerciseNeedsGerman = "Mäßig: Entspannte Runden, im Sommer unbedingt vor Hitze schützen.",
            groomingNeedsGerman = "Falten um Nase und Augen täglich trocken halten; weiches Kurzhaar gelegentlich striegeln.",
            wikipediaTitle = "Französische_Bulldogge",
            aliases = listOf("Frenchie", "Bully", "Bulldogge")
        ),
        BreedInfo(
            id = "dackel",
            species = PetSpecies.DOG,
            nameGerman = "Dackel (Teckel)",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 4: Dachshunde",
            characterTraits = listOf("Mutig", "Eigenständig", "Jagdfreudig", "Treu", "Willensstark"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Kleiner Hund mit enormem Mut. Für die selbstständige Baujagd auf Dachs und Fuchs gezüchtet – hat daher immer einen eigenen Kopf.",
            typicalBodyLanguageQuirks = "Friert bei Fährtenkontakt ein, Rute kerzengerade in Verlängerung der Wirbelsäule.",
            typicalVocalizations = "Überraschend sonore, tiefe Stimme beim Anschlagen und Melden.",
            healthPredispositions = listOf("Dackellähme (Bandscheibenvorfall wegen langer Wirbelsäule)", "Übergewicht vermeiden"),
            exerciseNeedsGerman = "Mittel bis hoch: Liebt Fährten- und Schnüffelarbeit; Treppensteigen und hohe Sprünge vom Sofa meiden.",
            groomingNeedsGerman = "Je nach Haartyp (Kurz-, Rau-, Langhaar). Rauhaardackel 2- bis 3-mal jährlich trimmen.",
            wikipediaTitle = "Dackel",
            aliases = listOf("Teckel", "Dachshund")
        ),
        BreedInfo(
            id = "beagle",
            species = PetSpecies.DOG,
            nameGerman = "Beagle",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 6: Laufhunde",
            characterTraits = listOf("Sanftmütig", "Fröhlich", "Stur", "Sehr verfressen", "Gesellig"),
            energyLevel = 4,
            sheddingLevel = 3,
            temperamentDescription = "Ausgesprochen freundlicher Meutehund mit unerschöpflichem Finderwillen für Gerüche und Futter. Verträgt sich hervorragend mit anderen Hunden.",
            typicalBodyLanguageQuirks = "Nase permanent am Boden 'angeklebt'; schaltet in der Fährte akustisch auf Durchzug.",
            typicalVocalizations = "Das berühmte 'Beagle-Geläut' (tiefer, melodiöser Spurlaut beim Aufspüren von Wild).",
            healthPredispositions = listOf("Neigung zu Fettleibigkeit", "Schlappohrenentzündungen", "Bandscheibenprobleme"),
            exerciseNeedsGerman = "Sehr hoch: Lange Wanderungen, Fährtenspiele und Mantrailing lasten seinen Spürsinn optimal aus.",
            groomingNeedsGerman = "Kurzes, wetterfestes Fell wöchentlich bürsten; Schlappohren regelmäßig auf Belüftung prüfen.",
            wikipediaTitle = "Beagle_(Hunderasse)"
        ),
        BreedInfo(
            id = "australian_shepherd",
            species = PetSpecies.DOG,
            nameGerman = "Australian Shepherd",
            originCountry = "USA",
            category = "FCI-Gruppe 1: Hütehunde",
            characterTraits = listOf("Hochintelligent", "Aktiv", "Sensibel", "Hütetrieb", "Arbeitsfreudig"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Arbeitshund par excellence mit enormer Auffassungsgabe. Braucht klare, ruhige Führung und gezielte Ruheübungen, um nicht zu überdrehen.",
            typicalBodyLanguageQuirks = "Geducktes Fixieren und Einkreisen; versucht bei Unterforderung Autos, Fahrräder oder Kinder zu 'hüten'.",
            typicalVocalizations = "Bellt bei Überregung schnell und hoch; kommentiert gern Vorgänge.",
            healthPredispositions = listOf("MDR1-Gendefekt (Medikamenten-Unverträglichkeit)", "Hüftdysplasie", "Augenerkrankungen (CEA)"),
            exerciseNeedsGerman = "Extrem hoch: Agility, Obedience, Dog Dance oder Nasenarbeit plus konsequente Ruhephasen.",
            groomingNeedsGerman = "Dichtes Fell mit Unterwolle regelmäßig kämmen, besonders hinter den Ohren und Hosen.",
            wikipediaTitle = "Australian_Shepherd",
            aliases = listOf("Aussie")
        ),
        BreedInfo(
            id = "border_collie",
            species = PetSpecies.DOG,
            nameGerman = "Border Collie",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 1: Hütehunde",
            characterTraits = listOf("Extrem lernfähig", "Feinfühlig", "Fokussiert", "Arbeitsbesessen", "Schnell"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Gilt als die intelligenteste Hunderasse der Welt. Verknüpft Signale in Sekunden und verlangt anspruchsvolle Aufgaben.",
            typicalBodyLanguageQuirks = "Der 'Eye'-Blick: Duckt sich tief ab und bannt Objekte mit stechendem, ununterbrochenem Blick.",
            typicalVocalizations = "Reagiert fein auf Pfiffe und Flüsterkommandos; meldet Veränderungen im Revier blitzschnell.",
            healthPredispositions = listOf("MDR1-Defekt", "Epilepsie", "Border Collie Collapse (BCC)"),
            exerciseNeedsGerman = "Extrem hoch: Braucht geistige Höchstleistungen, aber vor allem das Erlernen von Entspannung.",
            groomingNeedsGerman = "Zweimal wöchentlich gründlich kämmen, im Fellwechsel täglich.",
            wikipediaTitle = "Border_Collie"
        ),
        BreedInfo(
            id = "berner_sennenhund",
            species = PetSpecies.DOG,
            nameGerman = "Berner Sennenhund",
            originCountry = "Schweiz",
            category = "FCI-Gruppe 2: Schweizer Sennenhunde",
            characterTraits = listOf("Gutmütig", "Treu", "Gelassen", "Wachsam", "Anhänglich"),
            energyLevel = 2,
            sheddingLevel = 5,
            temperamentDescription = "Ein sanftmütiger Riese mit dreifarbigem Pelz. Ruht in sich selbst, liebt seine Familie innig und bleibt in Trubel gelassen.",
            typicalBodyLanguageQuirks = "Lehnt sich gerne mit vollem Gewicht vertrauensvoll an die Beine seines Menschen ('Berner-Anlehnen').",
            typicalVocalizations = "Tiefe, ruhige Stimme; bellt nur, wenn wirklicher Anlass zur Wachsamkeit besteht.",
            healthPredispositions = listOf("Gelenkdysplasie (HD/ED)", "Histiozytäres Sarkom (Krebstumore)", "Hitzeempfindlichkeit"),
            exerciseNeedsGerman = "Mäßig: Gemütliche Spaziergänge, liebt Schnee und Kälte; im Sommer kühl lagern.",
            groomingNeedsGerman = "Langes, dickes Fell mehrmals wöchentlich bürsten, haart im Fellwechsel sehr stark.",
            wikipediaTitle = "Berner_Sennenhund",
            aliases = listOf("Berner")
        ),
        BreedInfo(
            id = "boxer",
            species = PetSpecies.DOG,
            nameGerman = "Deutscher Boxer",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 2: Molosser",
            characterTraits = listOf("Verspielt", "Temperamentvoll", "Treu", "Nervenstark", "Freundlich"),
            energyLevel = 4,
            sheddingLevel = 2,
            temperamentDescription = "Der ewige Clown unter den Gebrauchshunden: bleibt bis ins hohe Alter verspielt, mutig und extrem anhänglich.",
            typicalBodyLanguageQuirks = "Nutzt die Vorderpfoten wie Boxhandschuhe beim Spiel; wackelt bei Begrüßung mit dem ganzen Körper.",
            typicalVocalizations = "Typisches Schnauben und leises Brubbeln bei Freude.",
            healthPredispositions = listOf("Herzerkrankungen (Aortenstenose)", "Magendrehung", "Tumoranfälligkeit", "Spondylose"),
            exerciseNeedsGerman = "Hoch: Liebt sportliche Spiele, Toben und Fährten; nach Mahlzeiten zwingend Ruhe einhalten.",
            groomingNeedsGerman = "Sehr pflegeleichtes kurzes Fell; Lefzen und Augenpartie gelegentlich säubern.",
            wikipediaTitle = "Deutscher_Boxer"
        ),
        BreedInfo(
            id = "rottweiler",
            species = PetSpecies.DOG,
            nameGerman = "Rottweiler",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 2: Molosser",
            characterTraits = listOf("Nervenstark", "Unerschrocken", "Anhänglich", "Gehorsam", "Friedlich"),
            energyLevel = 4,
            sheddingLevel = 3,
            temperamentDescription = "Selbstbewusster, ausgeglichener Dienst- und Familienhund mit hoher Reizschwelle und bedingungsloser Loyalität.",
            typicalBodyLanguageQuirks = "Gibt bei Zufriedenheit und Kraulen ein tiefes 'Rottweiler-Brummen' von sich, das nicht mit Knurren zu verwechseln ist.",
            typicalVocalizations = "Sehr ruhige Melder; bellen nur gezielt und warnend.",
            healthPredispositions = listOf("HD/ED", "Kreuzbandrisse", "Herzmuskelerkrankungen"),
            exerciseNeedsGerman = "Hoch: Kraftvolle Spaziergänge, Suchspiele und klare, freundliche Führung.",
            groomingNeedsGerman = "Pflegeleichtes Stockhaar, wöchentlich ausbürsten.",
            wikipediaTitle = "Rottweiler",
            aliases = listOf("Rotti")
        ),
        BreedInfo(
            id = "dobermann",
            species = PetSpecies.DOG,
            nameGerman = "Dobermann",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 2: Pinscher und Schnauzer",
            characterTraits = listOf("Elegant", "Aufmerksam", "Feinfühlig", "Blitzschnell", "Treu"),
            energyLevel = 5,
            sheddingLevel = 2,
            temperamentDescription = "Hocheleganter, sensibler Athlet mit starkem Beschützerinstinkt. Braucht viel Nähe und eine verlässliche Hand.",
            typicalBodyLanguageQuirks = "Extrem stolze, aufrechte Haltung; reagiert auf kleinste Geräusche mit blitzschnellem Ausrichten.",
            typicalVocalizations = "Prägnantes Meldebellen; fiept manchmal vor gespannter Erwartung.",
            healthPredispositions = listOf("DCM (Dilatative Kardiomyopathie)", "Wobbler-Syndrom (Halswirbelsäule)", "Von-Willebrand-Krankheit"),
            exerciseNeedsGerman = "Sehr hoch: Braucht tägliches ausgiebiges Laufen und Gehirntraining.",
            groomingNeedsGerman = "Glattes, glänzendes Fell ohne Unterwolle; friert im Winter leicht, Mantel empfohlen.",
            wikipediaTitle = "Dobermann"
        ),
        BreedInfo(
            id = "yorkshire_terrier",
            species = PetSpecies.DOG,
            nameGerman = "Yorkshire Terrier",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 3: Zwergterrier",
            characterTraits = listOf("Furchtlos", "Lebhaft", "Anhänglich", "Klug", "Wachsam"),
            energyLevel = 3,
            sheddingLevel = 1,
            temperamentDescription = "Trotz zarter Größe ein waschechter Terrier: mutig, aufgeweckt und immer bereit, seine Familie anzukündigen.",
            typicalBodyLanguageQuirks = "Trippelt federnd und trägt den Kopf hoch erhoben; zeigt großes Selbstvertrauen gegenüber großen Hunden.",
            typicalVocalizations = "Helle, durchdringende Stimme beim Melden von Besuchern.",
            healthPredispositions = listOf("Zahnsteinbildung", "Trachealkollaps", "Patellaluxation"),
            exerciseNeedsGerman = "Mäßig bis mittel: Liebt Gassigehen und kleine Tricks; kein reiner Schoßhund!",
            groomingNeedsGerman = "Haart kaum, aber langes feines Haar muss täglich gekämmt und regelmäßig gekürzt werden.",
            wikipediaTitle = "Yorkshire-Terrier",
            aliases = listOf("Yorkie")
        ),
        BreedInfo(
            id = "malteser",
            species = PetSpecies.DOG,
            nameGerman = "Malteser",
            originCountry = "Mittelmeerraum",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Sanft", "Verspielt", "Anhänglich", "Gelehrig", "Fröhlich"),
            energyLevel = 3,
            sheddingLevel = 1,
            temperamentDescription = "Schneeweißer, friedlicher Begleithund mit charmantem Gemüt. Passt sich dem Alltag seiner Bezugsperson perfekt an.",
            typicalBodyLanguageQuirks = "Suchte oft direkten Blickkontakt mit weichen Augen; hüpft vor Freude gerne auf zwei Beinen.",
            typicalVocalizations = "Eher leise; meldet Fremdes kurz, beruhigt sich aber rasch wieder.",
            healthPredispositions = listOf("Tränenkanal-Verstopfung (rötliche Tränenspuren)", "Patellaluxation", "Herzklappenfehler im Alter"),
            exerciseNeedsGerman = "Mittel: Ausgedehnte Spaziergänge und Suchspiele machen ihm großen Spaß.",
            groomingNeedsGerman = "Besitzt keine Unterwolle (haart fast nicht), braucht aber tägliches Kämmen gegen Verfilzungen.",
            wikipediaTitle = "Malteser_(Hunderasse)"
        ),
        BreedInfo(
            id = "havaneser",
            species = PetSpecies.DOG,
            nameGerman = "Havaneser",
            originCountry = "Kuba / Mittelmeerraum",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Sonnig", "Verspielt", "Kinderlieb", "Aufgeschlossen", "Anpassungsfähig"),
            energyLevel = 3,
            sheddingLevel = 1,
            temperamentDescription = "Ein sonniges Gemüt auf vier Pfoten: unkompliziert, fröhlich und für Familien mit Kindern wie geschaffen.",
            typicalBodyLanguageQuirks = "Schwanz liegt locker über dem Rücken gerollt; läuft mit federndem Gang.",
            typicalVocalizations = "Wenig bellfreudig; macht sich eher mit lustigen Lauten bemerkbar.",
            healthPredispositions = listOf("Patellaluxation", "Augen-Katarakt"),
            exerciseNeedsGerman = "Mittel: Tollt gerne im Garten und liebt Spaziergänge bei jedem Wetter.",
            groomingNeedsGerman = "Wuscheliges, langes Fell regelmäßig bürsten; verliert kaum Haare in der Wohnung.",
            wikipediaTitle = "Havaneser"
        ),
        BreedInfo(
            id = "pudel",
            species = PetSpecies.DOG,
            nameGerman = "Pudel",
            originCountry = "Frankreich / Deutschland",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Sehr intelligent", "Sportlich", "Feinfühlig", "Verspielt", "Lernfreudig"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Hochsensibler, sportlicher Hund mit phänomenaler Auffassungsgabe. Haart nicht und ist für Allergiker oft gut verträglich.",
            typicalBodyLanguageQuirks = "Federnder, fast tänzerischer Schritt; reagiert feinstfühlig auf Stimmlage und Körperspannung.",
            typicalVocalizations = "Aufmerksam, meldet Fremde zuverlässig an.",
            healthPredispositions = listOf("Augenerkrankungen (PRA)", "Kniescheibenluxation", "Magendrehung (Großpudel)"),
            exerciseNeedsGerman = "Hoch: Liebt Kopfarbeit, Agility, Apportieren und Nasenspiele.",
            groomingNeedsGerman = "Haart nicht! Muss regelmäßig gebürstet und alle 6-8 Wochen geschoren werden.",
            wikipediaTitle = "Pudel",
            aliases = listOf("Königspudel", "Zwergpudel", "Großpudel", "Kleinpudel", "Miniature Poodle", "Standard Poodle", "Toy Poodle")
        ),
        BreedInfo(
            id = "cockapoo",
            species = PetSpecies.DOG,
            nameGerman = "Cockapoo",
            originCountry = "USA / Großbritannien",
            category = "Designerdog (Cocker Spaniel x Pudel)",
            characterTraits = listOf("Freundlich", "Aufmerksam", "Verspielt", "Anhänglich", "Lernfreudig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Offener, fröhlicher Familienhund, der die Lernfreude des Pudels mit der Gemütlichkeit des Spaniels verbindet.",
            typicalBodyLanguageQuirks = "Lange Schlappohren verdecken Ohrspannung; achte auf Augen und Rute.",
            typicalVocalizations = "Meldet Besucher kurz, ansonsten gemäßigt gesprächig.",
            healthPredispositions = listOf("Ohrenentzündungen", "Patellaluxation", "Augenprobleme"),
            exerciseNeedsGerman = "Mittel bis hoch: Tägliche Runden und kleine Denksportaufgaben.",
            groomingNeedsGerman = "Lockiges Fell regelmäßig kämmen und scheren; Ohren trocken halten.",
            wikipediaTitle = "Cockapoo"
        ),
        BreedInfo(
            id = "cocker_spaniel",
            species = PetSpecies.DOG,
            nameGerman = "Cocker Spaniel",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 8: Stöberhunde",
            characterTraits = listOf("Fröhlich", "Anhänglich", "Sanftmütig", "Lebhaft", "Apportierfreudig"),
            energyLevel = 4,
            sheddingLevel = 3,
            temperamentDescription = "Fröhlicher, bewegungsfreudiger Jagdhund mit unermüdlichem Rutenspiel ('cockernd') und großem Familiensinn.",
            typicalBodyLanguageQuirks = "Fast pausenloses, tiefes Rutenschlagen bei Freude; lange Behänge dämpfen Ohrsignale.",
            typicalVocalizations = "Stöberlaut beim Fährtenlesen; sanftes Winseln bei starker Zuneigung.",
            healthPredispositions = listOf("Chronische Otitis externa (Schlappohren)", "Progressive Retinaatrophie (PRA)", "Kardiomyopathie"),
            exerciseNeedsGerman = "Hoch: Tägliche ausgiebige Spaziergänge, Schnüffelspiele und Schwimmen.",
            groomingNeedsGerman = "Seidiges Fell täglich kämmen und Ohren regelmäßig reinigen und belüften.",
            wikipediaTitle = "English_Cocker_Spaniel",
            aliases = listOf("English Cocker Spaniel", "Englischer Cocker Spaniel", "Cocker", "Spaniel")
        ),
        BreedInfo(
            id = "jack_russell",
            species = PetSpecies.DOG,
            nameGerman = "Jack Russell Terrier",
            originCountry = "Großbritannien / Australien",
            category = "FCI-Gruppe 3: Niederläufige Terrier",
            characterTraits = listOf("Furchtlos", "Lebhaft", "Beharrlich", "Schnell", "Aufgeweckt"),
            energyLevel = 5,
            sheddingLevel = 3,
            temperamentDescription = "Bündel aus reiner Energie, Mut und Schläue. Braucht konsequente Erziehung und viel Bewegung.",
            typicalBodyLanguageQuirks = "Springt senkrecht aus dem Stand wie ein Gummiball vor Freude; Rute steht kerzengerade.",
            typicalVocalizations = "Helles, temperamentvolles Bellen bei Beutespielen oder Erregung.",
            healthPredispositions = listOf("Patellaluxation", "Taubheit bei vorwiegend weißem Fell", "Ataxie"),
            exerciseNeedsGerman = "Sehr hoch: Toben, Ballspiele, Suchaufgaben und strukturierte Ruhepausen.",
            groomingNeedsGerman = "Glatthaar haart ganzjährig; Rauhaar regelmäßig mit Trimmmesser enthaaren.",
            wikipediaTitle = "Jack_Russell_Terrier",
            aliases = listOf("JRT")
        ),
        BreedInfo(
            id = "shiba_inu",
            species = PetSpecies.DOG,
            nameGerman = "Shiba Inu",
            originCountry = "Japan",
            category = "FCI-Gruppe 5: Spitze und Hunde vom Urtyp",
            characterTraits = listOf("Eigenständig", "Stolz", "Reinlich", "Treu", "Katzenhaft"),
            energyLevel = 3,
            sheddingLevel = 4,
            temperamentDescription = "Alte japanische Rasse mit stolzem, fast katzenartigem Wesen. Sehr reinlich, reserviert gegenüber Fremden, aber tief loyal zur Familie.",
            typicalBodyLanguageQuirks = "Aufrecht getragene Kringelrute; meidet schmutzigen Boden und Regenpfützen oft instinktiv.",
            typicalVocalizations = "Der legendäre 'Shiba Scream' (hohes, markerschütterndes Schreien bei Protest oder Angst).",
            healthPredispositions = listOf("Patellaluxation", "Allergien / Atopische Dermatitis", "Glaukom"),
            exerciseNeedsGerman = "Mittel bis hoch: Selbstbestimmte Erkundungsrunden mit hohem Jagdtrieb.",
            groomingNeedsGerman = "Sehr dichtes Plüschfell; im Fellwechsel fallen dicke Wollbüschel aus.",
            wikipediaTitle = "Shiba_(Hunderasse)",
            aliases = listOf("Shiba")
        ),
        BreedInfo(
            id = "siberian_husky",
            species = PetSpecies.DOG,
            nameGerman = "Siberian Husky",
            originCountry = "Sibirien / USA",
            category = "FCI-Gruppe 5: Nordische Schlittenhunde",
            characterTraits = listOf("Ausdauernd", "Freiheitsliebend", "Freundlich", "Rudeltier", "Jagdfreudig"),
            energyLevel = 5,
            sheddingLevel = 5,
            temperamentDescription = "Geborener Schlittenhund mit unbändigem Vorwärtsdrang. Kennt keinen Schutztrieb, liebt Menschen und braucht ein aktives Rudel.",
            typicalBodyLanguageQuirks = "Typisches Heulen im Chor; liegt im Winter gerne draußen im tiefsten Schnee.",
            typicalVocalizations = "Heult melodisch wie ein Wolf, bellt hingegen fast nie.",
            healthPredispositions = listOf("Zink-reaktive Dermatose", "Katarakt / PRA", "Hüftdysplasie"),
            exerciseNeedsGerman = "Extrem hoch: Zugsport (Bikejöring, Schlitten) oder viele Kilometer tägliches Laufen.",
            groomingNeedsGerman = "Im Frühjahr explosionsartiger Fellwechsel; erfordert tägliches Auskämmen.",
            wikipediaTitle = "Siberian_Husky",
            aliases = listOf("Husky")
        ),
        BreedInfo(
            id = "dalmatiner",
            species = PetSpecies.DOG,
            nameGerman = "Dalmatiner",
            originCountry = "Kroatien",
            category = "FCI-Gruppe 6: Laufhunde",
            characterTraits = listOf("Ausdauernd", "Lebhaft", "Sensibel", "Freundlich", "Elegant"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Ehemaliger Kutschenbegleithund mit eleganter Tupfenzeichnung und gewaltiger Kondition. Feinfühlig und anhänglich.",
            typicalBodyLanguageQuirks = "Das 'Dalmatiner-Grinsen': Zieht bei Begrüßung die Lefzen hoch und zeigt alle Zähne als reine Unterwerfungs-Freude.",
            typicalVocalizations = "Angenehm leise im Haus, meldet draußen selten.",
            healthPredispositions = listOf("Harnsäure-Stoffwechselstörung (Neigung zu Blasensteinen/Uratsteinen)", "Angeborene Taubheit"),
            exerciseNeedsGerman = "Extrem hoch: Begleitet mit Freude Jogger, Reiter und Fahrradfahrer.",
            groomingNeedsGerman = "Kurze weiße Borstenhaare bohren sich in Polster; purinarme Ernährung einhalten!",
            wikipediaTitle = "Dalmatiner"
        ),
        BreedInfo(
            id = "rhodesian_ridgeback",
            species = PetSpecies.DOG,
            nameGerman = "Rhodesian Ridgeback",
            originCountry = "Simbabwe / Südafrika",
            category = "FCI-Gruppe 6: Laufhunde",
            characterTraits = listOf("Würdevoll", "Mutig", "Sensibel", "Treu", "Distanzierter Beobachter"),
            energyLevel = 4,
            sheddingLevel = 3,
            temperamentDescription = "Ursprünglich für die Löwenjagd gezüchteter, stolzer Athlet. Spätreif (erst mit 3 Jahren erwachsen), loyal und sanft im Haus.",
            typicalBodyLanguageQuirks = "Der charakteristische 'Ridge' (Haarkamm auf dem Rücken entgegen der Wuchsrichtung); beobachtet Fremde zurückhaltend.",
            typicalVocalizations = "Bellt fast nie grundlos; gilt als sehr stiller Wächter.",
            healthPredispositions = listOf("Dermoid Sinus (Hautgang am Rücken)", "Schilddrüsenunterfunktion", "HD/ED"),
            exerciseNeedsGerman = "Sehr hoch: Ausdauernde Sprints und lange Touren; verträgt keine Kälte und Regen.",
            groomingNeedsGerman = "Kurzes, glänzendes Fell; regelmäßig striegeln.",
            wikipediaTitle = "Rhodesian_Ridgeback",
            aliases = listOf("Ridgeback")
        ),
        BreedInfo(
            id = "mischling_hund",
            species = PetSpecies.DOG,
            nameGerman = "Mischling (Hund)",
            originCountry = "Weltweit",
            category = "Individuelle Kreuzung",
            characterTraits = listOf("Einzigartig", "Anpassungsfähig", "Individuell", "Robust", "Treuer Begleiter"),
            energyLevel = 3,
            sheddingLevel = 3,
            temperamentDescription = "Kombiniert das Beste verschiedener Rassen und besticht durch unverwechselbare Persönlichkeit.",
            typicalBodyLanguageQuirks = "Körpersprache spiegelt die dominanten Vorfahren wider; Ohren- und Rutenstellung genau beobachten.",
            typicalVocalizations = "Individuell je nach Temperament und Genetik.",
            healthPredispositions = listOf("Allgemeine Vorsorge: Zähne, Gelenke und Gewicht im Blick behalten"),
            exerciseNeedsGerman = "Individuell abgestimmt auf Körperbau und Alter des Hundes.",
            groomingNeedsGerman = "Abgestimmt auf die Fellstruktur (Draht-, Kurz- oder Langhaar).",
            wikipediaTitle = "Mischling",
            aliases = listOf("Mischlingshund", "Senfhund", "Promenadenmischung")
        ),

        // ==========================================
        // KATZEN
        // ==========================================
        BreedInfo(
            id = "europaeisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Europäisch Kurzhaar",
            originCountry = "Europa",
            category = "Kurzhaarkatze",
            characterTraits = listOf("Robust", "Neugierig", "Anhänglich", "Selbstständig", "Spielfreudig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Die klassische europäische Hauskatze: widerstandsfähig, schlau und ihren Menschen treu verbunden.",
            typicalBodyLanguageQuirks = "Begrüßt vertraute Menschen mit steil aufgerichtetem Schwanz und leicht gebogener Spitze ('Fragezeichen').",
            typicalVocalizations = "Vielfältige Lautsprache – vom Gurren bis zum aufgeregten Schnattern am Fenster bei Vögeln.",
            healthPredispositions = listOf("Sehr robuste Gesundheit; im Alter auf Nierenwerte und Zähne achten"),
            exerciseNeedsGerman = "Freigänger bewegen sich viel; Wohnungskatzen brauchen tägliche Kletter- und Jagdspiele.",
            groomingNeedsGerman = "Pflegeleicht; wöchentliches Bürsten stärkt die Bindung und mindert Haarballen.",
            wikipediaTitle = "Europäisch_Kurzhaar",
            aliases = listOf("EKH", "Hauskatze", "Europäische Hauskatze", "Domestic Shorthair")
        ),
        BreedInfo(
            id = "britisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Britisch Kurzhaar",
            originCountry = "Großbritannien",
            category = "Kurzhaarkatze",
            characterTraits = listOf("Ruhig", "Gelassen", "Gemütlich", "Familienfreundlich", "Ausgeglichen"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Der 'Teddybär' unter den Katzen: rundliches Gesicht, plüschiges Fell und die Ruhe selbst. Schätzt Gesellschaft ohne aufdringlich zu sein.",
            typicalBodyLanguageQuirks = "Liegt oft entspannt wie ein Brotlaib mit eingeklappten Pfoten da; zieht sich bei Trubel gelassen zurück.",
            typicalVocalizations = "Erstaunlich zartes, leises Stimmchen im Vergleich zum kräftigen Körper.",
            healthPredispositions = listOf("Hypertrophe Kardiomyopathie (HCM)", "Polyzystische Nierenerkrankung (PKD)", "Übergewicht"),
            exerciseNeedsGerman = "Eher ruhig: Lässt sich mit Federangeln und Futterbällen gut zu Bewegung motivieren.",
            groomingNeedsGerman = "Dichtes 'Crisp'-Fell mit viel Unterwolle; im Fellwechsel zweimal wöchentlich bürsten.",
            wikipediaTitle = "Britisch_Kurzhaar",
            aliases = listOf("BKH", "British Shorthair")
        ),
        BreedInfo(
            id = "maine_coon",
            species = PetSpecies.CAT,
            nameGerman = "Maine Coon",
            originCountry = "USA",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Sanftmütig", "Gesellig", "Wasserliebend", "Verspielt", "Riesig"),
            energyLevel = 3,
            sheddingLevel = 4,
            temperamentDescription = "Die 'sanften Riesen' unter den Katzen: kann über 1 Meter lang werden, apportiert gerne Bällchen und begleitet Menschen auf Schritt und Tritt.",
            typicalBodyLanguageQuirks = "Patscht vor dem Trinken mit der Pfote ins Wasser; schläft oft rücklings ausgestreckt.",
            typicalVocalizations = "Berühmt für hohes, gurrendes Trillern ('Brrrup?') statt normalem Miauen.",
            healthPredispositions = listOf("HCM (Herzwandverdickung)", "Hüftdysplasie", "Spinale Muskelatrophie (SMA)"),
            exerciseNeedsGerman = "Hoch: Benötigt XXL-Kratzbäume und stabile Klettermöglichkeiten.",
            groomingNeedsGerman = "Dichtes, wasserabweisendes Halblanghaarfell; zweimal wöchentlich kämmen.",
            wikipediaTitle = "Maine-Coon-Katze",
            aliases = listOf("Coonie", "Maine Coon")
        ),
        BreedInfo(
            id = "ragdoll",
            species = PetSpecies.CAT,
            nameGerman = "Ragdoll",
            originCountry = "USA",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Tiefenentspannt", "Sanft", "Anschmiegsam", "Vertrauensvoll", "Menschenbezogen"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Ihren Namen verdankt sie der Eigenschaft, sich beim Hochheben wie eine Stoffpuppe ('Ragdoll') völlig schlaff und entspannt hängen zu lassen.",
            typicalBodyLanguageQuirks = "Folgt Menschen wie ein Hündchen; schließt im Schlaf die Augen fast augenblicklich.",
            typicalVocalizations = "Sehr sanftes, leises Stimmchen.",
            healthPredispositions = listOf("HCM (Herzmuskel)", "Nierenerkrankungen"),
            exerciseNeedsGerman = "Mäßig: Perfekt für reine Wohnungshaltung mit Kuscheleinheiten.",
            groomingNeedsGerman = "Seidiges Fell ohne dichte Unterwolle, neigt kaum zu Knoten.",
            wikipediaTitle = "Ragdoll-Katze"
        ),
        BreedInfo(
            id = "bengal",
            species = PetSpecies.CAT,
            nameGerman = "Bengalkatze",
            originCountry = "USA",
            category = "Hybridrasse (Asiatische Leopardkatze x Hauskatze)",
            characterTraits = listOf("Hochenergetisch", "Kletterbegeistert", "Neugierig", "Wasserliebend", "Mitteilsam"),
            energyLevel = 5,
            sheddingLevel = 1,
            temperamentDescription = "Wildkatzen-Look mit leopardartiger Rosettenzeichnung: extrem intelligent, sprunggewaltig und ständig auf Achse.",
            typicalBodyLanguageQuirks = "Klettert mühelos auf Türen und Schrankwände; springt oft freiwillig mit in die Dusche oder Badewanne.",
            typicalVocalizations = "Sehr laute, fordernde Rufe und gurrende Kehllaute.",
            healthPredispositions = listOf("Progressive Retinaatrophie (PRA-b)", "Pyruvatkinasemangel (PK-def)", "HCM"),
            exerciseNeedsGerman = "Extrem hoch: Braucht Deckenkratzbäume, Laufräder und geistige Beschäftigung.",
            groomingNeedsGerman = "Kurzes, seidiges Fell mit 'Glitter-Effekt', verliert kaum Haare.",
            wikipediaTitle = "Bengal_(Katzenrasse)",
            aliases = listOf("Bengale")
        ),
        BreedInfo(
            id = "siam",
            species = PetSpecies.CAT,
            nameGerman = "Siamkatze",
            originCountry = "Thailand",
            category = "Orientalische Kurzhaarkatze",
            characterTraits = listOf("Extrem gesprächig", "Klug", "Anhänglich", "Sensibel", "Kontaktfreudig"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Die 'Philosophin' unter den Katzen: führt ausführliche Zwiegespräche mit ihren Menschen und verlangt enge Zuwendung.",
            typicalBodyLanguageQuirks = "Sehr schlanker, muskulöser Körper; schläft am liebsten direkt unter der Bettdecke.",
            typicalVocalizations = "Unverwechselbare, laute, rauchige Stimme – kommentiert den gesamten Tagesablauf.",
            healthPredispositions = listOf("Zahnfleischentzündungen", "Schielen (Strabismus)", "Gastrointestinale Empfindlichkeit"),
            exerciseNeedsGerman = "Hoch: Braucht zwingend Artgenossen und viel Ansprache.",
            groomingNeedsGerman = "Sehr kurzes Fell ohne Unterwolle, äußerst pflegeleicht.",
            wikipediaTitle = "Siamkatze"
        ),
        BreedInfo(
            id = "perser",
            species = PetSpecies.CAT,
            nameGerman = "Perserkatze",
            originCountry = "Iran / Großbritannien",
            category = "Langhaarkatze",
            characterTraits = listOf("Ruhig", "Gelassen", "Edel", "Freundlich", "Gemächlich"),
            energyLevel = 1,
            sheddingLevel = 5,
            temperamentDescription = "Majestätische Schönheit mit ruhigem Wesen. Liebt Gemütlichkeit, schätzt geregelte Tagesabläufe und vermeidet Hektik.",
            typicalBodyLanguageQuirks = "Bewegt sich bedächtig und elegant; springt selten auf hohe Schränke.",
            typicalVocalizations = "Sehr selten und leise.",
            healthPredispositions = listOf("PKD (Nierenzysten)", "Atemprobleme bei extrem kurzer Schnauze", "Verstopfte Tränennasengänge"),
            exerciseNeedsGerman = "Gering: Entspannte Spieleinheiten auf dem Teppich.",
            groomingNeedsGerman = "Sehr anspruchsvoll: Tägliches Kämmen des langen Pelzes Pflicht, sonst droht Filz.",
            wikipediaTitle = "Perserkatze"
        ),
        BreedInfo(
            id = "norwegische_waldkatze",
            species = PetSpecies.CAT,
            nameGerman = "Norwegische Waldkatze",
            originCountry = "Norwegen",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Klettertalent", "Sanft", "Gesellig", "Robust", "Verspielt"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Urwüchsige nordische Schönheit mit wasserabweisendem Doppelfell und 'Schneeschuhen' zwischen den Zehen. Klettert sogar kopfüber abwärts.",
            typicalBodyLanguageQuirks = "Luchspinsel an den Ohren und buschiger Kragen; klettert meisterhaft an Baumstämmen.",
            typicalVocalizations = "Leises Gurren und Zwitschern.",
            healthPredispositions = listOf("GSD IV (Glykogenspeicherkrankheit)", "HCM", "Gelenkprobleme"),
            exerciseNeedsGerman = "Hoch: Liebt gesicherten Balkon, Garten und Klettermöglichkeiten.",
            groomingNeedsGerman = "Halblanghaariges Fell zweimal pro Woche kämmen, im Frühjahr intensiv enthaaren.",
            wikipediaTitle = "Norwegische_Waldkatze"
        ),
        BreedInfo(
            id = "russisch_blau",
            species = PetSpecies.CAT,
            nameGerman = "Russisch Blau",
            originCountry = "Russland",
            category = "Kurzhaarkatze",
            characterTraits = listOf("Sanft", "Ruhig", "Intelligent", "Zurückhaltend", "Treu"),
            energyLevel = 2,
            sheddingLevel = 1,
            temperamentDescription = "Silbrig schimmerndes blaues Fell und smaragdgrüne Augen. Extrem sanft, schätzt Ruhe und bindet sich tief an ihre Lieblingsmenschen.",
            typicalBodyLanguageQuirks = "Tritt leise wie auf Samtpfoten; Fremden gegenüber vorsichtig und beobachtend.",
            typicalVocalizations = "Sehr feines, zartes Miau.",
            healthPredispositions = listOf("Sehr robuste Naturrasse mit wenigen rassetypischen Erbkrankheiten"),
            exerciseNeedsGerman = "Mäßig: Mag Denkspiele, Apportieren kleiner Bälle und ruhige Routinen.",
            groomingNeedsGerman = "Einzigartiges Doppelfell mit silbrigen Spitzen; haart kaum, wöchentlich bürsten.",
            wikipediaTitle = "Russisch_Blau"
        ),
        BreedInfo(
            id = "heilige_birma",
            species = PetSpecies.CAT,
            nameGerman = "Heilige Birma",
            originCountry = "Frankreich / Myanmar",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Sanftmütig", "Anhänglich", "Friedlich", "Gesellig", "Liebevoll"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Goldene Mitte zwischen Perser und Siam: wunderschöne Point-Zeichnung mit saphirblauen Augen und schneeweißen Pfoten ('Handschuhe').",
            typicalBodyLanguageQuirks = "Sucht ständigen Augenkontakt und schmiegt den Kopf zärtlich an Kinn und Hände.",
            typicalVocalizations = "Sanftes, wohlklingendes Gurren.",
            healthPredispositions = listOf("HCM", "Neigung zu Nierensteinen"),
            exerciseNeedsGerman = "Mäßig: Schätzt ein harmonisches, ruhiges Zuhause.",
            groomingNeedsGerman = "Seidiges Fell ohne Unterwolle, neigt kaum zu Knoten; einmal wöchentlich bürsten.",
            wikipediaTitle = "Heilige_Birma",
            aliases = listOf("Birma")
        ),
        BreedInfo(
            id = "sphynx",
            species = PetSpecies.CAT,
            nameGerman = "Sphynx-Katze",
            originCountry = "Kanada",
            category = "Haarlose Katze",
            characterTraits = listOf("Extrem anhänglich", "Körperwärmebedürftig", "Verspielt", "Intelligent", "Extrovertiert"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Faszinierende 'Nacktkatze' mit samtweicher, warmer Haut. Sehr menschenbezogen – braucht viel Liebe und Schutz vor Kälte und Sonne.",
            typicalBodyLanguageQuirks = "Kuschelt sich bevorzugt direkt unter Pullover, Decken oder an den Hals von Menschen.",
            typicalVocalizations = "Meldet sich mit weichen Lauten und lautem, tiefem Schnurren.",
            healthPredispositions = listOf("Hautpflege erforderlich (Talgbildung)", "Kälte- und Sonnenbrand-Empfindlichkeit", "HCM"),
            exerciseNeedsGerman = "Mittel bis hoch: Aktive Wohnungskatze; niemals ungeschützt in die pralle Sonne lassen.",
            groomingNeedsGerman = "Da Haare fehlen, sammelt sich Talg auf der Haut; regelmäßig mit feuchtem Tuch pflegen.",
            wikipediaTitle = "Sphynx-Katze"
        ),
        BreedInfo(
            id = "mischling_katze",
            species = PetSpecies.CAT,
            nameGerman = "Mischling (Katze)",
            originCountry = "Weltweit",
            category = "Individuelle Hauskatze",
            characterTraits = listOf("Individuell", "Robust", "Neugierig", "Eigenständig", "Schlau"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Jede Hauskatze bringt ihre eigene bezaubernde Mischung aus Spieltrieb, Kuschelbedürfnis und Schläue mit.",
            typicalBodyLanguageQuirks = "Körpersprache aus Ohren-, Schwanz- und Schnurrverhalten liefert das klarste Stimmungsbild.",
            typicalVocalizations = "Vom stillen Beobachter bis zum temperamentvollen Plauderer alles möglich.",
            healthPredispositions = listOf("Allgemeine Vorsorge: Regelmäßige Zahn-, Nieren- und Gewichtskontrolle"),
            exerciseNeedsGerman = "Richtet sich nach Haltung (Freigang oder Wohnung) und Temperament.",
            groomingNeedsGerman = "Wöchentliches Bürsten, im Fellwechsel öfter.",
            wikipediaTitle = "Hauskatze",
            aliases = listOf("Hauskatze", "Mischlingskatze", "Glückskatze", "Tigerkatze")
        )
    )

    fun localize(breed: BreedInfo, isGerman: Boolean): BreedInfo =
        BreedDatabaseEnglishData.localize(breed, isGerman)

    fun searchBreeds(
        query: String,
        species: PetSpecies?,
        isGerman: Boolean = true
    ): List<BreedInfo> {
        val q = normalizeString(query)
        val filtered = if (q.isEmpty()) {
            if (species == null) breeds else breeds.filter { it.species == species }
        } else {
            breeds.filter { b ->
                val matchSpecies = species == null || b.species == species
                val nameNorm = normalizeString(b.nameGerman)
                val catNorm = normalizeString(b.category)
                val aliasNorms = b.aliases.map { normalizeString(it) }
                val traitsNorms = b.characterTraits.map { normalizeString(it) }
                val enNorms = BreedDatabaseEnglishData.searchTerms(b.id).map { normalizeString(it) }

                val matchQuery = nameNorm.contains(q) ||
                    q.contains(nameNorm) ||
                    catNorm.contains(q) ||
                    aliasNorms.any { it.contains(q) || q.contains(it) } ||
                    traitsNorms.any { it.contains(q) } ||
                    enNorms.any { it.contains(q) || (it.length >= 3 && q.contains(it)) } ||
                    checkFuzzyOrPluralMatch(q, nameNorm)

                matchSpecies && matchQuery
            }
        }
        return if (isGerman) filtered else filtered.map { localize(it, isGerman = false) }
    }

    fun findBreedByName(
        name: String,
        isGerman: Boolean = true,
        species: PetSpecies? = null
    ): BreedInfo? {
        val q = normalizeString(name)
        if (q.isBlank()) return null
        val candidates = if (species != null) breeds.filter { it.species == species } else breeds
        val match = findMatchInList(q, candidates)
            ?: if (species != null) findMatchInList(q, breeds) else null
        return match?.let { localize(it, isGerman) }
    }

    private fun findMatchInList(q: String, list: List<BreedInfo>): BreedInfo? {
        return list.firstOrNull { b ->
            normalizeString(b.nameGerman) == q ||
                b.aliases.any { normalizeString(it) == q } ||
                BreedDatabaseEnglishData.searchTerms(b.id).any { normalizeString(it) == q }
        } ?: list.firstOrNull { b ->
            q.length >= 3 && (
                normalizeString(b.nameGerman).contains(q) ||
                    b.aliases.any { normalizeString(it).contains(q) } ||
                    BreedDatabaseEnglishData.searchTerms(b.id).any { normalizeString(it).contains(q) }
                )
        }
    }

    fun displayBreedName(
        rawBreed: String,
        speciesCode: String,
        isGerman: Boolean
    ): String {
        val trimmed = rawBreed.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.equals("Mischling", ignoreCase = true) ||
            trimmed.equals("Mixed breed", ignoreCase = true) ||
            trimmed.equals("Mix", ignoreCase = true)
        ) {
            return if (isGerman) "Mischling" else "Mixed breed"
        }
        val targetSpecies = if (speciesCode == "CAT") PetSpecies.CAT else PetSpecies.DOG
        return findBreedByName(trimmed, isGerman = isGerman, species = targetSpecies)?.nameGerman ?: trimmed
    }

    private fun normalizeString(text: String): String {
        return text.lowercase(Locale.GERMANY)
            .trim()
            .replace("ä", "ae")
            .replace("ö", "oe")
            .replace("ü", "ue")
            .replace("ß", "ss")
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun checkFuzzyOrPluralMatch(queryNorm: String, targetNorm: String): Boolean {
        if (queryNorm.length < 3) return false
        val qStem = queryNorm.removeSuffix("n").removeSuffix("en").removeSuffix("s")
        val tStem = targetNorm.removeSuffix("n").removeSuffix("en").removeSuffix("s")
        return qStem.length >= 3 && (tStem.contains(qStem) || qStem.contains(tStem))
    }
}
