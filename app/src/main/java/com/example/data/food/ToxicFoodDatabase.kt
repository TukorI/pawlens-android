package com.example.data.food

import com.example.model.PetSpecies
import com.example.model.ToxicFoodItem
import com.example.model.ToxicityLevel
import kotlin.math.pow

object ToxicFoodDatabase {

    val items = listOf(
        ToxicFoodItem(
            id = "xylit",
            nameGerman = "Xylit / Birkenzucker (E967)",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Zuckeralkohol Xylitol",
            symptoms = "Extremer Insulinausstoß innerhalb von 15-30 Min: Zittern, Taumeln, Krämpfe, Koma, akutes Leberversagen.",
            emergencyAdvice = "SOFORT Notfall-Tierarzt aufsuchen! Schon 0,1g/kg Körpergewicht können für einen Hund tödlich sein (oft in zuckerfreien Kaugummis, Zahnpasta oder Diät-Backwaren enthalten)."
        ),
        ToxicFoodItem(
            id = "schokolade",
            nameGerman = "Schokolade & Kakao",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Theobromin & Koffein",
            symptoms = "Herzrasen, Hecheln, Hyperaktivität, Erbrechen, Muskelkrämpfe, Herzstillstand.",
            emergencyAdvice = "Tierarzt anrufen! Faustregel: Je dunkler die Schokolade, desto tödlicher. 60g Zartbitterschokolade können für einen 10kg Hund bereits lebensgefährlich sein."
        ),
        ToxicFoodItem(
            id = "weintrauben",
            nameGerman = "Weintrauben & Rosinen",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Weinsäure / Tartarsäure",
            symptoms = "Erbrechen innerhalb weniger Stunden, Apathie, Durchfall, akutes tödliches Nierenversagen nach 24-48 Stunden.",
            emergencyAdvice = "Sofort zum Tierarzt! Es gibt keine bekannte sichere Dosis; manche Hunde reagieren schon auf wenige einzelne Rosinen extrem empfindlich."
        ),
        ToxicFoodItem(
            id = "lilien",
            nameGerman = "Lilien (Blumen & Vasenwasser)",
            appliesTo = PetSpecies.CAT,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Lilien-Toxine (wasserlöslich)",
            symptoms = "Speicheln, Erbrechen, Fressunlust, irreversible Nierenzerstörung innerhalb von 36 Stunden.",
            emergencyAdvice = "HÖCHSTE NOTSTUFE FÜR KATZEN: Selbst das Ablecken von Blütenstaub vom Fell oder Trinken aus der Blumenvase führt oft zum Tod. Katze sofort in die Tierklinik bringen!"
        ),
        ToxicFoodItem(
            id = "zwiebeln",
            nameGerman = "Zwiebeln, Knoblauch & Lauch",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "N-Propyldisulfid & Alliin",
            symptoms = "Zerstört rote Blutkörperchen (hämolytische Anämie): blasse Schleimhäute, Kurzatmigkeit, rotbrauner Urin, Schwäche.",
            emergencyAdvice = "Gilt roh, gekocht, gebraten und getrocknet (auch in Brühwürfeln oder Babynahrung!). Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "macadamia",
            nameGerman = "Macadamia-Nüsse",
            appliesTo = PetSpecies.DOG,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Unbekanntes Neurotoxin",
            symptoms = "Hinterhandlähmung, Zittern, Fieber, Erbrechen, Gehbehinderung 6-24 Stunden nach Verzehr.",
            emergencyAdvice = "Tierarzt anrufen. Die Symptome klingen mit intensivmedizinischer Unterstützung meist nach 48h ab."
        ),
        ToxicFoodItem(
            id = "avocado",
            nameGerman = "Avocado",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Persin & Erstickungsgefahr durch Kern",
            symptoms = "Herzmuskelnekrose, Atemnot, Wasseransammlung in der Lunge, Magen-Darm-Entzündung.",
            emergencyAdvice = "Fruchtfleisch, Schale und Kern sind giftig. Sofort Tierarzt aufsuchen."
        ),
        ToxicFoodItem(
            id = "alkohol",
            nameGerman = "Alkohol & Bier / Wein",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Ethanol",
            symptoms = "Desorientierung, Atemdepression, Unterkühlung, Koma, Herzstillstand.",
            emergencyAdvice = "Haustiere können Alkohol in der Leber kaum abbauen. Notdienst rufen!"
        ),
        ToxicFoodItem(
            id = "hefeteig",
            nameGerman = "Roher Hefeteig",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Gärungs-Ethanol & Magendehnung",
            symptoms = "Teig quillt im Magen auf: Magendrehung, Atemnot, Alkoholvergiftung.",
            emergencyAdvice = "Notfall-Klinik aufsuchen."
        ),
        ToxicFoodItem(
            id = "schweinefleisch_roh",
            nameGerman = "Rohes Schweinefleisch",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Aujeszky-Virus (Pseudowut)",
            symptoms = "Tobsucht, extremer Juckreiz, Lähmungen. Für Hunde und Katzen verläuft die Infektion ausnahmslos tödlich innerhalb von 48h.",
            emergencyAdvice = "Niemals rohes Schweine- oder Wildschweinfleisch füttern! Gekocht ist es unbedenklich."
        ),
        ToxicFoodItem(
            id = "ibuprofen_paracetamol",
            nameGerman = "Ibuprofen & Paracetamol (Medikamente)",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Human-Schmerzmittel (NSAR / Paracetamol)",
            symptoms = "Erbrechen, Magengeschwüre, Nierenversagen, schwere Leberschäden; bei Katzen zerstört Paracetamol die roten Blutkörperchen bereits in kleinsten Mengen.",
            emergencyAdvice = "NOTFALL: Niemals menschliche Schmerzmittel verabreichen! Bei versehentlicher Aufnahme sofort Packung sichern und Tierklinik anrufen."
        ),
        ToxicFoodItem(
            id = "koffein",
            nameGerman = "Kaffee, Tee & Energy Drinks",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Koffein & Theophyllin",
            symptoms = "Unruhe, starkes Hecheln, Herzrasen, Zittern, Krampfanfälle, Herzrhythmusstörungen.",
            emergencyAdvice = "Schon geringe Mengen Kaffeesatz oder Energy Drinks können gefährlich sein. Umgehend Tierarzt kontaktieren."
        ),
        ToxicFoodItem(
            id = "zimmerpflanzen_araceae",
            nameGerman = "Monstera, Dieffenbachia & Philodendron",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Unlösliche Calciumoxalat-Kristalle",
            symptoms = "Starkes Brennen und Schwellung im Maul, Speicheln, Schluckbeschwerden, Erbrechen, Atemnot bei starker Schwellung.",
            emergencyAdvice = "Giftige Zimmerpflanzen außerhalb der Reichweite aufstellen. Bei Symptomen sofort Tierarzt anrufen."
        ),
        ToxicFoodItem(
            id = "weihnachtsstern",
            nameGerman = "Weihnachtsstern (Poinsettia)",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Reizender Milchsaft (Diterpenester)",
            symptoms = "Schleimhautreizung, Speicheln, Erbrechen, selten Durchfall.",
            emergencyAdvice = "Meist milder als oft befürchtet, aber besonders für Katzen und kleine Hunde unangenehm – Kontakt vermeiden und bei Beschwerden Tierarzt fragen."
        ),
        ToxicFoodItem(
            id = "kartoffeln_roh",
            nameGerman = "Rohe Kartoffeln & grüne Tomaten",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Solanin (Nachtschattengift)",
            symptoms = "Erbrechen, Durchfall, Apathie, Koordinationsstörungen, verlangsamter Puls.",
            emergencyAdvice = "Grüne Stellen, Triebe, Schalen und rohes Kochwasser meiden. Gut gekochte Kartoffeln ohne Salz sind hingegen meist verträglich."
        ),
        ToxicFoodItem(
            id = "steinobstkerne",
            nameGerman = "Kirsch-, Pfirsich- & Pflaumenkerne",
            appliesTo = null,
            level = ToxicityLevel.TOXIC,
            toxicAgent = "Amygdalin (Blausäure) & Darmverschlussgefahr",
            symptoms = "Zerkaute Kerne setzen Blausäure frei (Atemnot, Krämpfe); verschluckte Kerne können einen Darmverschluss auslösen.",
            emergencyAdvice = "Kerne immer restlos entfernen. Bei Verschlucken größerer Kerne Tierarzt konsultieren."
        ),
        ToxicFoodItem(
            id = "milch",
            nameGerman = "Kuhmilch & Sahne",
            appliesTo = null,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Laktose (Milchzucker)",
            symptoms = "Starker wässriger Durchfall, Blähungen, Bauchkrämpfe.",
            emergencyAdvice = "Erwachsene Katzen und Hunde besitzen kaum Laktase. Besser laktosefreie Katzenmilch oder Ziegenmilch verwenden.",
            safeServingTip = "Hüttenkäse oder Magerquark in kleinen Mengen wird wegen des geringen Laktosegehalts meist gut vertragen."
        ),
        ToxicFoodItem(
            id = "thunfisch",
            nameGerman = "Dosen-Thunfisch (Menschen)",
            appliesTo = PetSpecies.CAT,
            level = ToxicityLevel.CAUTION,
            toxicAgent = "Quecksilber & Salzgehalt",
            symptoms = "Bei häufiger Fütterung Mangel an Vitamin E (Gelbfettkrankheit) und Schwermetallbelastung.",
            emergencyAdvice = "Nur selten als Leckerli in eigenem Saft ohne Salz und Öl anbieten.",
            safeServingTip = "Spezielle Katzenthunfisch-Dosen mit Taurin bevorzugen."
        ),
        ToxicFoodItem(
            id = "karotten",
            nameGerman = "Möhren / Karotten",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine",
            symptoms = "Keine - hervorragender Snack!",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "Rohe Karotten reinigen die Zähne von Hunden. Gekochte Karotten (z.B. Morosche Karottensuppe) sind das beste Naturheilmittel bei akutem Durchfall."
        ),
        ToxicFoodItem(
            id = "apfel",
            nameGerman = "Äpfel (ohne Kerngehäuse)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Apfelkerne enthalten Spuren von Blausäure (Kerne entfernen)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher, solange das Kerngehäuse entfernt wird.",
            safeServingTip = "Liefert wertvolles Pektin für eine gesunde Darmflora und frischen Atem."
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
            safeServingTip = "Superfood für Seniortiere: Vollgepackt mit Antioxidantien und Vitamin C für das Gehirn."
        ),
        ToxicFoodItem(
            id = "huhn_gekocht",
            nameGerman = "Gekochtes Hühnchen (ohne Knochen & Gewürze)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Gekochte Knochen splittern lebensgefährlich (Knochen immer entfernen!)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher als reines Fleisch.",
            safeServingTip = "Die klassische Schonkost bei Magen-Darm-Verstimmungen: 2/3 Hühnchenbrust + 1/3 weich gekochter Reis."
        ),
        ToxicFoodItem(
            id = "kuerbis",
            nameGerman = "Kürbis (gekocht)",
            appliesTo = null,
            level = ToxicityLevel.SAFE,
            toxicAgent = "Keine (aus Speisekürbissen, keine bitteren Zierkürbisse)",
            symptoms = "Keine.",
            emergencyAdvice = "Völlig sicher.",
            safeServingTip = "1 Esslöffel Kürbispüree reguliert sowohl Durchfall als auch Verstopfung bei Hunden und Katzen auf natürliche Weise."
        )
    )

