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
    val wikipediaTitle: String,
    val aliases: List<String> = emptyList()
)

object BreedDatabase {

    val breeds: List<BreedInfo> = listOf(
        // HUNDE
        BreedInfo(
            id = "cockapoo",
            species = PetSpecies.DOG,
            nameGerman = "Cockapoo",
            originCountry = "USA / Großbritannien",
            category = "Kreuzung aus Cocker Spaniel und Pudel",
            characterTraits = listOf("Freundlich", "Aufmerksam", "Verspielt", "Anhänglich", "Lernfreudig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Offener, fröhlicher Familienhund, der die Nähe zu seinen Menschen sucht. Verbindet oft die Neugier des Cocker Spaniels mit der schnellen Auffassungsgabe des Pudels.",
            typicalBodyLanguageQuirks = "Die langen, weichen Schlappohren verdecken seitlich angelegte Ohren leicht – achte deshalb besonders auf Augen, Maulspannung und Körperhaltung. Viele Cockapoos zeigen bei Freude ein federndes Hüpfen.",
            typicalVocalizations = "Mittelmäßig gesprächig: meldet Besucher manchmal kurz an und gibt bei Aufregung hohe Freudenlaute von sich.",
            healthPredispositions = listOf("Ohrenentzündungen (wegen der Schlappohren)", "Kniescheibenluxation", "Augenerkrankungen"),
            exerciseNeedsGerman = "Mittel bis hoch: Tägliche Spaziergänge, Suchspiele und kleinere Denkaufgaben lasten ihn gut aus.",
            groomingNeedsGerman = "Lockiges bis welliges Fell regelmäßig bürsten und alle paar Wochen scheren; Ohren trocken und sauber halten.",
            wikipediaTitle = "Cockapoo"
        ),
        BreedInfo(
            id = "cocker_spaniel",
            species = PetSpecies.DOG,
            nameGerman = "Cocker Spaniel",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 8: Stöberhunde",
            characterTraits = listOf("Lebhaft", "Zärtlich", "Neugierig", "Arbeitsfreudig", "Verspielt"),
            energyLevel = 4,
            sheddingLevel = 3,
            temperamentDescription = "Fröhlicher, bewegungsfreudiger Begleithund mit starkem Spürsinn und großer Bindung an seine Familie.",
            typicalBodyLanguageQuirks = "Durch die langen Schlappohren sind feine Ohrsignale schwerer erkennbar. Ein lebhaftes Wedeln mit dem ganzen Hinterkörper ist typisch für Freude.",
            typicalVocalizations = "Kann beim Stöbern oder aus Vorfreude durchaus stimmfreudig sein.",
            healthPredispositions = listOf("Ohrenentzündungen", "Hüftdysplasie (HD)", "Augenerkrankungen"),
            exerciseNeedsGerman = "Hoch: Liebt lange Schnüffelrunden, Fährten- und Apportierspiele.",
            groomingNeedsGerman = "Seidiges Fell mehrmals pro Woche kämmen; Ohrbelüftung und Behänge regelmäßig kontrollieren.",
            wikipediaTitle = "English_Cocker_Spaniel"
        ),
        BreedInfo(
            id = "pudel",
            species = PetSpecies.DOG,
            nameGerman = "Pudel",
            originCountry = "Frankreich / Deutschland",
            category = "FCI-Gruppe 9: Gesellschafts- und Begleithunde",
            characterTraits = listOf("Sehr intelligent", "Aufmerksam", "Verspielt", "Sportlich", "Feinfühlig"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Wacher, feinfühliger und erstaunlich sportlicher Begleiter, der sehr schnell lernt und eng mit seinen Menschen zusammenarbeitet.",
            typicalBodyLanguageQuirks = "Zeigt feine Spannungswechsel oft zuerst in der Kopf- und Blickhaltung sowie in federnden Bewegungen. Reagiert sensibel auf Stimmung und Tonfall.",
            typicalVocalizations = "Aufmerksam und wachsam, meldet ungewöhnliche Geräusche meist prompt.",
            healthPredispositions = listOf("Kniescheibenluxation", "Augenerkrankungen", "Ohrenentzündungen"),
            exerciseNeedsGerman = "Hoch: Mag abwechslungsreiches Training, Suchspiele und Bewegung – je nach Größe von Zwerg- bis Großpudel.",
            groomingNeedsGerman = "Haart kaum, muss aber regelmäßig gebürstet und alle 6 bis 8 Wochen geschoren werden.",
            wikipediaTitle = "Pudel"
        ),
        BreedInfo(
            id = "golden_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Golden Retriever",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 8: Apportierhunde",
            characterTraits = listOf("Freundlich", "Klug", "Sanft", "Kooperativ", "Kinderlieb"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Ausgeglichen, lernfreudig und anpassungsfähig. Sucht engen Familienanschluss und arbeitet gerne mit seinem Menschen zusammen.",
            typicalBodyLanguageQuirks = "Trägt zur Begrüßung oft ein Spielzeug oder einen Schuh im Maul, um Aufregung abzubauen. Wirkt durch seinen weichen Blick und die vorsichtige Maulhaltung meist sehr freundlich.",
            typicalVocalizations = "Bellt selten ohne Anlass; gibt bei Freude manchmal leise Brumm- oder Fieplaute von sich.",
            healthPredispositions = listOf("Hüftdysplasie (HD)", "Ellbogendysplasie (ED)", "Augenerkrankungen (PRA)"),
            exerciseNeedsGerman = "Hoch: Täglich mindestens 1,5 bis 2 Stunden Bewegung; schwimmt und apportiert meist sehr gerne.",
            groomingNeedsGerman = "Zwei- bis dreimal pro Woche bürsten, im Fellwechsel täglich.",
            wikipediaTitle = "Golden_Retriever",
            aliases = listOf("Goldie", "Golden")
        ),
        BreedInfo(
            id = "labrador_retriever",
            species = PetSpecies.DOG,
            nameGerman = "Labrador Retriever",
            originCountry = "Kanada / Großbritannien",
            category = "FCI-Gruppe 8: Apportierhunde",
            characterTraits = listOf("Aktiv", "Lebensfroh", "Sehr verfressen", "Geduldig", "Wasserliebend"),
            energyLevel = 4,
            sheddingLevel = 4,
            temperamentDescription = "Zuverlässiger Familien- und Arbeitshund mit großem Appetit. Meist gut gelaunt, offen und sehr menschenbezogen.",
            typicalBodyLanguageQuirks = "Wedelt bei Freude oft nicht nur mit der Rute, sondern mit dem ganzen Hinterkörper. Springt im Überschwang gelegentlich stürmisch an.",
            typicalVocalizations = "Kurz und fordernd, wenn es um Futter oder Aufmerksamkeit geht.",
            healthPredispositions = listOf("Neigung zu Übergewicht", "Gelenkprobleme (HD/ED)", "Belastungsbedingter Kollaps (EIC)"),
            exerciseNeedsGerman = "Sehr hoch: Such- und Apportierspiele sowie Nasenarbeit helfen, Energie abzubauen und das Gewicht zu halten.",
            groomingNeedsGerman = "Kurzes, pflegeleichtes Fell mit dichter Unterwolle – haart jedoch das ganze Jahr über.",
            wikipediaTitle = "Labrador_Retriever",
            aliases = listOf("Labbi", "Lab")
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
            temperamentDescription = "Sehr intelligenter Gebrauchs- und Begleithund mit ausgeprägtem Schutztrieb und starker Bindung an seine Bezugsperson.",
            typicalBodyLanguageQuirks = "Sehr ausdrucksstarke Ohrenhaltung; beobachtet die Umgebung aufmerksam. Bei Unterforderung zeigt er schneller Unruhe oder unentwegtes Bellen.",
            typicalVocalizations = "Deutliches Meldebellen an der Haustür, stimmlich klar und ausdrucksstark.",
            healthPredispositions = listOf("Hüft- und Ellbogendysplasie", "Degenerative Myelopathie (DM)", "Empfindliche Verdauung"),
            exerciseNeedsGerman = "Sehr hoch: Braucht täglich körperliche und geistige Auslastung, etwa Fährtenarbeit oder Gehorsamstraining.",
            groomingNeedsGerman = "Im Frühjahr und Herbst täglich die dichte Unterwolle ausbürsten.",
            wikipediaTitle = "Deutscher_Schäferhund",
            aliases = listOf("DSH", "Schäferhund")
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
            temperamentDescription = "Geselliger, menschenbezogener Begleithund mit eigener Meinung, der viel Nähe schätzt.",
            typicalBodyLanguageQuirks = "Durch die kurze Rute und die flache Schnauze ist die Mimik für andere Hunde schwerer zu lesen. Die großen Stehohren sind fast immer nach vorn gerichtet.",
            typicalVocalizations = "Typische Schnarch-, Grunz- und Schnaufgeräusche wegen der kurzen Schnauze.",
            healthPredispositions = listOf("Atemwegsprobleme (BOAS)", "Bandscheibenprobleme", "Hautfalten-Entzündungen"),
            exerciseNeedsGerman = "Mäßig: Lieber mehrere kurze, entspannte Runden. Bei Wärme unbedingt vor Überhitzung schützen.",
            groomingNeedsGerman = "Gesichtsfalten regelmäßig vorsichtig reinigen und gut abtrocknen.",
            wikipediaTitle = "Französische_Bulldogge",
            aliases = listOf("Frenchie", "Bully", "Bulldogge")
        ),
        BreedInfo(
            id = "dackel",
            species = PetSpecies.DOG,
            nameGerman = "Dackel (Teckel)",
            originCountry = "Deutschland",
            category = "FCI-Gruppe 4: Dachshunde",
            characterTraits = listOf("Mutig", "Eigenständig", "Jagdfreudig", "Treu", "Selbstbewusst"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Kleiner Hund mit großem Selbstbewusstsein. Ursprünglich für die selbstständige Baujagd gezüchtet und entsprechend willensstark.",
            typicalBodyLanguageQuirks = "Friert bei Wildspuren oft kurz ein, die Rute verlängert den Rücken. Wirkt in der Haltung gern aufrecht und stolz.",
            typicalVocalizations = "Überraschend tiefe, kräftige Stimme beim Anschlagen und bei der Fährtenarbeit.",
            healthPredispositions = listOf("Bandscheibenvorfälle (Dackellähme)", "Übergewicht", "Herzklappen-Probleme"),
            exerciseNeedsGerman = "Mittel bis hoch: Schnüffelspaziergänge und Suchspiele sind ideal; viele Treppen möglichst vermeiden.",
            groomingNeedsGerman = "Je nach Felltyp (Kurz-, Rau- oder Langhaar); Rauhaardackel sollten zwei- bis dreimal im Jahr getrimmt werden.",
            wikipediaTitle = "Dackel",
            aliases = listOf("Teckel", "Dachshund")
        ),
        BreedInfo(
            id = "australian_shepherd",
            species = PetSpecies.DOG,
            nameGerman = "Australian Shepherd",
            originCountry = "USA",
            category = "FCI-Gruppe 1: Hütehunde",
            characterTraits = listOf("Sehr klug", "Schnell", "Sensibel", "Hütetrieb", "Bewegungsfreudig"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Arbeitshund mit viel Energie und klarem Kopf. Braucht eine ruhige, verlässliche Führung, sonst beginnt er schnell, Bewegung in der Umgebung zu kontrollieren.",
            typicalBodyLanguageQuirks = "Typisches geducktes Anschleichen beim Hüten: senkt den Kopf tief ab und fixiert bewegliche Ziele aufmerksam.",
            typicalVocalizations = "Neigt bei Stress oder fehlender Ruhe eher zum Bellen und Kommentieren.",
            healthPredispositions = listOf("MDR1-Gendefekt (Medikamenten-Unverträglichkeit)", "HD/ED", "Augenerkrankungen (CEA)"),
            exerciseNeedsGerman = "Sehr hoch: Braucht eine gute Mischung aus Denkaufgaben, Bewegung und bewusst eingeübten Ruhephasen.",
            groomingNeedsGerman = "Wetterfestes Fell einmal pro Woche gründlich bürsten.",
            wikipediaTitle = "Australian_Shepherd",
            aliases = listOf("Aussie")
        ),
        BreedInfo(
            id = "jack_russell",
            species = PetSpecies.DOG,
            nameGerman = "Jack Russell Terrier",
            originCountry = "Großbritannien / Australien",
            category = "FCI-Gruppe 3: Terrier",
            characterTraits = listOf("Furchtlos", "Lebhaft", "Beharrlich", "Schnell", "Aufgeweckt"),
            energyLevel = 5,
            sheddingLevel = 3,
            temperamentDescription = "Sehr energiegeladener, mutiger Terrier mit großem Erkundungsdrang und viel Temperament.",
            typicalBodyLanguageQuirks = "Springt vor Begeisterung gern federnd nach oben. Trägt die Rute meist aufrecht und wach.",
            typicalVocalizations = "Helles, temperamentvolles Bellen, besonders bei Reizen oder beim Spielen.",
            healthPredispositions = listOf("Kniescheibenluxation", "Taubheit bei stark weißem Fell", "Augenerkrankungen"),
            exerciseNeedsGerman = "Sehr hoch: Such- und Denkspiele plus konsequente Pausen, damit er nicht überdreht.",
            groomingNeedsGerman = "Glatthaar haart ganzjährig; Rauhaar sollte regelmäßig getrimmt werden.",
            wikipediaTitle = "Jack_Russell_Terrier"
        ),
        BreedInfo(
            id = "border_collie",
            species = PetSpecies.DOG,
            nameGerman = "Border Collie",
            originCountry = "Großbritannien",
            category = "FCI-Gruppe 1: Hütehunde",
            characterTraits = listOf("Extrem lernfähig", "Sehr aufmerksam", "Sensibel", "Arbeitsfreudig"),
            energyLevel = 5,
            sheddingLevel = 4,
            temperamentDescription = "Gilt als eine der lernfähigsten Hunderassen. Verknüpft Abläufe blitzschnell – sowohl erwünschte als auch unerwünschte.",
            typicalBodyLanguageQuirks = "Typischer, stark fixierender Blick im geduckten Anschleichgang beim Beobachten von Bewegung.",
            typicalVocalizations = "Achtet fein auf Pfiffe und Tonfall; meldet Veränderungen in der Umgebung rasch.",
            healthPredispositions = listOf("MDR1-Defekt", "Augenerkrankungen (CEA)", "Epilepsie"),
            exerciseNeedsGerman = "Sehr hoch: Braucht anspruchsvolle geistige Beschäftigung und gezielt geübte Entspannungszeiten.",
            groomingNeedsGerman = "Mehrmals pro Woche kämmen, besonders hinter den Ohren und an den Beinen.",
            wikipediaTitle = "Border_Collie"
        ),
        BreedInfo(
            id = "mischling_hund",
            species = PetSpecies.DOG,
            nameGerman = "Mischling (Hund)",
            originCountry = "Weltweit",
            category = "Einzigartige Mischung",
            characterTraits = listOf("Einzigartig", "Vielseitig", "Anpassungsfähig", "Individuell"),
            energyLevel = 3,
            sheddingLevel = 3,
            temperamentDescription = "Vereint Merkmale verschiedener Rassen und ist dadurch besonders individuell.",
            typicalBodyLanguageQuirks = "Die Körpersprache hängt von den beteiligten Rassen ab. Ohren-, Augen- und Rutenhaltung liefern die verlässlichsten Hinweise.",
            typicalVocalizations = "Individuell je nach Temperament und Herkunft.",
            healthPredispositions = listOf("Allgemeine Vorsorge: Zähne, Gewicht und Gelenke regelmäßig prüfen lassen"),
            exerciseNeedsGerman = "Richtet sich nach Größe, Alter und Energie des jeweiligen Hundes.",
            groomingNeedsGerman = "Abgestimmt auf die Fellstruktur (kurz, drahtig, wellig oder lang).",
            wikipediaTitle = "Mischling"
        ),

        // KATZEN
        BreedInfo(
            id = "europaeisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Europäisch Kurzhaar",
            originCountry = "Europa",
            category = "Kurzhaarkatze",
            characterTraits = listOf("Robust", "Neugierig", "Anhänglich", "Selbstständig", "Spielfreudig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Die klassische europäische Hauskatze: widerstandsfähig, aufmerksam und ihren Menschen treu verbunden.",
            typicalBodyLanguageQuirks = "Typisches Anschleichen mit wackelndem Hinterteil vor dem Sprung. Begrüßt vertraute Menschen gern mit steil aufgerichtetem Schwanz und leicht gebogener Spitze.",
            typicalVocalizations = "Vielfältige Lautsprache – vom freundlichen Begrüßungs-Miau bis zum aufgeregten Schnattern am Fenster.",
            healthPredispositions = listOf("Sehr robuste Rasse; im Alter auf Nieren und Zähne achten"),
            exerciseNeedsGerman = "Freigänger bewegen sich selbstständig viel; Wohnungskatzen brauchen tägliche Spielrunden.",
            groomingNeedsGerman = "Pflegeleicht; gelegentliches Bürsten unterstützt den Fellwechsel und stärkt die Bindung.",
            wikipediaTitle = "Europäisch_Kurzhaar",
            aliases = listOf("EKH", "Hauskatze")
        ),
        BreedInfo(
            id = "britisch_kurzhaar",
            species = PetSpecies.CAT,
            nameGerman = "Britisch Kurzhaar",
            originCountry = "Großbritannien",
            category = "Kurzhaarkatze",
            characterTraits = listOf("Ruhig", "Gelassen", "Unaufdringlich", "Familienfreundlich", "Ausgeglichen"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Ruhige, entspannte Katze. Schätzt Gesellschaft sehr, liegt aber meist lieber neben ihren Menschen statt auf dem Arm.",
            typicalBodyLanguageQuirks = "Liegt oft zusammengerollt mit unter dem Körper verstauten Pfoten. Bei Stress zieht sie sich meist still zurück, statt offensiv zu drohen.",
            typicalVocalizations = "Eher leise, feine Stimme im Gegensatz zum kräftigen Körperbau.",
            healthPredispositions = listOf("Herzwand-Verdickung (HCM)", "Nierenzysten (PKD)", "Übergewicht"),
            exerciseNeedsGerman = "Eher ruhig; lässt sich gut mit Intelligenzspielzeug und Federangeln zu Bewegung anregen.",
            groomingNeedsGerman = "Dichtes Fell mit viel Unterwolle; im Fellwechsel zweimal pro Woche bürsten.",
            wikipediaTitle = "Britisch_Kurzhaar",
            aliases = listOf("BKH", "British Shorthair")
        ),
        BreedInfo(
            id = "maine_coon",
            species = PetSpecies.CAT,
            nameGerman = "Maine Coon",
            originCountry = "USA",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Sanftmütig", "Gesellig", "Wasserliebend", "Gesprächig", "Groß"),
            energyLevel = 3,
            sheddingLevel = 4,
            temperamentDescription = "Eine der größten Hauskatzenrassen. Sehr menschenbezogen, apportiert manchmal sogar Spielzeug und begleitet ihre Menschen gern durch die Wohnung.",
            typicalBodyLanguageQuirks = "Tippt oft mit der Pfote ins Wasser, bevor sie trinkt. Entspanntes Liegen auf dem Rücken zeigt großes Vertrauen.",
            typicalVocalizations = "Bekannt für freundliche Triller- und Gurrlaute statt lautem Miauen.",
            healthPredispositions = listOf("Herzwand-Verdickung (HCM)", "Hüftdysplasie", "Muskelschwäche (SMA)"),
            exerciseNeedsGerman = "Braucht stabile, ausreichend große Kratz- und Klettermöglichkeiten.",
            groomingNeedsGerman = "Regelmäßiges Kämmen verhindert Knötchen im dichten Halblanghaarfell.",
            wikipediaTitle = "Maine-Coon-Katze"
        ),
        BreedInfo(
            id = "ragdoll",
            species = PetSpecies.CAT,
            nameGerman = "Ragdoll",
            originCountry = "USA",
            category = "Halblanghaarkatze",
            characterTraits = listOf("Sehr entspannt", "Anschmiegsam", "Sanft", "Vertrauensvoll", "Ruhig"),
            energyLevel = 2,
            sheddingLevel = 3,
            temperamentDescription = "Besonders sanfte und menschenbezogene Katze, die beim Hochheben oft völlig entspannt bleibt.",
            typicalBodyLanguageQuirks = "Folgt ihren Bezugspersonen gern auf Schritt und Tritt. Da sie Gefahren manchmal wenig abwehrt, eignet sie sich eher für die Wohnung oder gesicherten Auslauf.",
            typicalVocalizations = "Leise, weiche und ruhige Lautäußerungen.",
            healthPredispositions = listOf("Herzwand-Verdickung (HCM)", "Nierenprobleme"),
            exerciseNeedsGerman = "Mäßig: ideal für die Wohnungshaltung mit ruhigen Spiel- und Kuschelzeiten.",
            groomingNeedsGerman = "Seidiges Fell mit wenig Unterwolle; verfilzt seltener als anderes Langhaarfell.",
            wikipediaTitle = "Ragdoll-Katze"
        ),
        BreedInfo(
            id = "bengal",
            species = PetSpecies.CAT,
            nameGerman = "Bengalkatze",
            originCountry = "USA",
            category = "Kurzhaarkatze (Hybridrasse)",
            characterTraits = listOf("Lebhaft", "Kletterfreudig", "Neugierig", "Wasserliebend", "Mitteilsam"),
            energyLevel = 5,
            sheddingLevel = 1,
            temperamentDescription = "Aktive, temperamentvolle Katze mit auffälligem Muster. Braucht viel Abwechslung, Klettermöglichkeiten und tägliche Beschäftigung.",
            typicalBodyLanguageQuirks = "Springt mühelos auf hohe Schränke und Türen. Manche Tiere interessieren sich sogar für fließendes Wasser.",
            typicalVocalizations = "Kräftige, gut hörbare Stimme, mit der sie klar Aufmerksamkeit einfordert.",
            healthPredispositions = listOf("Augenerkrankungen (PRA)", "Blutarmut (PK-Mangel)", "Herzwand-Verdickung (HCM)"),
            exerciseNeedsGerman = "Sehr hoch: hohe Kletterlandschaften und abwechslungsreiches Spiel gegen Langeweile.",
            groomingNeedsGerman = "Sehr pflegeleichtes, fein glänzendes Kurzhaarfell.",
            wikipediaTitle = "Bengal_(Katzenrasse)"
        ),
        BreedInfo(
            id = "siam",
            species = PetSpecies.CAT,
            nameGerman = "Siamkatze",
            originCountry = "Thailand",
            category = "Orientalische Kurzhaarkatze",
            characterTraits = listOf("Sehr gesprächig", "Aufgeschlossen", "Klug", "Sensibel", "Gesellig"),
            energyLevel = 4,
            sheddingLevel = 1,
            temperamentDescription = "Sehr anhängliche und soziale Katze, die engen Kontakt sucht und ungern lange allein bleibt.",
            typicalBodyLanguageQuirks = "Geschmeidige, schlanke Haltung und sehr direkter Blickkontakt. Sucht oft Körperwärme unter Decken.",
            typicalVocalizations = "Bekannt für ihre laute, markante Stimme – führt regelrechte Zwiegespräche mit ihren Menschen.",
            healthPredispositions = listOf("Schielen", "Empfindliche Verdauung", "Stoffwechsel-Erkrankungen"),
            exerciseNeedsGerman = "Hoch: liebt Fang- und Denkspiele und profitiert sehr von Katzengesellschaft.",
            groomingNeedsGerman = "Kurzes Fell ohne viel Unterwolle, kaum Fellverlust.",
            wikipediaTitle = "Siamkatze"
        ),
        BreedInfo(
            id = "mischling_katze",
            species = PetSpecies.CAT,
            nameGerman = "Mischling (Katze)",
            originCountry = "Weltweit",
            category = "Individuelle Hauskatze",
            characterTraits = listOf("Individuell", "Robust", "Neugierig", "Eigenständig"),
            energyLevel = 3,
            sheddingLevel = 2,
            temperamentDescription = "Jede Hauskatze bringt ihre ganz eigene Mischung aus Ruhe, Neugier und Anhänglichkeit mit.",
            typicalBodyLanguageQuirks = "Ohren-, Schwanz- und Blickverhalten geben zusammen das klarste Bild ihrer aktuellen Stimmung.",
            typicalVocalizations = "Sehr individuell.",
            healthPredispositions = listOf("Regelmäßige Vorsorge bei Zähnen, Gewicht und Impfschutz"),
            exerciseNeedsGerman = "Abhängig von Alter, Temperament und ob sie Freigang hat.",
            groomingNeedsGerman = "Gelegentliches Bürsten, besonders im Fellwechsel.",
            wikipediaTitle = "Hauskatze"
        )
    )

    fun searchBreeds(query: String, species: PetSpecies?): List<BreedInfo> {
        val q = query.trim().lowercase()
        return breeds.filter { b ->
            val matchSpecies = species == null || b.species == species
            val matchQuery = q.isEmpty() ||
                b.nameGerman.lowercase().contains(q) ||
                b.aliases.any { it.lowercase().contains(q) } ||
                b.characterTraits.any { it.lowercase().contains(q) } ||
                b.temperamentDescription.lowercase().contains(q)
            matchSpecies && matchQuery
        }
    }

    fun findBreedByName(name: String): BreedInfo? {
        val q = name.trim().lowercase()
        if (q.isBlank()) return null
        return breeds.firstOrNull { b ->
            b.nameGerman.lowercase() == q || b.aliases.any { it.lowercase() == q }
        } ?: breeds.firstOrNull { b ->
            q.length >= 2 && (
                b.nameGerman.lowercase().contains(q) ||
                    b.aliases.any { it.lowercase().contains(q) }
                )
        }
    }
}
