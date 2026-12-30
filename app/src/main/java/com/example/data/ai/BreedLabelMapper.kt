package com.example.data.ai

import com.example.data.breed.BreedDatabase
import com.example.data.breed.BreedInfo
import com.example.model.PetSpecies

/**
 * Maps common English class labels from Stanford Dogs (120 classes),
 * Oxford-IIIT Pet (37 classes), and ImageNet to German BreedDatabase entries.
 */
object BreedLabelMapper {

    private val aliasToBreedId: Map<String, String> = mapOf(
        "cockapoo" to "cockapoo",
        "cocker spaniel" to "cocker_spaniel",
        "english cocker spaniel" to "cocker_spaniel",
        "cocker" to "cocker_spaniel",
        "poodle" to "pudel",
        "toy poodle" to "pudel",
        "miniature poodle" to "pudel",
        "standard poodle" to "pudel",
        "pudel" to "pudel",
        "golden retriever" to "golden_retriever",
        "labrador retriever" to "labrador_retriever",
        "labrador" to "labrador_retriever",
        "german shepherd" to "schaeferhund",
        "german shepherd dog" to "schaeferhund",
        "dsh" to "schaeferhund",
        "french bulldog" to "franz_bulldogge",
        "frenchie" to "franz_bulldogge",
        "beagle" to "beagle",
        "border collie" to "border_collie",
        "australian shepherd" to "australian_shepherd",
        "aussie" to "australian_shepherd",
        "dachshund" to "dackel",
        "teckel" to "dackel",
        "dackel" to "dackel",
        "rottweiler" to "rottweiler",
        "siberian husky" to "husky",
        "husky" to "husky",
        "pug" to "mops",
        "mops" to "mops",
        "yorkshire terrier" to "yorkshire_terrier",
        "jack russell terrier" to "jack_russell",
        "jack russell" to "jack_russell",
        "shih tzu" to "shih_tzu",
        "chihuahua" to "chihuahua",
        "boxer" to "boxer",
        "bernese mountain dog" to "berner_sennenhund",
        "maine coon" to "maine_coon",
        "british shorthair" to "britisch_kurzhaar",
        "bkh" to "britisch_kurzhaar",
        "european shorthair" to "europaeisch_kurzhaar",
        "domestic shorthair" to "europaeisch_kurzhaar",
        "europaeisch kurzhaar" to "europaeisch_kurzhaar",
        "ekh" to "europaeisch_kurzhaar",
        "ragdoll" to "ragdoll",
        "siamese" to "siam",
        "persian" to "perser",
        "bengal" to "bengal",
        "sphynx" to "sphynx",
        "scottish fold" to "scottish_fold",
        "russian blue" to "russisch_blau",
        "norwegian forest" to "norwegische_waldkatze",
        "birman" to "heilige_birma",
        "abyssinian" to "abessinier"
    )

    fun normalizeRawLabel(rawLabel: String): String {
        val withoutSynset = rawLabel.trim()
            .replace(Regex("^n\\d+[-_\\s]*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^\\d+\\s+"), "")
        return withoutSynset
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    fun matchBreed(rawLabel: String): BreedInfo? {
        val normalized = normalizeRawLabel(rawLabel)
        if (normalized.isBlank()) return null

        val directId = aliasToBreedId[normalized]
        if (directId != null) {
            BreedDatabase.breeds.firstOrNull { it.id == directId }?.let { return it }
        }

        val partialAlias = aliasToBreedId.entries
            .sortedByDescending { it.key.length }
            .firstOrNull { (alias, _) ->
                if (alias.length <= 4) {
                    Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(normalized)
                } else {
                    normalized.contains(alias)
                }
            }
            ?.value
        if (partialAlias != null) {
            BreedDatabase.breeds.firstOrNull { it.id == partialAlias }?.let { return it }
        }

        return BreedDatabase.findBreedByName(normalized)
    }

    fun looksLikeDog(rawLabel: String): Boolean {
        val norm = normalizeRawLabel(rawLabel)
        val matched = matchBreed(norm)
        if (matched != null) return matched.species == PetSpecies.DOG
        return listOf(
            "dog", "puppy", "hound", "retriever", "terrier", "spaniel", "poodle",
            "shepherd", "sheepdog", "collie", "bulldog", "husky", "malamute", "mastiff",
            "schnauzer", "pointer", "setter", "spitz", "corgi", "pembroke", "cardigan",
            "chihuahua", "beagle", "pug", "rottweiler", "boxer", "dachshund", "samoyed",
            "malinois", "doodle", "pomeranian", "bernese", "appenzeller", "entlebucher",
            "saint bernard", "doberman", "great dane", "akita", "shiba", "weimaraner",
            "vizsla", "whippet", "basset", "maltese", "pinscher", "chow", "newfoundland",
            "leonberg", "bichon", "pekingese", "papillon", "greyhound", "basenji",
            "borzoi", "kelpie", "kuvasz", "schipperke", "saluki", "brittany", "lhasa",
            "elkhound", "springer", "chesapeake", "komondor", "briard", "affenpinscher",
            "groenendael", "blenheim", "rhodesian", "ridgeback", "labrador", "golden",
            "bluetick", "redbone", "walker", "coonhound", "cairn", "norwich", "norfolk",
            "lakeland", "sealyham", "dandie", "bedlington", "kerry", "airedale", "tibetan",
            "clumber", "bouvier", "dalmatian", "boston bull", "pekinese", "mexican hairless",
            "brabancon", "griffon", "havanese", "keeshond", "japanese chin", "pyrenees",
            "wheaten", "eskimo", "fox", "deerhound", "wolfhound", "otterhound", "pit bull",
            "leonberger", "shorthaired", "wire haired", "soft coated", "flat coated",
            "curly coated", "scotch", "silky", "dingo", "dhole", "bernard", "dane"
        ).any { norm.contains(it) }
    }

    fun looksLikeCat(rawLabel: String): Boolean {
        val norm = normalizeRawLabel(rawLabel)
        val matched = matchBreed(norm)
        if (matched != null) return matched.species == PetSpecies.CAT
        return listOf(
            "cat", "kitten", "tabby", "siamese", "persian", "ragdoll",
            "bengal", "maine coon", "shorthair", "birman", "sphynx", "abyssinian",
            "mau", "egyptian cat", "tiger cat", "turkish", "chartreux", "burmese",
            "ocicat", "korat", "balinese", "savannah", "calico", "tortoiseshell",
            "bombay"
        ).any { norm.contains(it) }
    }

    fun isLikelyPetLabel(rawLabel: String): Boolean {
        return looksLikeDog(rawLabel) || looksLikeCat(rawLabel)
    }

    fun displayNameForLabel(rawLabel: String, isGerman: Boolean = true): String {
        val matched = matchBreed(rawLabel)
        if (matched != null) return BreedDatabase.localize(matched, isGerman).nameGerman
        val normalized = normalizeRawLabel(rawLabel)
        return normalized.split(' ').joinToString(" ") { part ->
            part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}
