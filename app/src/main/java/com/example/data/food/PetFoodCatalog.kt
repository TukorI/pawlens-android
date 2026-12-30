package com.example.data.food

import com.example.model.PetSpecies
import kotlin.math.roundToInt

data class BrandFoodItem(
    val id: String,
    val brand: String,
    val productName: String,
    val species: PetSpecies,
    val foodType: String, // "Trockenfutter", "Nassfutter", "Halbfeucht"
    val kcalPer100g: Double,
    val proteinPercent: Double? = null,
    val fatPercent: Double? = null,
    val notes: String = ""
) {
    val displayName: String
        get() = "$brand – $productName"
}

/**
 * Kuratierter Offline-Futterkatalog beliebter Marken im DACH-Raum (Hund & Katze)
 * sowie FEDIAF-Rechner zur Berechnung der umsetzbaren Energie (ME, kcal/100g)
 * aus den analytischen Bestandteilen (Rohprotein, Rohfett, Rohfaser, Rohasche, Feuchte).
 *
 * Hinweis: Energieangaben sind typische Richtwerte laut Herstellerdeklaration / FEDIAF-Formel;
 * Rezepturen können sich ändern – im Zweifel immer den Aufdruck der aktuellen Packung prüfen.
 */
object PetFoodCatalog {