    fun search(query: String, species: PetSpecies?): List<ToxicFoodItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val matchesSpecies = species == null || item.appliesTo == null || item.appliesTo == species
            val matchesQuery = q.isEmpty() ||
                item.nameGerman.lowercase().contains(q) ||
                item.toxicAgent.lowercase().contains(q) ||
                item.symptoms.lowercase().contains(q)
            matchesSpecies && matchesQuery
        }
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
        activityFactor: Double // 1.2 (senior/castrated) to 2.0 (active/working)
    ): CalorieRequirement {
        if (weightKg <= 0.1) return CalorieRequirement(0, 0, 0, 0)
        // RER = 70 * (kg)^0.75
        val rer = 70.0 * weightKg.pow(0.75)
        val dailyKcal = (rer * activityFactor).toInt()

        // Standard average: Dry food ~ 360 kcal / 100g -> 3.6 kcal / g
        val dryGrams = (dailyKcal / 3.6).toInt()
        // Standard average: Wet food ~ 90 kcal / 100g -> 0.9 kcal / g
        val wetGrams = (dailyKcal / 0.9).toInt()

        return CalorieRequirement(
            rerKcal = rer.toInt(),
            totalDailyKcal = dailyKcal,
            dryFoodGrams = dryGrams,
            wetFoodGrams = wetGrams
        )
    }
}
