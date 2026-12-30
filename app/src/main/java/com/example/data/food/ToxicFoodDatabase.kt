package com.example.data.food

import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import com.example.model.ToxicityLevel
import java.util.Locale
import kotlin.math.pow

object ToxicFoodDatabase {

    val items = listOf(
        // --- HOCHGIFTIG / NOTFALL (TOXIC) ---
        ToxicFoodItem(
            id = "xylit",
            nameGerman = "Xylit / Birkenzucker (E967)",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Zuckeralkohol Xylitol",
            symptoms = "Hunde: Extremer Insulinausstoß innerhalb von 15–30 Min (Zittern, Taumeln, Krämpfe, Koma, akutes Leberversagen). Katzen: deutlich weniger empfindlich, dennoch ungeeignet und unsicher.",
            emergencyAdvice = "NOTFALL FÜR HUNDE: Sofort Notfall-Tierarzt aufsuchen! Schon 0,1 g/kg Körpergewicht können tödlich sein (z. B. Kaugummis, Zahnpasta, Bonbons, Diät-Backwaren). Bei Katzen bei größeren Mengen ebenfalls Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "schokolade_dunkel",
            nameGerman = "Dunkle Schokolade & Kakao",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Theobromin & Koffein",
            symptoms = "Herzrasen, starkes Hecheln, Hyperaktivität, Erbrechen, Muskelkrämpfe, Herzstillstand.",
            emergencyAdvice = "Tierarzt anrufen! Faustregel: Je dunkler die Schokolade, desto tödlicher. 50g Zartbitterschokolade können für einen 10kg Hund bereits lebensgefährlich sein."
        ),
        ToxicFoodItem(
            id = "schokolade_vollmilch",
            nameGerman = "Vollmilch-Schokolade & Pralinen",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Theobromin & Zucker/Fett",
            symptoms = "Erbrechen, Durchfall, Unruhe, beschleunigter Herzschlag. Bei größeren Mengen schwere Vergiftung.",
            emergencyAdvice = "Tierarzt konsultieren und gefressene Menge sowie Kakaoanteil angeben."
        ),
        ToxicFoodItem(
            id = "weintrauben_rosinen",
            nameGerman = "Weintrauben, Rosinen & Korinthen",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Weinsäure / Tartarsäure",
            symptoms = "Erbrechen innerhalb weniger Stunden, Apathie, Durchfall, akutes Nierenversagen nach 24–48 Stunden (besonders bei Hunden belegt; auch für Katzen potenziell riskant).",
            emergencyAdvice = "Sofort zum Tierarzt! Bei Hunden gibt es keine bekannte sichere Dosis – schon wenige einzelne Rosinen können lebensgefährlich sein. Auch von Katzen fernhalten."
        ),
        ToxicFoodItem(
            id = "lilien",
            nameGerman = "Lilien (Blumen, Blätter & Vasenwasser)",
            appliesTo = PetSpecies.CAT,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Lilien-Toxine (wasserlöslich)",
            symptoms = "Speicheln, Erbrechen, Fressunlust, irreversible Nierenzerstörung innerhalb von 36 Stunden.",
            emergencyAdvice = "HÖCHSTE NOTSTUFE FÜR KATZEN: Selbst das Ablecken von Blütenstaub vom Fell oder Trinken aus der Blumenvase führt oft zum Tod. Katze sofort in die Tierklinik bringen!"
        ),
        ToxicFoodItem(
            id = "zwiebeln_lauch",
            nameGerman = "Zwiebeln, Lauch & Schalotten",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "N-Propyldisulfid (zerstört Erythrozyten)",
            symptoms = "Zerstört rote Blutkörperchen (hämolytische Anämie): blasse Schleimhäute, Kurzatmigkeit, rotbrauner Urin, Schwäche.",
            emergencyAdvice = "Gilt roh, gekocht, gebraten und getrocknet (auch in Brühwürfeln, Zwiebelsuppen oder Fleischgerichten!). Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "knoblauch_baerlauch",
            nameGerman = "Knoblauch, Bärlauch & Schnittlauch",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Alliin & Disulfide",
            symptoms = "Schwere Blutarmut, Magen-Darm-Entzündung, Herzklopfen, Gelbsucht.",
            emergencyAdvice = "Knoblauch ist für Hunde und Katzen giftig – auch 'Knoblauchkuren' gegen Zecken sind gefährlich und schaden den Blutzellen."
        ),
        ToxicFoodItem(
            id = "macadamia",
            nameGerman = "Macadamia-Nüsse",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Unbekanntes Neurotoxin",
            symptoms = "Hinterhandlähmung, Zittern, Fieber, Erbrechen, Gehbehinderung 6-24 Stunden nach Verzehr.",
            emergencyAdvice = "Tierarzt anrufen. Schon 1-2 Nüsse pro kg Körpergewicht führen zu schweren Vergiftungserscheinungen."
        ),
        ToxicFoodItem(
            id = "walnuesse_schwarznuss",
            nameGerman = "Unreife Walnüsse & Schwarznüsse",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Schimmelpilz-Gift Roquefortin C",
            symptoms = "Schwere epileptische Krämpfe, Muskelzittern, Koordinationsverlust, Tod.",
            emergencyAdvice = "Nüsse mit grüner Schale im Wald oder Garten meiden! Bei Aufnahme sofort Tierklinik anfahren."
        ),
        ToxicFoodItem(
            id = "avocado",
            nameGerman = "Avocado (Fruchtfleisch, Schale & Kern)",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Persin & Erstickungs-/Verschlussgefahr durch Kern",
            symptoms = "Herzmuskelschäden, Atemnot, Husten, Magen-Darm-Entzündung, Darmverschluss durch Kern.",
            emergencyAdvice = "Avocados gehören nicht in Tiernähe. Bei Verzehr Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "alkohol",
            nameGerman = "Alkohol (Bier, Wein, Schnaps, Likör)",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Ethanol",
            symptoms = "Desorientierung, Erbrechen, Atemdepression, Unterkühlung, Koma, Herzstillstand.",
            emergencyAdvice = "Haustiere können Alkohol in der Leber kaum abbauen. Bei Aufnahme umgehend Notdienst rufen!"
        ),
        ToxicFoodItem(
            id = "hefeteig_roh",
            nameGerman = "Roher Hefeteig / Backhefe",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Gärungs-Ethanol & Magendehnung",
            symptoms = "Teig quillt im warmen Magen massiv auf: Magendrehung, Atemnot, akute Alkoholvergiftung.",
            emergencyAdvice = "Notfall-Klinik aufsuchen. Teig muss oft endoskopisch oder operativ entfernt werden."
        ),
        ToxicFoodItem(
            id = "schweinefleisch_roh",
            nameGerman = "Rohes Schweinefleisch & Mett",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Aujeszky-Virus (Pseudowut)",
            symptoms = "Tobsucht, extremer Juckreiz, Lähmungen. Für Hunde und Katzen verläuft die Infektion ausnahmslos tödlich innerhalb von 48 Stunden.",
            emergencyAdvice = "Niemals rohes Schweine- oder Wildschweinfleisch füttern! Durchgegart (>70°C) ist Schweinefleisch sicher."
        ),
        ToxicFoodItem(
            id = "medikamente_human",
            nameGerman = "Ibuprofen, Paracetamol, Aspirin & Voltaren",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Human-Schmerzmittel (NSAR & Paracetamol)",
            symptoms = "Erbrechen, blutige Magengeschwüre, Nierenversagen; bei Katzen zerstört Paracetamol rote Blutkörperchen blitzschnell.",
            emergencyAdvice = "NOTFALL: Niemals menschliche Schmerzmittel verabreichen! Bei versehentlicher Aufnahme sofort Packung sichern und Tierklinik anrufen."
        ),
        ToxicFoodItem(
            id = "koffein",
            nameGerman = "Kaffee, Cola, Energy Drinks & Tee",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Koffein & Theophyllin",
            symptoms = "Unruhe, starkes Hecheln, Herzrasen, Zittern, Krampfanfälle, Herzrhythmusstörungen.",
            emergencyAdvice = "Schon geringe Mengen Kaffeesatz oder Energy Drinks können gefährlich sein. Umgehend Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "kartoffeln_roh",
            nameGerman = "Rohe Kartoffeln, Schalen & grüne Tomaten",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Solanin (Nachtschattengift)",
            symptoms = "Erbrechen, Durchfall, Schleimhautreizung, Apathie, Lähmungserscheinungen.",
            emergencyAdvice = "Grüne Stellen, Triebe, Schalen und rohes Kochwasser meiden. Vollständig weich gekochte Kartoffeln sind hingegen sicher."
        ),
        ToxicFoodItem(
            id = "steinobstkerne",
            nameGerman = "Kirsch-, Pfirsich-, Pflaumen- & Aprikosenkerne",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Amygdalin (Blausäure) & Darmverschluss",
            symptoms = "Zerkaute Kerne setzen giftige Blausäure frei (Atemnot, Krämpfe); ganze Kerne führen zu Darmverschluss.",
            emergencyAdvice = "Kerne immer restlos entfernen. Bei Verschlucken ganzer Pfirsichkerne Tierarzt aufsuchen."
        ),
        ToxicFoodItem(
            id = "bittermandeln",
            nameGerman = "Bittermandeln",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Amygdalin (Blausäure)",
            symptoms = "Erstickungsanfälle, Krämpfe, Lähmungen, schneller Herzstillstand.",
            emergencyAdvice = "Sofort Tierarzt anrufen. Nicht verwechseln mit süßen Mandeln."
        ),
        ToxicFoodItem(
            id = "bohnen_roh",
            nameGerman = "Rohe Bohnen & Hülsenfrüchte",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Phasin (Lektin)",
            symptoms = "Magenblutungen, Erbrechen, blutiger Durchfall, Verklumpung roter Blutkörperchen.",
            emergencyAdvice = "Nur gekocht essbar. Rohe Bohnen von Haustieren fernhalten."
        ),
        ToxicFoodItem(
            id = "gekochte_knochen",
            nameGerman = "Gekochte Knochen (Geflügel-, Rippchen-, Kotelettknochen)",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Mechanische Verletzungsgefahr durch Splittern (kein chemisches Gift)",
            symptoms = "Gekochte Knochen werden spröde und splittern nadelspitz: Risse in Speiseröhre, Magenperforation, Darmverschluss.",
            emergencyAdvice = "NIEMALS gekochte Knochen füttern! Bei Verschlucken sofort Tierarzt kontaktieren – keine Hausmittel (z. B. Sauerkraut) ohne tierärztliche Rücksprache geben."
        ),
        ToxicFoodItem(
            id = "muskatnuss",
            nameGerman = "Muskatnuss & Muskatblüte",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Myristicin",
            symptoms = "Zittern, Halluzinationen, Herzrasen, Krampfanfälle, Koma.",
            emergencyAdvice = "Schon eine Prise kann für kleine Hunde toxisch sein. Tierarzt anrufen."
        ),
        ToxicFoodItem(
            id = "salz_ueberdosierung",
            nameGerman = "Reines Salz, Salzstangen, Pökelware & Sojasauce",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Natriumchlorid (Salzvergiftung)",
            symptoms = "Starker Durst, Erbrechen, Durchfall, Gehirnödem, Krampfanfälle.",
            emergencyAdvice = "Salzvergiftung verläuft oft tödlich. Niemals Salz zum Erbrechen verwenden! Sofort Tierklinik anrufen."
        ),
        ToxicFoodItem(
            id = "zimmerpflanzen_giftig",
            nameGerman = "Monstera, Dieffenbachia, Efeutute & Philodendron",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Unlösliche Calciumoxalat-Kristalle",
            symptoms = "Extremes Brennen und Schwellung der Zunge und Speiseröhre, Atemnot, starkes Speicheln.",
            emergencyAdvice = "Giftige Zimmerpflanzen außer Reichweite stellen. Bei Schwellung im Maul sofort Tierarzt aufsuchen."
        ),

        // --- VORSICHT / UNVERTRÄGLICH (CAUTION) ---
        ToxicFoodItem(
            id = "milch_sahne",
            nameGerman = "Kuhmilch, Sahne & Kaffeesahne",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Laktose (Milchzucker)",
            symptoms = "Starker wässriger Durchfall, Blähungen, lautes Darmgrummeln, Bauchkrämpfe.",
            emergencyAdvice = "Erwachsene Katzen und Hunde haben kaum Laktase. Besser laktosefreie Katzenmilch oder Ziegenmilch verwenden.",
            safeServingTip = "Hüttenkäse oder Magerquark in kleinen Mengen wird wegen des geringen Laktosegehalts meist sehr gut vertragen."
        ),
        ToxicFoodItem(
            id = "kaese_gelb",
            nameGerman = "Hartkäse & Schnittkäse (Gouda, Emmentaler)",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Hoher Fett- und Salzgehalt",
            symptoms = "Bei großen Mengen Durchfall oder Neigung zu Übergewicht und Bauchspeicheldrüsen-Reizung.",
            emergencyAdvice = "Ein kleiner Würfel als Tablettenversteck ist in Ordnung, aber kein Dauerfutter.",
            safeServingTip = "Fettarme Sorten bevorzugen."
        ),
        ToxicFoodItem(
            id = "thunfisch_dose",
            nameGerman = "Dosen-Thunfisch für Menschen",
            appliesTo = PetSpecies.CAT,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Quecksilber, hoher Salzgehalt & Thiaminase",
            symptoms = "Bei häufiger Fütterung Mangel an Vitamin E (Gelbfettkrankheit) und Schwermetallbelastung.",
            emergencyAdvice = "Nur selten als besonderes Leckerli in eigenem Saft (ohne Öl und Salz) anbieten.",
            safeServingTip = "Spezielle Katzenthunfisch-Dosen mit Taurin bevorzugen."
        ),
        ToxicFoodItem(
            id = "speck_wurst",
            nameGerman = "Salami, Schinken, Speck & Bratwurst",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Extremer Fett-, Salz- und Gewürzgehalt (oft Knoblauchpulver)",
            symptoms = "Akute Bauchspeicheldrüsenentzündung (Pankreatitis), Magen-Darm-Krämpfe.",
            emergencyAdvice = "Vermeiden! Fettiges Grillgut führt bei Hunden regelmäßig zu Notfällen am Wochenende.",
            safeServingTip = "Statt Wurst lieber mageres, ungewürztes Hühnchenfilet füttern."
        ),
        ToxicFoodItem(
            id = "pizza_fastfood",
            nameGerman = "Pizza, Döner, Burger & Pommes",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Kombination aus Fett, Salz, Zwiebel-/Knoblauchsaucen und scharfen Gewürzen",
            symptoms = "Fast Food führt durch hohen Fett- und Salzgehalt zu Magenreizung, Erbrechen, Sodbrennen, Durchfall und Bauchschmerzen.",
            emergencyAdvice = "Menschliches Fastfood ist für Tiere ungeeignet. Bei kleineren Mengen Tier beobachten.",
            safeServingTip = "Reste von Fastfood niemals an Haustiere verfüttern."
        ),
        ToxicFoodItem(
            id = "suessigkeiten_zucker",
            nameGerman = "Gummibärchen, Bonbons, Zucker & Gebäck",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Zucker, Säuren & Risiko von verstecktem Xylit/Sorbit",
            symptoms = "Verdauungsstörungen, Zahnzerfall, Fettleibigkeit. Wenn zuckerfrei: akute Lebensgefahr durch Xylit!",
            emergencyAdvice = "Immer die Zutatenliste prüfen! Wenn Xylit/Birkenzucker enthalten ist: Sofort Tierarzt anrufen.",
            safeServingTip = "Für Süße lieber ein kleines Stückchen Banane oder Heidelbeere anbieten."
        ),
        ToxicFoodItem(
            id = "brot_teigwaren",
            nameGerman = "Brot, Brötchen, Toast & Nudeln",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Kohlenhydrate / Gluten / Schimmelgefahr",
            symptoms = "In kleinen Mengen meist harmlos, aber bei großen Mengen Blähungen und Gewichtszunahme. Schimmeliges Brot ist hochgiftig (Mykotoxine)!",
            emergencyAdvice = "Schimmeliges Brot sofort entsorgen. Trockenes Brötchen in Mini-Mengen ist unkritisch.",
            safeServingTip = "Gut gekochte Nudeln ohne Sauce können bei Schonkost als kleine Kohlenhydratquelle dienen."
        ),
        ToxicFoodItem(
            id = "zitrusfruechte",
            nameGerman = "Zitronen, Limetten, Orangen & Grapefruits",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Ätherische Öle & Citronensäure",
            symptoms = "Magenreizung, Erbrechen, Schleimhautentzündung. Die meisten Tiere meiden den Geruch instinktiv.",
            emergencyAdvice = "Zitrusfrüchte nicht füttern."
        ),
        ToxicFoodItem(
            id = "paprika_gruen",
            nameGerman = "Grüne Paprika (unreif)",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Solanin",
            symptoms = "Magenschmerzen, Durchfall.",
            emergencyAdvice = "Grüne unreife Paprika meiden. Bei Verzehr größerer Mengen auf Magen-Darm-Beschwerden achten.",
            safeServingTip = "Vollständig reife rote oder gelbe Paprika ohne Strunk ist in kleinen Mengen verträglich."
        ),
        ToxicFoodItem(
            id = "spinat_mange",
            nameGerman = "Spinat & Mangold",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Oxalsäure",
            symptoms = "Hemmt die Calciumaufnahme und belastet bei nierenkranken Tieren die Nieren (Blasensteine).",
            emergencyAdvice = "Nur in kleinen Mengen und nicht an Welpen oder Tiere mit Nieren-/Blasenerkrankungen verfüttern."
        ),
        ToxicFoodItem(
            id = "pilze_speise",
            nameGerman = "Champignons & Speisepilze",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Schwer verdauliches Chitin",
            symptoms = "Blähungen, Durchfall. Waldpilze können zudem tödlich giftig sein!",
            emergencyAdvice = "Im Wald niemals Pilze fressen lassen! Gekochte Champignons in winzigen Mengen sind meist harmlos."
        ),

        // --- SICHER / GESUNDER SNACK (SAFE) ---
        ToxicFoodItem(
            id = "karotten",
            nameGerman = "Möhren / Karotten (roh & gekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine - hervorragender, gesunder Snack!",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Rohe Karotten reinigen die Zähne von Hunden. Gekochte Karotten (Morosche Karottensuppe: 1h gekocht) sind das beste Naturheilmittel bei akutem Durchfall."
        ),
        ToxicFoodItem(
            id = "apfel",
            nameGerman = "Äpfel (ohne Kerngehäuse)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Apfelkerne enthalten Spuren von Blausäure (Kerne immer entfernen)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher, solange das Kerngehäuse entfernt wird.",
            safeServingTip = "Liefert wertvolles Pektin für eine gesunde Darmflora und frischen Atem."
        ),
        ToxicFoodItem(
            id = "banane",
            nameGerman = "Banane (reif)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Sicher in Maßen.",
            safeServingTip = "Reich an Kalium, Magnesium und Vitamin B6. Wegen des hohen Fruchtzuckergehalts als gelegentliches Leckerli füttern."
        ),
        ToxicFoodItem(
            id = "gurke",
            nameGerman = "Salatgurke",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Besteht zu 95% aus Wasser. Der perfekte erfrischende, kalorienarme Snack an heißen Sommertagen."
        ),
        ToxicFoodItem(
            id = "heidelbeeren",
            nameGerman = "Heidelbeeren / Blaubeeren",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Superfood für Seniortiere: Vollgepackt mit Antioxidantien und Vitamin C für das Immunsystem und das Gehirn."
        ),
        ToxicFoodItem(
            id = "erdbeeren",
            nameGerman = "Erdbeeren",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Frisch und reif in kleinen Stücken füttern. Enthält zahnpflegende Enzyme und viele Vitamine."
        ),
        ToxicFoodItem(
            id = "wassermelone",
            nameGerman = "Wassermelone (ohne Kerne & Schale)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Kerne können Darm reizen (entfernen)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Wunderbar hydrierend im Sommer. Schale nicht mitfüttern, da schwer verdaulich."
        ),
        ToxicFoodItem(
            id = "huhn_gekocht",
            nameGerman = "Gekochtes Hühnchen (ohne Knochen & Gewürze)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Gekochte Knochen splittern (immer vorher entfernen!)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher als reines Fleisch.",
            safeServingTip = "Die klassische Schonkost bei Magen-Darm-Verstimmungen: 2/3 Hühnchenbrust + 1/3 weich gekochter Reis."
        ),
        ToxicFoodItem(
            id = "rindfleisch_mager",
            nameGerman = "Mageres Rindfleisch (gekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Hervorragende Protein- und Eisenquelle. Ungewürzt zubereiten."
        ),
        ToxicFoodItem(
            id = "kuerbis",
            nameGerman = "Kürbis (gekocht, Hokkaido / Butternut)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine (aus Speisekürbissen, keine bitteren Zierkürbisse)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "1 Esslöffel Kürbispüree reguliert sowohl Durchfall als auch Verstopfung bei Hunden und Katzen auf natürliche Weise."
        ),
        ToxicFoodItem(
            id = "zucchini",
            nameGerman = "Zucchini (aus dem Supermarkt, nicht bitter)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine (bei bitterem Geschmack sofort entsorgen: Cucurbitacine)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Gekocht oder püriert ein ballaststoffreicher Füllstoff bei Diäten."
        ),
        ToxicFoodItem(
            id = "reis_gekocht",
            nameGerman = "Weich gekochter Reis",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Gut durchgekochter weißer Reis beruhigt die gereizte Magenschleimhaut."
        ),
        ToxicFoodItem(
            id = "haferflocken",
            nameGerman = "Haferflocken (in Wasser gekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Reich an B-Vitaminen, Zink und löslichen Ballaststoffen. In warmem Wasser zu Brei gekocht servieren."
        ),
        ToxicFoodItem(
            id = "kartoffeln_gekocht",
            nameGerman = "Gekochte Kartoffeln (ohne Schale)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine (beim Kochen zerfällt Solanin)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher, wenn weich gekocht und ungesalzen.",
            safeServingTip = "Gestampfte Kartoffeln sind eine bekömmliche Kohlenhydratquelle bei Allergien."
        ),
        ToxicFoodItem(
            id = "ei_gekocht",
            nameGerman = "Gekochtes Ei (hartgekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Rohes Eiklar enthält Avidin (zerstört Biotin) – gekocht unbedenklich",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher als hartgekochtes Ei.",
            safeServingTip = "Liefert hochwertiges Eiweiß, Lutein und essentielle Fettsäuren für glänzendes Fell."
        ),
        ToxicFoodItem(
            id = "huettenkaese_quark",
            nameGerman = "Hüttenkäse & Magerquark",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Enthält nur Spuren von Laktose",
            symptoms = "Keine.",
            emergencyAdvice = "Sehr gut verträglich in moderaten Mengen.",
            safeServingTip = "Ideale Schonkost-Ergänzung und probiotische Unterstützung für die Darmflora."
        ),
        ToxicFoodItem(
            id = "lachs_fisch",
            nameGerman = "Lachs & Weißfisch (durchgegart)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Gräten vorher restlos entfernen",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Reich an wertvollen Omega-3-Fettsäuren (EPA/DHA) für Gelenke, Herz und Haut."
        ),
        ToxicFoodItem(
            id = "suesskartoffel",
            nameGerman = "Süßkartoffel (gekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher gekocht.",
            safeServingTip = "Vollgepackt mit Beta-Carotin, Vitamin A und Ballaststoffen. Nicht roh verfüttern."
        ),
        ToxicFoodItem(
            id = "erdnussbutter",
            nameGerman = "Reine Erdnussbutter (100% Erdnuss, OHNE Xylit & Salz)",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.SAFE,
            toxicAgent = "ACHTUNG: Manche Diät-Marken enthalten Xylit (tödlich!). Immer Zutatenliste lesen!",
            symptoms = "Reine Erdnussbutter ist verträglich.",
            emergencyAdvice = "NUR 100% reine Erdnussbutter ohne Zucker, Salz und Süßstoffe füttern.",
            safeServingTip = "Perfekt zum Befüllen von Kauspielzeugen (z.B. Kong)."
        ),
        ToxicFoodItem(
            id = "kokosoel",
            nameGerman = "Natives Kokosöl (in kleinen Mengen)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine.",
            emergencyAdvice = "Sicher.",
            safeServingTip = "Enthält mittelkettige Fettsäuren (Laurinsäure). Unterstützt Haut und Fell."
        )
    )