    val items: List<BrandFoodItem> = listOf(
        // === HUND: TROCKENFUTTER ===
        BrandFoodItem(
            id = "dog_josera_sensiplus",
            brand = "Josera",
            productName = "SensiPlus (Geflügel & Reis)",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 366.0,
            proteinPercent = 24.0,
            fatPercent = 12.0,
            notes = "Gut verträglich für sensible Hunde, moderater Fettgehalt"
        ),
        BrandFoodItem(
            id = "dog_josera_festival",
            brand = "Josera",
            productName = "Festival (Geflügel & Lachs)",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 382.0,
            proteinPercent = 26.0,
            fatPercent = 16.0,
            notes = "Mit Soßenpulver, für normale bis aktive Hunde"
        ),
        BrandFoodItem(
            id = "dog_josera_light_vital",
            brand = "Josera",
            productName = "Light & Vital",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 317.0,
            proteinPercent = 29.0,
            fatPercent = 7.5,
            notes = "Kalorienreduziert zur Gewichtskontrolle"
        ),
        BrandFoodItem(
            id = "dog_wolfsblut_wild_duck",
            brand = "Wolfsblut",
            productName = "Wild Duck Adult",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 355.0,
            proteinPercent = 21.0,
            fatPercent = 9.0,
            notes = "Getreidefrei mit Ente und Kartoffel"
        ),
        BrandFoodItem(
            id = "dog_wolfsblut_cold_river",
            brand = "Wolfsblut",
            productName = "Cold River (Forelle & Lachs)",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 348.0,
            proteinPercent = 18.0,
            fatPercent = 9.0,
            notes = "Getreidefrei, fischbasiert, moderater Proteingehalt"
        ),
        BrandFoodItem(
            id = "dog_royal_canin_medium",
            brand = "Royal Canin",
            productName = "Medium Adult",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 384.0,
            proteinPercent = 25.0,
            fatPercent = 14.0,
            notes = "Für mittelgroße Hunde (11–25 kg)"
        ),
        BrandFoodItem(
            id = "dog_royal_canin_mini",
            brand = "Royal Canin",
            productName = "Mini Adult",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 400.0,
            proteinPercent = 27.0,
            fatPercent = 16.0,
            notes = "Für kleine Hunde bis 10 kg"
        ),
        BrandFoodItem(
            id = "dog_royal_canin_maxi",
            brand = "Royal Canin",
            productName = "Maxi Adult",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 398.0,
            proteinPercent = 26.0,
            fatPercent = 17.0,
            notes = "Für große Hunde (26–44 kg)"
        ),
        BrandFoodItem(
            id = "dog_bosch_adult",
            brand = "Bosch",
            productName = "Adult Geflügel & Dinkel",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 364.0,
            proteinPercent = 21.5,
            fatPercent = 10.5,
            notes = "Weizenfrei, klassisches Alleinfutter"
        ),
        BrandFoodItem(
            id = "dog_happy_dog_naturcroq",
            brand = "Happy Dog",
            productName = "NaturCroq Rind & Reis",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 358.0,
            proteinPercent = 22.0,
            fatPercent = 9.0,
            notes = "Alltagsfutter für normal aktive Hunde"
        ),
        BrandFoodItem(
            id = "dog_platinum_chicken",
            brand = "Platinum",
            productName = "Adult Chicken (Halbfeucht)",
            species = PetSpecies.DOG,
            foodType = "Halbfeucht",
            kcalPer100g = 323.0,
            proteinPercent = 26.0,
            fatPercent = 16.0,
            notes = "19 % Restfeuchte, weiche Kroketten"
        ),
        BrandFoodItem(
            id = "dog_belcando_dinner",
            brand = "Belcando",
            productName = "Adult Dinner",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 368.0,
            proteinPercent = 23.0,
            fatPercent = 10.5,
            notes = "Für normal aktive erwachsene Hunde"
        ),
        BrandFoodItem(
            id = "dog_mera_pure_sensitive",
            brand = "Mera",
            productName = "Pure Sensitive Truthahn & Reis",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 360.0,
            proteinPercent = 22.0,
            fatPercent = 9.0,
            notes = "Single-Protein für ernährungssensible Hunde"
        ),
        BrandFoodItem(
            id = "dog_hills_medium",
            brand = "Hill's Science Plan",
            productName = "Adult Medium Huhn",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 372.0,
            proteinPercent = 21.1,
            fatPercent = 14.8,
            notes = "Ausgewogene Energie- und Mineralstoffdichte"
        ),
        BrandFoodItem(
            id = "dog_purina_proplan",
            brand = "Purina Pro Plan",
            productName = "Medium Adult Huhn",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 375.0,
            proteinPercent = 26.0,
            fatPercent = 16.0,
            notes = "Für mittelgroße erwachsene Hunde"
        ),
        BrandFoodItem(
            id = "dog_orijen_original",
            brand = "Orijen",
            productName = "Original Dog",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 394.0,
            proteinPercent = 38.0,
            fatPercent = 18.0,
            notes = "Sehr hoher Fleisch- und Proteingehalt, energiereich"
        ),
        BrandFoodItem(
            id = "dog_acana_prairie",
            brand = "Acana",
            productName = "Prairie Poultry",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 349.0,
            proteinPercent = 29.0,
            fatPercent = 17.0,
            notes = "Geflügelbasiert, für aktive Hunde"
        ),
        BrandFoodItem(
            id = "dog_real_nature_wilderness",
            brand = "Real Nature Wilderness",
            productName = "Pure Country (Huhn & Fisch)",
            species = PetSpecies.DOG,
            foodType = "Trockenfutter",
            kcalPer100g = 378.0,
            proteinPercent = 31.0,
            fatPercent = 17.0,
            notes = "Getreidefrei mit hohem Fleischanteil"
        ),

        // === HUND: NASSFUTTER ===
        BrandFoodItem(
            id = "dog_rinti_kennerfleisch",
            brand = "Rinti",
            productName = "Kennerfleisch Rind pur",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 115.0,
            proteinPercent = 11.0,
            fatPercent = 8.0,
            notes = "Klassische Fleischdose ohne Getreide"
        ),
        BrandFoodItem(
            id = "dog_rinti_sensible",
            brand = "Rinti",
            productName = "Sensible Lamm & Reis",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 102.0,
            proteinPercent = 9.0,
            fatPercent = 6.0,
            notes = "Leicht verdaulich für sensible Mägen"
        ),
        BrandFoodItem(
            id = "dog_animonda_grancarno",
            brand = "Animonda",
            productName = "GranCarno Original Adult Rind",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 105.0,
            proteinPercent = 11.0,
            fatPercent = 8.5,
            notes = "100 % frische fleischliche Zutaten, ohne Getreide"
        ),
        BrandFoodItem(
            id = "dog_terra_canis_klassik",
            brand = "Terra Canis",
            productName = "Klassik Rind mit Karotte & Apfel",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 96.0,
            proteinPercent = 8.6,
            fatPercent = 5.6,
            notes = "Lebensmittelqualität, moderater Kaloriengehalt"
        ),
        BrandFoodItem(
            id = "dog_lukullus_naturkost",
            brand = "Lukullus",
            productName = "Naturkost Geflügel & Lamm",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 108.0,
            proteinPercent = 10.6,
            fatPercent = 6.4,
            notes = "Kalt abgefüllt mit Kartoffeln und Leinöl"
        ),
        BrandFoodItem(
            id = "dog_wildes_land_rind",
            brand = "Wildes Land",
            productName = "Classic Rind pur",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 112.0,
            proteinPercent = 10.8,
            fatPercent = 6.7,
            notes = "Getreidefrei mit Distelöl"
        ),
        BrandFoodItem(
            id = "dog_mjamjam_huhn",
            brand = "MjAMjAM",
            productName = "Saftiges Huhn an Möhrchen (Hund)",
            species = PetSpecies.DOG,
            foodType = "Nassfutter",
            kcalPer100g = 109.0,
            proteinPercent = 11.0,
            fatPercent = 6.0,
            notes = "Monoprotein, hoher Fleischanteil"
        ),

        // === KATZE: TROCKENFUTTER ===
        BrandFoodItem(
            id = "cat_royal_canin_indoor",
            brand = "Royal Canin",
            productName = "Indoor 27",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 375.0,
            proteinPercent = 27.0,
            fatPercent = 13.0,
            notes = "Für ausgewachsene Wohnungskatzen"
        ),
        BrandFoodItem(
            id = "cat_royal_canin_sterilised",
            brand = "Royal Canin",
            productName = "Sterilised 37",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 363.0,
            proteinPercent = 37.0,
            fatPercent = 12.0,
            notes = "Für kastrierte Katzen zur Gewichtskontrolle"
        ),
        BrandFoodItem(
            id = "cat_josera_culinesse",
            brand = "Josera",
            productName = "Culinesse (Geflügel & Lachs)",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 373.0,
            proteinPercent = 31.0,
            fatPercent = 13.0,
            notes = "Für wählerische erwachsene Katzen"
        ),
        BrandFoodItem(
            id = "cat_josera_leger",
            brand = "Josera",
            productName = "Léger (Kastriert / Light)",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 345.0,
            proteinPercent = 35.0,
            fatPercent = 10.0,
            notes = "Reduzierte Energie für weniger aktive Wohnungskatzen"
        ),
        BrandFoodItem(
            id = "cat_sanabelle_adult",
            brand = "Sanabelle",
            productName = "Adult Geflügel",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 390.0,
            proteinPercent = 31.0,
            fatPercent = 16.0,
            notes = "Ohne glutenhaltiges Getreide"
        ),
        BrandFoodItem(
            id = "cat_hills_adult_huhn",
            brand = "Hill's Science Plan",
            productName = "Feline Adult Huhn",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 416.0,
            proteinPercent = 32.3,
            fatPercent = 20.5,
            notes = "Energiereich, kleine Portionierung beachten"
        ),
        BrandFoodItem(
            id = "cat_purina_one_sterilcat",
            brand = "Purina ONE",
            productName = "Sterilcat Rind",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 366.0,
            proteinPercent = 37.0,
            fatPercent = 13.0,
            notes = "Angepasstes Protein-Fett-Verhältnis für kastrierte Katzen"
        ),
        BrandFoodItem(
            id = "cat_leonardo_complete",
            brand = "Leonardo",
            productName = "Adult Complete 32/16",
            species = PetSpecies.CAT,
            foodType = "Trockenfutter",
            kcalPer100g = 398.0,
            proteinPercent = 32.0,
            fatPercent = 16.0,
            notes = "Für normal aktive Katzen ab 1 Jahr"
        ),

        // === KATZE: NASSFUTTER ===
        BrandFoodItem(
            id = "cat_animonda_carny",
            brand = "Animonda",
            productName = "Carny Adult Rind & Huhn",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 104.0,
            proteinPercent = 11.5,
            fatPercent = 6.5,
            notes = "Getreide- und zuckerfrei, hoher Fleischanteil"
        ),
        BrandFoodItem(
            id = "cat_mjamjam_huhn",
            brand = "MjAMjAM",
            productName = "Saftiges Huhn an Möhrchen",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 98.0,
            proteinPercent = 11.5,
            fatPercent = 5.5,
            notes = "Sehr hoher Fleischanteil, getreide- und zuckerfrei"
        ),
        BrandFoodItem(
            id = "cat_macs_gefluegel",
            brand = "MAC's",
            productName = "Cat Geflügel & Cranberry",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 99.0,
            proteinPercent = 10.6,
            fatPercent = 5.6,
            notes = "Getreidefrei, beliebtes Alleinfutter"
        ),
        BrandFoodItem(
            id = "cat_catz_finefood",
            brand = "Catz Finefood",
            productName = "Classic Nr. 3 Geflügel",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 103.0,
            proteinPercent = 11.0,
            fatPercent = 5.9,
            notes = "Hochwertige Paté mit Taurin, ohne Zuckerzusatz"
        ),
        BrandFoodItem(
            id = "cat_granatapet_delicatessen",
            brand = "GranataPet",
            productName = "DeliCATessen Kalb & Kaninchen",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 101.0,
            proteinPercent = 10.2,
            fatPercent = 6.2,
            notes = "Mit Granatapfelkernen und Lachsöl"
        ),
        BrandFoodItem(
            id = "cat_bozita_gelee",
            brand = "Bozita",
            productName = "Häppchen in Gelee Hühnchen",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 78.0,
            proteinPercent = 8.5,
            fatPercent = 4.5,
            notes = "Kalorienärmer durch höheren Feuchteanteil (83 %)"
        ),
        BrandFoodItem(
            id = "cat_grau_schlemmer",
            brand = "Grau",
            productName = "Schlemmertöpfchen Geflügel & Seefisch",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 102.0,
            proteinPercent = 10.5,
            fatPercent = 5.5,
            notes = "Getreidefrei, hoher Fleischanteil"
        ),
        BrandFoodItem(
            id = "cat_sheba_pastete",
            brand = "Sheba",
            productName = "Classics Pastete Geflügel",
            species = PetSpecies.CAT,
            foodType = "Nassfutter",
            kcalPer100g = 85.0,
            proteinPercent = 9.5,
            fatPercent = 4.5,
            notes = "Klassische Schale (85 g)"
        )
    )

