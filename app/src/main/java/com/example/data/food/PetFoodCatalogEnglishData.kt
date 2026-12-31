package com.example.data.food

internal object PetFoodCatalogEnglishData {
    fun normalizeFoodType(type: String): String {
        return when (type.trim().lowercase()) {
            "trockenfutter", "dry food", "dry" -> "Trockenfutter"
            "nassfutter", "wet food", "wet" -> "Nassfutter"
            "halbfeucht", "semi-moist", "semimoist" -> "Halbfeucht"
            "snack", "snacks", "treat", "treats" -> "Snack"
            "barf", "raw", "raw (barf)" -> "BARF"
            else -> type.trim().ifEmpty { "Trockenfutter" }
        }
    }

    fun localizeFoodType(type: String, isGerman: Boolean): String {
        val canonical = normalizeFoodType(type)
        if (isGerman) return canonical
        return when (canonical) {
            "Trockenfutter" -> "Dry food"
            "Nassfutter" -> "Wet food"
            "Halbfeucht" -> "Semi-moist"
            "Snack" -> "Snack"
            "BARF" -> "Raw (BARF)"
            else -> canonical
        }
    }

    private val exactNoteTranslations: Map<String, String> = mapOf(
        "Gut verträglich für sensible Hunde, moderater Fettgehalt" to "Gentle for sensitive dogs, moderate fat",
        "Mit Soßenpulver, für normale bis aktive Hunde" to "With gravy powder, for normal to active dogs",
        "Kalorienreduziert zur Gewichtskontrolle" to "Reduced-calorie formula for weight control",
        "Getreidefrei mit Ente und Kartoffel" to "Grain-free with duck and potato",
        "Getreidefrei, fischbasiert, moderater Proteingehalt" to "Grain-free, fish-based, moderate protein",
        "Für mittelgroße Hunde (11–25 kg)" to "For medium dogs (11–25 kg)",
        "Für kleine Hunde bis 10 kg" to "For small dogs up to 10 kg",
        "Für große Hunde (26–44 kg)" to "For large dogs (26–44 kg)",
        "Weizenfrei, klassisches Alleinfutter" to "Wheat-free, classic complete food",
        "Alltagsfutter für normal aktive Hunde" to "Everyday food for normally active dogs",
        "19 % Restfeuchte, weiche Kroketten" to "19% moisture, soft kibbles",
        "Für normal aktive erwachsene Hunde" to "For normally active adult dogs",
        "Single-Protein für ernährungssensible Hunde" to "Single protein for food-sensitive dogs",
        "Ausgewogene Energie- und Mineralstoffdichte" to "Balanced energy and mineral density",
        "Für mittelgroße erwachsene Hunde" to "For medium adult dogs",
        "Sehr hoher Fleisch- und Proteingehalt, energiereich" to "Very high meat & protein content, energy-dense",
        "Geflügelbasiert, für aktive Hunde" to "Poultry-based, for active dogs",
        "Getreidefrei mit hohem Fleischanteil" to "Grain-free with high meat content",
        "Klassische Fleischdose ohne Getreide" to "Classic grain-free meat can",
        "Leicht verdaulich für sensible Mägen" to "Easily digestible for sensitive stomachs",
        "100 % frische fleischliche Zutaten, ohne Getreide" to "100% fresh meat ingredients, grain-free",
        "Lebensmittelqualität, moderater Kaloriengehalt" to "Human-grade ingredients, moderate calories",
        "Kalt abgefüllt mit Kartoffeln und Leinöl" to "Cold-filled with potatoes and linseed oil",
        "Getreidefrei mit Distelöl" to "Grain-free with safflower oil",
        "Monoprotein, hoher Fleischanteil" to "Single protein, high meat content",
        "Für ausgewachsene Wohnungskatzen" to "For adult indoor cats",
        "Für kastrierte Katzen zur Gewichtskontrolle" to "For neutered cats, weight control",
        "Für wählerische erwachsene Katzen" to "For picky adult cats",
        "Reduzierte Energie für weniger aktive Wohnungskatzen" to "Reduced calories for less active indoor cats",
        "Ohne glutenhaltiges Getreide" to "Free from gluten-containing grains",
        "Energiereich, kleine Portionierung beachten" to "Energy-dense, watch portion sizes",
        "Angepasstes Protein-Fett-Verhältnis für kastrierte Katzen" to "Adapted protein-to-fat ratio for neutered cats",
        "Für normal aktive Katzen ab 1 Jahr" to "For normally active cats aged 1+ year",
        "Getreide- und zuckerfrei, hoher Fleischanteil" to "Grain- and sugar-free, high meat content",
        "Sehr hoher Fleischanteil, getreide- und zuckerfrei" to "Very high meat content, grain- and sugar-free",
        "Getreidefrei, beliebtes Alleinfutter" to "Grain-free, popular complete food",
        "Hochwertige Paté mit Taurin, ohne Zuckerzusatz" to "High-quality pâté with taurine, no added sugar",
        "Mit Granatapfelkernen und Lachsöl" to "With pomegranate seeds and salmon oil",
        "Kalorienärmer durch höheren Feuchteanteil (83 %)" to "Lower calorie due to higher moisture (83%)",
        "Getreidefrei, hoher Fleischanteil" to "Grain-free, high meat content",
        "Klassische Schale (85 g)" to "Classic tray (85 g)"
    )

    fun localizeNotes(notes: String, isGerman: Boolean): String {
        if (isGerman || notes.isBlank()) return notes
        exactNoteTranslations[notes.trim()]?.let { return it }
        return notes
            .replace("Getreidefrei", "Grain-free")
            .replace("Hoher Fleischanteil", "High meat content")
            .replace("Sehr gut verträglich", "Very well tolerated")
            .replace("Nassfutter", "wet food")
            .replace("Trockenfutter", "dry food")
            .replace("Hunde", "dogs")
            .replace("Katzen", "cats")
    }
}