    private val englishQueryAliases: Map<String, List<String>> = mapOf(
        "chocolate" to listOf("schokolade", "kakao"),
        "cocoa" to listOf("kakao", "schokolade"),
        "grape" to listOf("weintrauben"),
        "grapes" to listOf("weintrauben"),
        "raisin" to listOf("rosinen"),
        "raisins" to listOf("rosinen"),
        "xylitol" to listOf("xylit"),
        "birchsugar" to listOf("xylit"),
        "onion" to listOf("zwiebeln"),
        "onions" to listOf("zwiebeln"),
        "leek" to listOf("lauch"),
        "shallot" to listOf("schalotten"),
        "garlic" to listOf("knoblauch"),
        "chives" to listOf("schnittlauch"),
        "lily" to listOf("lilien"),
        "lilies" to listOf("lilien"),
        "macadamia" to listOf("macadamia"),
        "walnut" to listOf("walnuesse"),
        "walnuts" to listOf("walnuesse"),
        "alcohol" to listOf("alkohol"),
        "beer" to listOf("bier"),
        "wine" to listOf("wein"),
        "yeast" to listOf("hefeteig"),
        "dough" to listOf("hefeteig"),
        "pork" to listOf("schweinefleisch"),
        "rawpork" to listOf("schweinefleisch"),
        "acetaminophen" to listOf("paracetamol"),
        "tylenol" to listOf("paracetamol"),
        "painkiller" to listOf("medikamente", "ibuprofen"),
        "coffee" to listOf("kaffee", "koffein"),
        "caffeine" to listOf("koffein"),
        "tea" to listOf("tee", "koffein"),
        "potato" to listOf("kartoffeln"),
        "potatoes" to listOf("kartoffeln"),
        "tomato" to listOf("tomaten"),
        "cherry" to listOf("kirsch"),
        "peach" to listOf("pfirsich"),
        "plum" to listOf("pflaumen"),
        "apricot" to listOf("aprikosen"),
        "almond" to listOf("bittermandeln"),
        "bean" to listOf("bohnen"),
        "beans" to listOf("bohnen"),
        "bone" to listOf("knochen"),
        "bones" to listOf("knochen"),
        "nutmeg" to listOf("muskatnuss"),
        "salt" to listOf("salz"),
        "soysauce" to listOf("sojasauce"),
        "houseplant" to listOf("zimmerpflanzen", "monstera"),
        "milk" to listOf("kuhmilch", "milch"),
        "cream" to listOf("sahne"),
        "cheese" to listOf("kaese"),
        "tuna" to listOf("thunfisch"),
        "bacon" to listOf("speck"),
        "ham" to listOf("schinken"),
        "sausage" to listOf("bratwurst", "salami"),
        "fries" to listOf("pommes"),
        "candy" to listOf("bonbons", "suessigkeiten"),
        "sugar" to listOf("zucker"),
        "bread" to listOf("brot"),
        "pasta" to listOf("nudeln"),
        "lemon" to listOf("zitronen"),
        "lime" to listOf("limetten"),
        "orange" to listOf("orangen"),
        "citrus" to listOf("zitronen"),
        "pepper" to listOf("paprika"),
        "bellpepper" to listOf("paprika"),
        "spinach" to listOf("spinat"),
        "mushroom" to listOf("champignons", "pilze"),
        "mushrooms" to listOf("champignons", "pilze"),
        "carrot" to listOf("karotten"),
        "carrots" to listOf("karotten"),
        "apple" to listOf("aepfel", "apfel"),
        "apples" to listOf("aepfel", "apfel"),
        "banana" to listOf("banane"),
        "cucumber" to listOf("salatgurke"),
        "blueberry" to listOf("heidelbeeren"),
        "blueberries" to listOf("heidelbeeren"),
        "strawberry" to listOf("erdbeeren"),
        "strawberries" to listOf("erdbeeren"),
        "watermelon" to listOf("wassermelone"),
        "chicken" to listOf("huehnchen"),
        "beef" to listOf("rindfleisch"),
        "pumpkin" to listOf("kuerbis"),
        "rice" to listOf("reis"),
        "oatmeal" to listOf("haferflocken"),
        "oats" to listOf("haferflocken"),
        "egg" to listOf("ei"),
        "eggs" to listOf("ei"),
        "cottagecheese" to listOf("huettenkaese"),
        "salmon" to listOf("lachs"),
        "fish" to listOf("fisch"),
        "sweetpotato" to listOf("suesskartoffel"),
        "peanutbutter" to listOf("erdnussbutter"),
        "peanut" to listOf("erdnussbutter"),
        "coconutoil" to listOf("kokosoel")
    )