    fun search(
        query: String,
        species: PetSpecies? = null,
        foodType: String? = null,
        isGerman: Boolean = true
    ): List<BrandFoodItem> {
        val q = query.trim().lowercase()
        return items.filter { item ->
            val speciesMatch = species == null || item.species == species
            val typeMatch = foodType == null || item.foodType.equals(foodType, ignoreCase = true)
            val localizedType = PetFoodCatalogEnglishData.localizeFoodType(item.foodType, isGerman)
            val localizedNotes = PetFoodCatalogEnglishData.localizeNotes(item.notes, isGerman)
            val queryMatch = q.isEmpty() ||
                item.brand.lowercase().contains(q) ||
                item.productName.lowercase().contains(q) ||
                item.foodType.lowercase().contains(q) ||
                localizedType.lowercase().contains(q) ||
                item.notes.lowercase().contains(q) ||
                localizedNotes.lowercase().contains(q)
            speciesMatch && typeMatch && queryMatch
        }
    }

    /**
     * Berechnet die geschätzte umsetzbare Energie (ME in kcal/100g) aus den gesetzlichen
     * analytischen Bestandteilen einer Futterpackung nach modifizierten Atwater-Faktoren (FEDIAF/NRC):
     *   NFE (Kohlenhydrate) = max(0, 100 - Rohprotein - Rohfett - Rohfaser - Rohasche - Feuchte)
     *   ME = 3.5 * Rohprotein + 8.5 * Rohfett + 3.5 * NFE
     */
    fun estimateKcalPer100gFromAnalytics(
        proteinPercent: Double,
        fatPercent: Double,
        fiberPercent: Double = 2.0,
        ashPercent: Double = 2.5,
        moisturePercent: Double
    ): Double {
        val p = proteinPercent.coerceIn(0.0, 95.0)
        val f = fatPercent.coerceIn(0.0, 95.0)
        val fib = fiberPercent.coerceIn(0.0, 40.0)
        val ash = ashPercent.coerceIn(0.0, 25.0)
        val moist = moisturePercent.coerceIn(0.0, 95.0)
        val nfe = (100.0 - p - f - fib - ash - moist).coerceAtLeast(0.0)
        val me = (p * 3.5) + (f * 8.5) + (nfe * 3.5)
        return (me * 10.0).roundToInt() / 10.0
    }

    fun calculateDailyGrams(dailyKcal: Int, kcalPer100g: Double): Int {
        if (dailyKcal <= 0 || kcalPer100g <= 0.0 || !kcalPer100g.isFinite()) return 0
        return ((dailyKcal / kcalPer100g) * 100.0).roundToInt()
    }
}