    private fun expandQueryTerms(rawQuery: String, normalizedQuery: String): List<String> {
        val terms = linkedSetOf(normalizedQuery)
        englishQueryAliases[normalizedQuery]?.let { terms.addAll(it) }
        val wordTokens = rawQuery
            .lowercase(Locale.GERMANY)
            .split(Regex("[^a-zäöüß0-9]+"))
            .map { normalizeString(it) }
            .filter { it.isNotEmpty() }
        wordTokens.forEach { token ->
            englishQueryAliases[token]?.let { terms.addAll(it) }
            if (token.length >= 4) {
                englishQueryAliases.forEach { (eng, targets) ->
                    if (eng.startsWith(token)) {
                        terms.addAll(targets)
                    }
                }
            }
        }
        return terms.toList()
    }

    fun localize(item: ToxicFoodItem, isGerman: Boolean): ToxicFoodItem =
        if (isGerman) item else ToxicFoodEnglishData.localize(item)

    fun search(
        query: String,
        species: PetSpecies?,
        isGerman: Boolean = true
    ): List<ToxicFoodItem> {
        val q = normalizeString(query)
        val filtered = if (q.isEmpty()) {
            if (species == null) items else items.filter { it.appliesTo == null || it.appliesTo == species }
        } else {
            val expandedTerms = expandQueryTerms(query, q)
            items.filter { item ->
                val matchesSpecies = species == null || item.appliesTo == null || item.appliesTo == species
                val nameNorm = normalizeString(item.nameGerman)
                val agentNorm = normalizeString(item.toxicAgent)
                val symptomsNorm = normalizeString(item.symptoms)
                val enNameNorm = normalizeString(ToxicFoodEnglishData.englishName(item.id))
                val enAgentNorm = normalizeString(ToxicFoodEnglishData.englishAgent(item.id))
                val enSymptomsNorm = normalizeString(ToxicFoodEnglishData.englishSymptoms(item.id))

                val matchesQuery = expandedTerms.any { term ->
                    nameNorm.contains(term) ||
                        term.contains(nameNorm) ||
                        agentNorm.contains(term) ||
                        symptomsNorm.contains(term) ||
                        (enNameNorm.isNotEmpty() && (enNameNorm.contains(term) || term.contains(enNameNorm))) ||
                        (enAgentNorm.isNotEmpty() && enAgentNorm.contains(term)) ||
                        (enSymptomsNorm.isNotEmpty() && enSymptomsNorm.contains(term)) ||
                        checkFuzzyOrPluralMatch(term, nameNorm) ||
                        (enNameNorm.isNotEmpty() && checkFuzzyOrPluralMatch(term, enNameNorm))
                }

                matchesSpecies && matchesQuery
            }
        }
        return if (isGerman) filtered else filtered.map { ToxicFoodEnglishData.localize(it) }
    }

    /**
     * Evaluates ANY entered term by veterinary toxicological rules so the user never gets an empty dead end.
     */
    fun evaluateFoodQuery(
        query: String,
        species: PetSpecies?,
        isGerman: Boolean = true
    ): ToxicFoodItem {
        val q = normalizeString(query)

        // 1. Check exact or synonym matches in built-in database first
        val searchHits = search(query, species, isGerman = isGerman)
        if (searchHits.isNotEmpty()) {
            return searchHits.first()
        }

        // 2. Rule-based veterinary assessment
        return when {
            // Alliums (Zwiebelgewächse)
            q.contains("zwiebel") || q.contains("knoblauch") || q.contains("lauch") ||
                q.contains("schnittlauch") || q.contains("baerlauch") || q.contains("schalotte") ||
                q.contains("onion") || q.contains("garlic") || q.contains("leek") || q.contains("chive") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_allium_$q",
                    nameGerman = "Einschätzung für „$query“ (Lauchgewächs)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Schwefelverbindungen (Alliin & Disulfide)",
                    symptoms = "Zerstört rote Blutkörperchen (hämolytische Anämie), Blutarmut, blasse Schleimhäute, Erbrechen.",
                    emergencyAdvice = "STRENG GIFTIG für Hunde und Katzen! Gilt in jeder Form: roh, gekocht, gebraten oder als Pulver in Saucen."
                ) else ToxicFoodItem(
                    id = "eval_allium_$q",
                    nameGerman = "Assessment for \"$query\" (Allium)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Sulfur compounds (alliin & disulfides)",
                    symptoms = "Destroys red blood cells (hemolytic anemia), pale gums, weakness, vomiting.",
                    emergencyAdvice = "STRICTLY TOXIC for dogs and cats in every form: raw, cooked, fried, or powdered in sauces.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Xylitol / Birkenzucker / Kaugummi
            q.contains("xylit") || q.contains("birkenzucker") || q.contains("e967") ||
                q.contains("kaugummi") || q.contains("suessstoff") || q.contains("sorbit") ||
                q.contains("maltit") || q.contains("zuckerfrei") || q.contains("diet") ||
                q.contains("sugarfree") || q.contains("sweetener") || q.contains("gum") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_xylit_$q",
                    nameGerman = "Einschätzung für „$query“ (Süßstoff / Xylit)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Xylitol / Künstliche Süßstoffe",
                    symptoms = "Hunde: Lebensgefährlicher Insulinsturz innerhalb von Minuten (Krämpfe, Koma, akutes Leberversagen). Katzen: weniger empfindlich, dennoch ungeeignet.",
                    emergencyAdvice = "HÖCHSTE NOTSTUFE FÜR HUNDE: Sofort Notfall-Tierarzt aufsuchen! Zutatenliste unbedingt auf Xylitol prüfen."
                ) else ToxicFoodItem(
                    id = "eval_xylit_$q",
                    nameGerman = "Assessment for \"$query\" (Sweetener / Xylitol)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Xylitol / artificial sweeteners",
                    symptoms = "Dogs: sudden life-threatening insulin spike within minutes (seizures, coma, acute liver failure). Cats: less sensitive, still unsafe.",
                    emergencyAdvice = "EMERGENCY FOR DOGS: See a vet immediately! Always check the ingredient label for xylitol.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Schokolade / Kakao
            q.contains("schoko") || q.contains("kakao") || q.contains("theobromin") ||
                q.contains("praline") || q.contains("nutella") || q.contains("brownie") ||
                q.contains("choco") || q.contains("cocoa") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_choco_$q",
                    nameGerman = "Einschätzung für „$query“ (Kakao / Schokolade)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Theobromin",
                    symptoms = "Herzrhythmusstörungen, Hecheln, Zittern, Krämpfe, Herzversagen.",
                    emergencyAdvice = "GIFTIG! Je dunkler der Kakaoanteil, desto gefährlicher. Sofort Tierarzt kontaktieren."
                ) else ToxicFoodItem(
                    id = "eval_choco_$q",
                    nameGerman = "Assessment for \"$query\" (Cocoa / Chocolate)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Theobromine",
                    symptoms = "Heart arrhythmias, panting, trembling, seizures, heart failure.",
                    emergencyAdvice = "TOXIC! The darker the cocoa content, the more dangerous. Contact a vet immediately.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Koffein / Energy / Kaffee
            q.contains("kaffee") || q.contains("espresso") || q.contains("energy") ||
                q.contains("cola") || q.contains("koffein") || q.contains("matcha") ||
                q.contains("redbull") || q.contains("coffee") || q.contains("caffeine") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_caffeine_$q",
                    nameGerman = "Einschätzung für „$query“ (Koffeinhaltig)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Koffein & Methylxanthine",
                    symptoms = "Starkes Herzrasen, Bluthochdruck, Zittern, Krampfanfälle.",
                    emergencyAdvice = "GIFTIG für Hunde und Katzen. Tierarzt anrufen."
                ) else ToxicFoodItem(
                    id = "eval_caffeine_$q",
                    nameGerman = "Assessment for \"$query\" (Caffeinated)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Caffeine & methylxanthines",
                    symptoms = "Racing heart, high blood pressure, trembling, seizures.",
                    emergencyAdvice = "TOXIC for dogs and cats. Call a vet right away.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Trauben / Rosinen
            q.contains("traube") || q.contains("rosine") || q.contains("korinthe") ||
                q.contains("sultanine") || q.contains("grape") || q.contains("raisin") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_grape_$q",
                    nameGerman = "Einschätzung für „$query“ (Trauben / Rosinen)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Weinsäure",
                    symptoms = "Erbrechen, Apathie, akutes Nierenversagen (besonders bei Hunden; auch bei Katzen potenziell riskant).",
                    emergencyAdvice = "STRENG GIFTIG für Hunde! Selbst einzelne Rosinen können Nierenversagen auslösen. Auch von Katzen fernhalten."
                ) else ToxicFoodItem(
                    id = "eval_grape_$q",
                    nameGerman = "Assessment for \"$query\" (Grapes / Raisins)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Tartaric acid",
                    symptoms = "Vomiting, lethargy, acute kidney failure (well documented in dogs; potential risk in cats).",
                    emergencyAdvice = "STRICTLY TOXIC for dogs! Even a few raisins can trigger kidney failure. Keep away from cats as well.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Alkohol
            q.contains("alkohol") || q.contains("bier") || q.contains("wein") ||
                q.contains("schnaps") || q.contains("vodka") || q.contains("whisky") ||
                q.contains("rum") || q.contains("alcohol") || q.contains("beer") || q.contains("wine") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_alcohol_$q",
                    nameGerman = "Einschätzung für „$query“ (Alkohol)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Ethanol",
                    symptoms = "Koma, Atemlähmung, tödliche Vergiftung schon in geringen Dosen.",
                    emergencyAdvice = "NOTFALL: Sofort Tierarzt aufsuchen!"
                ) else ToxicFoodItem(
                    id = "eval_alcohol_$q",
                    nameGerman = "Assessment for \"$query\" (Alcohol)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Ethanol",
                    symptoms = "Coma, respiratory depression, fatal poisoning even in small doses.",
                    emergencyAdvice = "EMERGENCY: See a vet immediately!",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Gekochte Knochen / Gräten
            q.contains("knochen") || q.contains("graete") || q.contains("rippchen") ||
                q.contains("fluegel") || q.contains("bone") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_bones_$q",
                    nameGerman = "Einschätzung für „$query“ (Knochen / Gräten)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Mechanische Splittergefahr & Darmperforation (kein chemisches Gift)",
                    symptoms = "Innere Blutungen, Perforation von Speiseröhre oder Magen, Darmverschluss.",
                    emergencyAdvice = "Gekochte Knochen splittern nadelspitz! Niemals füttern. Bei Verzehr sofort Tierarzt anrufen – keine Hausmittel (z. B. Sauerkraut) ohne tierärztliche Rücksprache geben."
                ) else ToxicFoodItem(
                    id = "eval_bones_$q",
                    nameGerman = "Assessment for \"$query\" (Bones / Fish bones)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Mechanical splinter hazard & perforation risk (not a chemical toxin)",
                    symptoms = "Internal bleeding, esophageal or stomach perforation, intestinal blockage.",
                    emergencyAdvice = "Cooked bones splinter into sharp shards! Never feed them. If swallowed, call a vet immediately – do NOT give home remedies (such as sauerkraut) without veterinary advice.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Rohes Schweinefleisch
            (q.contains("schwein") || q.contains("pork")) && (q.contains("roh") || q.contains("raw") || q.contains("mett") || q.contains("hack")) -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_pork_$q",
                    nameGerman = "Einschätzung für „$query“ (Rohes Schwein)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Aujeszky-Virus",
                    symptoms = "Tobsucht, extremer Juckreiz, Lähmungen, 100% tödlich.",
                    emergencyAdvice = "LEBENSGEFÄHRLICH! Niemals rohes Schweine- oder Wildschweinfleisch geben."
                ) else ToxicFoodItem(
                    id = "eval_pork_$q",
                    nameGerman = "Assessment for \"$query\" (Raw pork)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Aujeszky's disease virus",
                    symptoms = "Severe agitation, intense itching, paralysis, fatal.",
                    emergencyAdvice = "LIFE-THREATENING! Never feed raw pork or wild boar.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Zitrusfrüchte
            q.contains("zitrone") || q.contains("orange") || q.contains("mandarine") ||
                q.contains("limette") || q.contains("zitrus") || q.contains("grapefruit") ||
                q.contains("lemon") || q.contains("lime") || q.contains("citrus") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_citrus_$q",
                    nameGerman = "Einschätzung für „$query“ (Zitrusfrucht)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Ätherische Öle (Limonen, Linalool), Psoralene & Citronensäure",
                    symptoms = "Heftige Magenreizung, Erbrechen, Schleimhautentzündung, Bauchschmerzen. Bei Katzen zusätzlich Leberbelastung durch ätherische Öle.",
                    emergencyAdvice = "Zitrusfrüchte sind für Haustiere ungeeignet! Niemals als Futter anbieten. Bei Verzehr frisches Wasser bereitstellen und auf Erbrechen achten."
                ) else ToxicFoodItem(
                    id = "eval_citrus_$q",
                    nameGerman = "Assessment for \"$query\" (Citrus fruit)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Essential oils (limonene, linalool), psoralens & citric acid",
                    symptoms = "Stomach irritation, vomiting, mucosal inflammation, belly pain. Cats are extra sensitive to essential oils.",
                    emergencyAdvice = "Citrus fruits are unsuitable for pets! Offer fresh water and monitor for vomiting if eaten.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Schmerzmittel & Medikamente
            q.contains("ibuprofen") || q.contains("paracetamol") || q.contains("aspirin") ||
                q.contains("diclofenac") || q.contains("voltaren") || q.contains("tablette") ||
                q.contains("tylenol") || q.contains("acetaminophen") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_med_$q",
                    nameGerman = "Einschätzung für „$query“ (Menschliches Medikament)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Nichtsteroidale Antirheumatika (NSAR) / Paracetamol",
                    symptoms = "Schwere Magengeschwüre, Magenblutungen, akutes Nieren- und Leberversagen, Methämoglobinämie.",
                    emergencyAdvice = "HÖCHSTE NOTSTUFE: Menschliche Schmerzmittel sind für Hunde und Katzen in geringsten Dosen tödlich! Sofort mit Verpackung zur nächsten Tierklinik!"
                ) else ToxicFoodItem(
                    id = "eval_med_$q",
                    nameGerman = "Assessment for \"$query\" (Human medication)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "NSAIDs / acetaminophen (paracetamol)",
                    symptoms = "Severe stomach ulcers, bleeding, acute kidney/liver failure, methemoglobinemia.",
                    emergencyAdvice = "EXTREME EMERGENCY: Human painkillers can be fatal in tiny doses! Bring the packaging and go to an emergency vet immediately!",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Giftige Zimmerpflanzen
            q.contains("monstera") || q.contains("efeu") || q.contains("ficus") ||
                q.contains("dieffenbach") || q.contains("philodendron") || q.contains("weihnachtsstern") ||
                q.contains("lily") || q.contains("lilie") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_plant_$q",
                    nameGerman = "Einschätzung für „$query“ (Giftige Zimmerpflanze)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Unlösliche Calciumoxalat-Nadeln (Raphiden) & toxischer Pflanzensaft",
                    symptoms = "Brennende Schmerzen in Maul und Rachen, Schwellung von Zunge und Atemwegen, extremes Speicheln, Schlucknot.",
                    emergencyAdvice = "Pflanzenreste sofort aus dem Maul entfernen! Maul vorsichtig mit Wasser ausspülen und Notfall-Tierarzt anrufen."
                ) else ToxicFoodItem(
                    id = "eval_plant_$q",
                    nameGerman = "Assessment for \"$query\" (Toxic houseplant)",
                    appliesTo = null,
                    level = ToxicityLevel.TOXIC,
                    toxicAgent = "Insoluble calcium oxalate crystals / toxic plant sap",
                    symptoms = "Burning pain in mouth and throat, swelling of tongue/airways, heavy drooling.",
                    emergencyAdvice = "Remove plant pieces carefully, rinse mouth gently with water, and call an emergency vet immediately.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Fast Food, Salami, stark gewürzt
            q.contains("pizza") || q.contains("doener") || q.contains("burger") ||
                q.contains("pommes") || q.contains("salami") || q.contains("currywurst") ||
                q.contains("chips") || q.contains("salzstange") || q.contains("chili") ||
                q.contains("fries") || q.contains("fastfood") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_fastfood_$q",
                    nameGerman = "Einschätzung für „$query“ (Stark gewürztes Fertiggericht / Fast Food)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Übermäßiges Salz, Fett, Zwiebel-/Knoblauchpulver & scharfe Gewürze",
                    symptoms = "Fast Food führt durch hohen Fett- und Salzgehalt zu Magenreizung, Erbrechen, Magenkrämpfen und Durchfall.",
                    emergencyAdvice = "Nicht für Haustiere geeignet! Wenn das Tier davon gefressen hat, Wasser bereitstellen und auf Erbrechen/Bauchschmerzen achten."
                ) else ToxicFoodItem(
                    id = "eval_fastfood_$q",
                    nameGerman = "Assessment for \"$query\" (Heavily seasoned / Fast food)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Excess salt, fat, onion/garlic powder & hot spices",
                    symptoms = "High fat and salt cause stomach irritation, vomiting, cramps, and diarrhea.",
                    emergencyAdvice = "Unsuitable for pets! Provide fresh water and watch for vomiting or belly pain.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Süßigkeiten, Zucker
            q.contains("gummibaer") || q.contains("bonbon") || q.contains("kuchen") ||
                q.contains("torte") || q.contains("zucker") || q.contains("keks") ||
                q.contains("candy") || q.contains("cookie") || q.contains("cake") || q.contains("sugar") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_sweets_$q",
                    nameGerman = "Einschätzung für „$query“ (Süßwaren / Zucker)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Hoher Zuckergehalt & mögliches verstecktes Xylit",
                    symptoms = "Magen-Darm-Verstimmung, Karies, Fettleibigkeit. Wenn zuckerfrei: höchste Xylit-Gefahr!",
                    emergencyAdvice = "Verpackung auf Xylitol / E967 prüfen! Normale zuckerhaltige Süßigkeiten meiden."
                ) else ToxicFoodItem(
                    id = "eval_sweets_$q",
                    nameGerman = "Assessment for \"$query\" (Sweets / Sugar)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "High sugar & risk of hidden xylitol",
                    symptoms = "GI upset, dental decay, weight gain. If sugar-free: extreme xylitol risk for dogs!",
                    emergencyAdvice = "Check the label for xylitol / E967 immediately! Avoid sugary human treats.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Milchprodukte
            q.contains("milch") || q.contains("sahne") || q.contains("kaese") ||
                q.contains("joghurt") || q.contains("butter") || q.contains("eiscreme") ||
                q.contains("milk") || q.contains("cheese") || q.contains("cream") || q.contains("yogurt") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_dairy_$q",
                    nameGerman = "Einschätzung für „$query“ (Milchprodukt)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Laktose (Milchzucker)",
                    symptoms = "Wässriger Durchfall, Blähungen und Bauchschmerzen bei laktoseintoleranten Tieren.",
                    emergencyAdvice = "Erwachsene Tiere vertragen normale Kuhmilch nicht. Nur laktosearme Produkte wie Hüttenkäse oder Magerquark in Maßen füttern."
                ) else ToxicFoodItem(
                    id = "eval_dairy_$q",
                    nameGerman = "Assessment for \"$query\" (Dairy product)",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Lactose (milk sugar)",
                    symptoms = "Watery diarrhea, gas, and abdominal cramps in lactose-intolerant pets.",
                    emergencyAdvice = "Adult pets rarely tolerate regular cow's milk. Only low-lactose options like plain cottage cheese in tiny amounts.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Getreide, Brot, Reis, Nudeln
            q.contains("reis") || q.contains("hafer") || q.contains("nudel") ||
                q.contains("brot") || q.contains("toast") || q.contains("kartoffel") ||
                q.contains("rice") || q.contains("oat") || q.contains("pasta") || q.contains("bread") || q.contains("potato") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_grain_$q",
                    nameGerman = "Einschätzung für „$query“ (Kohlenhydrat-Beilage)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Ungewürzt und gekocht unbedenklich",
                    symptoms = "Keine bei moderater Fütterung.",
                    emergencyAdvice = "Sicher in Maßen.",
                    safeServingTip = "Nur durchgegart und völlig ohne Salz, Zwiebeln oder Saucen als kleiner Schonkost-Zusatz füttern."
                ) else ToxicFoodItem(
                    id = "eval_grain_$q",
                    nameGerman = "Assessment for \"$query\" (Plain carbohydrate)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Safe when fully cooked and unseasoned",
                    symptoms = "None in moderate amounts.",
                    emergencyAdvice = "Safe in moderation.",
                    safeServingTip = "Serve plain and thoroughly cooked without salt, onions, or sauces.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Gekochtes Fleisch / Fisch
            q.contains("fleisch") || q.contains("huhn") || q.contains("haehnchen") ||
                q.contains("puten") || q.contains("rind") || q.contains("lachs") ||
                q.contains("fisch") || q.contains("chicken") || q.contains("turkey") || q.contains("beef") || q.contains("salmon") || q.contains("fish") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_meat_$q",
                    nameGerman = "Einschätzung für „$query“ (Mageres Fleisch / Fisch)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Ungewürzt und ohne Knochen/Gräten unbedenklich",
                    symptoms = "Keine.",
                    emergencyAdvice = "Völlig sicher.",
                    safeServingTip = "Gekocht, ungesalzen und ohne Knochen servieren. Beste Schonkost-Proteinquelle."
                ) else ToxicFoodItem(
                    id = "eval_meat_$q",
                    nameGerman = "Assessment for \"$query\" (Lean meat / fish)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Safe when plain and boneless",
                    symptoms = "None.",
                    emergencyAdvice = "Safe.",
                    safeServingTip = "Serve cooked, unsalted, and completely boneless.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Milde Früchte / Gemüse
            q.contains("beere") || q.contains("apfel") || q.contains("birne") ||
                q.contains("gurke") || q.contains("moehre") || q.contains("karotte") ||
                q.contains("zucchini") || q.contains("kuerbis") || q.contains("salat") ||
                q.contains("berry") || q.contains("apple") || q.contains("pear") || q.contains("cucumber") || q.contains("carrot") || q.contains("pumpkin") -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_veg_$q",
                    nameGerman = "Einschätzung für „$query“ (Obst / Gemüse)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Kerne vorher entfernen",
                    symptoms = "Keine.",
                    emergencyAdvice = "Völlig sicher in Maßen.",
                    safeServingTip = "Gründlich waschen, schälen oder dünsten. Kerne und Stiele immer entfernen."
                ) else ToxicFoodItem(
                    id = "eval_veg_$q",
                    nameGerman = "Assessment for \"$query\" (Fruit / vegetable)",
                    appliesTo = null,
                    level = ToxicityLevel.SAFE,
                    toxicAgent = "Remove seeds/pits first",
                    symptoms = "None.",
                    emergencyAdvice = "Safe in moderation.",
                    safeServingTip = "Wash thoroughly and remove all seeds, cores, and stems.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }

            // Fallback
            else -> {
                if (isGerman) ToxicFoodItem(
                    id = "eval_generic_$q",
                    nameGerman = "Allgemeine Einschätzung für „$query“",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Unbekanntes Nahrungsmittel / Ungeprüfte Verträglichkeit",
                    symptoms = "Magen-Darm-Irritationen (Erbrechen, Durchfall), Blähungen oder Futterunverträglichkeiten möglich.",
                    emergencyAdvice = "Tierärztliche Grundregel: Füttere keine unbekannten oder stark verarbeiteten menschlichen Speisen. Halte dich an bewährte Schonkost (z. B. gekochtes Hühnerfilet mit Karottenbrei oder Reis).",
                    safeServingTip = "Prüfe die Packungsbeilage immer auf verstecktes Xylit (Birkenzucker), Zwiebel-/Knoblauchpulver, Salz und Schärfe."
                ) else ToxicFoodItem(
                    id = "eval_generic_$q",
                    nameGerman = "General assessment for \"$query\"",
                    appliesTo = null,
                    level = ToxicityLevel.CAUTION,
                    toxicAgent = "Unverified food / unknown tolerance",
                    symptoms = "GI upset (vomiting, diarrhea), gas, or intolerance may occur.",
                    emergencyAdvice = "Veterinary rule of thumb: do not feed unknown or heavily processed human foods. Stick to proven bland basics (e.g. plain boiled chicken with white rice or carrot purée).",
                    safeServingTip = "Always check ingredient labels for hidden xylitol, onion/garlic powder, salt, and spices.",
                    sourceLabel = "General reference guide",
                    lastReviewed = "Editorial summary",
                    reviewStatus = "Not a substitute for a vet"
                )
            }
        }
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

    // Veterinary Calorie & Daily Portion Calculator
    data class CalorieRequirement(
        val rerKcal: Int,
        val totalDailyKcal: Int,
        val dryFoodGrams: Int,
        val wetFoodGrams: Int
    )

    fun calculateDailyNutrition(
        species: PetSpecies,
        weightKg: Double,
        activityFactor: Double
    ): CalorieRequirement {
        if (weightKg <= 0.1) return CalorieRequirement(0, 0, 0, 0)
        val rer = 70.0 * weightKg.pow(0.75)
        val dailyKcal = (rer * activityFactor).toInt()

        val dryGrams = (dailyKcal / 3.6).toInt()
        val wetGrams = (dailyKcal / 0.9).toInt()

        return CalorieRequirement(
            rerKcal = rer.toInt(),
            totalDailyKcal = dailyKcal,
            dryFoodGrams = dryGrams,
            wetFoodGrams = wetGrams
        )
    }
}
