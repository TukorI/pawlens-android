package com.example.data.food

import com.example.model.PetSpecies
import java.util.Locale

enum class DoseUrgency {
    LOW_MONITOR,
    MODERATE_CALL_VET,
    SEVERE_EMERGENCY
}

enum class ToxicSubstanceId(
    val labelDe: String,
    val labelEn: String,
    val unitLabelDe: String,
    val unitLabelEn: String,
    val defaultAmountHintDe: String,
    val defaultAmountHintEn: String,
    val presetAmountExample: String
) {
    DARK_CHOCOLATE(
        labelDe = "Zartbitter-Schokolade",
        labelEn = "Dark chocolate",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 30",
        defaultAmountHintEn = "e.g. 30",
        presetAmountExample = "30"
    ),
    MILK_CHOCOLATE(
        labelDe = "Vollmilch-Schokolade",
        labelEn = "Milk chocolate",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 50",
        defaultAmountHintEn = "e.g. 50",
        presetAmountExample = "50"
    ),
    BAKING_COCOA(
        labelDe = "Backkakao / Pulver",
        labelEn = "Baking cocoa powder",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 10",
        defaultAmountHintEn = "e.g. 10",
        presetAmountExample = "10"
    ),
    XYLITOL(
        labelDe = "Xylit / Birkenzucker",
        labelEn = "Xylitol",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 2",
        defaultAmountHintEn = "e.g. 2",
        presetAmountExample = "2"
    ),
    GRAPES_RAISINS(
        labelDe = "Trauben / Rosinen",
        labelEn = "Grapes / raisins",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 15",
        defaultAmountHintEn = "e.g. 15",
        presetAmountExample = "15"
    ),
    IBUPROFEN(
        labelDe = "Ibuprofen (Wirkstoff mg)",
        labelEn = "Ibuprofen (active mg)",
        unitLabelDe = "Milligramm (mg)",
        unitLabelEn = "Milligrams (mg)",
        defaultAmountHintDe = "z. B. 400",
        defaultAmountHintEn = "e.g. 400",
        presetAmountExample = "400"
    ),
    PARACETAMOL(
        labelDe = "Paracetamol (Wirkstoff mg)",
        labelEn = "Acetaminophen / Paracetamol (mg)",
        unitLabelDe = "Milligramm (mg)",
        unitLabelEn = "Milligrams (mg)",
        defaultAmountHintDe = "z. B. 500",
        defaultAmountHintEn = "e.g. 500",
        presetAmountExample = "500"
    ),
    ONION_RAW(
        labelDe = "Zwiebel (roh/gekocht)",
        labelEn = "Onion (raw/cooked)",
        unitLabelDe = "Gramm (g)",
        unitLabelEn = "Grams (g)",
        defaultAmountHintDe = "z. B. 40",
        defaultAmountHintEn = "e.g. 40",
        presetAmountExample = "40"
    ),
    CAFFEINE(
        labelDe = "Koffein (Kaffee/Tablette mg)",
        labelEn = "Caffeine (coffee/pill mg)",
        unitLabelDe = "Milligramm (mg)",
        unitLabelEn = "Milligrams (mg)",
        defaultAmountHintDe = "z. B. 100",
        defaultAmountHintEn = "e.g. 100",
        presetAmountExample = "100"
    );

    fun label(isGerman: Boolean): String = if (isGerman) labelDe else labelEn
    fun unitLabel(isGerman: Boolean): String = if (isGerman) unitLabelDe else unitLabelEn
    fun amountHint(isGerman: Boolean): String = if (isGerman) defaultAmountHintDe else defaultAmountHintEn
}

data class ToxicDoseAssessment(
    val urgency: DoseUrgency,
    val estimatedDosePerKgText: String,
    val headline: String,
    val guidance: String
)

/**
 * Offline first-aid toxicology estimator based on published veterinary threshold ranges.
 * Deliberately conservative: never declares unknown or idiosyncratic toxins (like grapes/raisins) safe,
 * and always reminds caregivers that this is orientation only and not a veterinary diagnosis.
 */
object ToxicDoseCalculator {

    fun evaluate(
        substance: ToxicSubstanceId,
        amount: Double,
        weightKg: Double,
        species: PetSpecies,
        isGerman: Boolean,
        locale: Locale = if (isGerman) Locale.GERMANY else Locale.US
    ): ToxicDoseAssessment? {
        if (!amount.isFinite() || amount <= 0.0 || !weightKg.isFinite() || weightKg <= 0.0) {
            return null
        }
        val safeWeight = weightKg.coerceIn(0.2, 150.0)
        val isCat = species == PetSpecies.CAT

        return when (substance) {
            ToxicSubstanceId.DARK_CHOCOLATE -> evaluateTheobromine(amount * 5.5, safeWeight, isGerman, locale)
            ToxicSubstanceId.MILK_CHOCOLATE -> evaluateTheobromine(amount * 2.0, safeWeight, isGerman, locale)
            ToxicSubstanceId.BAKING_COCOA -> evaluateTheobromine(amount * 16.0, safeWeight, isGerman, locale)

            ToxicSubstanceId.XYLITOL -> {
                val gPerKg = amount / safeWeight
                val doseStr = String.format(locale, "%.2f g/kg", gPerKg)
                if (isCat) {
                    ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt kurz anrufen" else "Call your vet",
                        guidance = if (isGerman) {
                            "Für Katzen ist Xylit deutlich weniger untersucht als für Hunde, kann aber Magen-Darm-Probleme auslösen. Menge & Verpackung bereit halten und kurz abklären."
                        } else {
                            "Xylitol data in cats is less established than in dogs, but GI upset or other effects remain possible. Keep the packaging ready and check with your vet."
                        }
                    )
                } else {
                    when {
                        gPerKg >= 0.5 -> ToxicDoseAssessment(
                            urgency = DoseUrgency.SEVERE_EMERGENCY,
                            estimatedDosePerKgText = doseStr,
                            headline = if (isGerman) "SOFORT Tierklinik / Notdienst" else "IMMEDIATE emergency vet",
                            guidance = if (isGerman) {
                                "Ab ~0,5 g/kg besteht bei Hunden zusätzlich zur schweren Unterzuckerung auch Lebensgefahr durch akutes Leberversagen. Sofort losfahren, nicht abwarten!"
                            } else {
                                "At ~0.5 g/kg or higher, dogs face severe hypoglycemia and acute liver failure risk. Seek emergency veterinary care immediately."
                            }
                        )
                        gPerKg >= 0.08 -> ToxicDoseAssessment(
                            urgency = DoseUrgency.SEVERE_EMERGENCY,
                            estimatedDosePerKgText = doseStr,
                            headline = if (isGerman) "NOTFALL – Unterzuckerungsrisiko" else "EMERGENCY – hypoglycemia risk",
                            guidance = if (isGerman) {
                                "Ab ~0,1 g/kg droht bei Hunden bereits ein gefährlicher Blutzuckerabfall (oft innerhalb von 30–60 Min.). Sofort Tierarzt/Tierklinik kontaktieren."
                            } else {
                                "Starting around 0.1 g/kg, dogs can develop dangerous low blood sugar within 30–60 minutes. Contact an emergency vet right now."
                            }
                        )
                        else -> ToxicDoseAssessment(
                            urgency = DoseUrgency.MODERATE_CALL_VET,
                            estimatedDosePerKgText = doseStr,
                            headline = if (isGerman) "Tierarzt anrufen & absichern" else "Call vet to confirm",
                            guidance = if (isGerman) {
                                "Knapp unter dem typischen Schwellenwert (~0,1 g/kg), aber der Xylit-Gehalt schwankt je nach Produkt stark. Kurz telefonisch abklären."
                            } else {
                                "Slightly below the typical 0.1 g/kg threshold, but product concentrations vary widely. Confirm by phone with your vet."
                            }
                        )
                    }
                }
            }

            ToxicSubstanceId.GRAPES_RAISINS -> {
                val gPerKg = amount / safeWeight
                val doseStr = String.format(locale, "%.1f g/kg", gPerKg)
                ToxicDoseAssessment(
                    urgency = DoseUrgency.SEVERE_EMERGENCY,
                    estimatedDosePerKgText = doseStr,
                    headline = if (isGerman) "SOFORT Tierarzt kontaktieren" else "Contact vet IMMEDIATELY",
                    guidance = if (isGerman) {
                        "Bei Trauben und Rosinen gibt es KEINE verlässliche unbedenkliche Dosis – schon einzelne Früchte können akutes Nierenversagen auslösen. Sofort anrufen."
                    } else {
                        "Grapes and raisins have NO reliable safe dose — even small amounts can trigger acute kidney injury. Call a veterinarian immediately."
                    }
                )
            }

            ToxicSubstanceId.IBUPROFEN -> {
                val mgPerKg = amount / safeWeight
                val doseStr = String.format(locale, if (mgPerKg < 10.0) "%.1f mg/kg" else "%.0f mg/kg", mgPerKg)
                when {
                    isCat || mgPerKg >= 100.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.SEVERE_EMERGENCY,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "SOFORT Tierklinik / Notdienst" else "IMMEDIATE emergency vet",
                        guidance = if (isGerman) {
                            if (isCat) "Katzen reagieren extrem empfindlich auf Ibuprofen – schon sehr geringe Mengen können Magenblutungen und Nierenversagen auslösen."
                            else "Ab ~100 mg/kg besteht hohes Risiko für schwere Magen-Darm-Geschwüre und Nierenversagen. Sofort tierärztliche Notfallbehandlung nötig."
                        } else {
                            if (isCat) "Cats are extremely sensitive to ibuprofen — even tiny amounts can cause GI bleeding and kidney failure."
                            else "At ~100 mg/kg or higher, severe GI ulceration and kidney injury are likely. Emergency veterinary care is required immediately."
                        }
                    )
                    mgPerKg >= 25.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.SEVERE_EMERGENCY,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "NOTFALL – Tierarzt sofort anrufen" else "EMERGENCY – call vet now",
                        guidance = if (isGerman) {
                            "Ab ~25 mg/kg drohen bei Hunden Schleimhautschäden und Magen-Darm-Blutungen. Bitte sofort Tierarzt/Tierklinik verständigen."
                        } else {
                            "Starting around 25 mg/kg, dogs risk gastric ulceration and bleeding. Contact a veterinarian immediately."
                        }
                    )
                    else -> ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt anrufen" else "Call your vet",
                        guidance = if (isGerman) {
                            "Ibuprofen ist für Haustiere grundsätzlich ungeeignet. Bitte telefonisch abklären, ob Magenschutz oder Beobachtung nötig ist."
                        } else {
                            "Ibuprofen is never safe for pets. Call your vet to check whether GI protection or monitoring is needed."
                        }
                    )
                }
            }

            ToxicSubstanceId.PARACETAMOL -> {
                val mgPerKg = amount / safeWeight
                val doseStr = String.format(locale, if (mgPerKg < 10.0) "%.1f mg/kg" else "%.0f mg/kg", mgPerKg)
                when {
                    isCat || mgPerKg >= 75.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.SEVERE_EMERGENCY,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "AKUTER NOTFALL – sofort losfahren" else "CRITICAL EMERGENCY – go now",
                        guidance = if (isGerman) {
                            if (isCat) "Paracetamol ist für Katzen HOCHGIFTIG (Lebensgefahr durch Sauerstoffmangel im Blut bereits bei winzigen Mengen!). Sofort Notdienst aufsuchen."
                            else "Ab ~75–100 mg/kg drohen bei Hunden schwere Leberschäden und Blutschädigung. Sofort tierärztliche Hilfe nötig."
                        } else {
                            if (isCat) "Acetaminophen/paracetamol is HIGHLY LETHAL to cats even in tiny doses. Go to an emergency vet immediately."
                            else "At ~75–100 mg/kg or higher, dogs risk severe liver damage and blood toxicity. Emergency veterinary care is required."
                        }
                    )
                    mgPerKg >= 40.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt sofort anrufen" else "Call vet immediately",
                        guidance = if (isGerman) {
                            "Erhöhte Menge – bitte sofort mit dem Tierarzt klären, ob eine rasche Behandlung oder Überwachung erforderlich ist."
                        } else {
                            "Elevated amount — contact your vet right away to confirm whether urgent treatment or monitoring is needed."
                        }
                    )
                    else -> ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt kurz anrufen" else "Check with your vet",
                        guidance = if (isGerman) {
                            "Paracetamol gehört nicht in die Tierapotheke. Dosis und genaues Gewicht sicherheitshalber kurz telefonisch durchgeben."
                        } else {
                            "Never give paracetamol/acetaminophen to pets without vet direction. Confirm the exact dose and weight by phone."
                        }
                    )
                }
            }

            ToxicSubstanceId.ONION_RAW -> {
                val gPerKg = amount / safeWeight
                val doseStr = String.format(locale, "%.1f g/kg", gPerKg)
                val highThreshold = if (isCat) 5.0 else 15.0
                val lowThreshold = if (isCat) 2.5 else 5.0
                when {
                    gPerKg >= highThreshold -> ToxicDoseAssessment(
                        urgency = DoseUrgency.SEVERE_EMERGENCY,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt / Notdienst kontaktieren" else "Contact vet / emergency clinic",
                        guidance = if (isGerman) {
                            "Erhöhtes Risiko für eine Schädigung roter Blutkörperchen (Anämie), teils erst 1–3 Tage später sichtbar. Rasche tierärztliche Beratung empfohlen."
                        } else {
                            "Elevated risk of red blood cell damage (hemolytic anemia), sometimes appearing 1–3 days later. Seek prompt veterinary advice."
                        }
                    )
                    gPerKg >= lowThreshold -> ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt anrufen & beobachten" else "Call vet & monitor",
                        guidance = if (isGerman) {
                            "Mögliche Reizung und beginnendes Risiko für Blutschäden. Achte auf Mattigkeit, blasse Schleimhäute oder dunklen Urin."
                        } else {
                            "Possible GI upset and early risk of oxidative blood damage. Watch for lethargy, pale gums, or dark urine."
                        }
                    )
                    else -> ToxicDoseAssessment(
                        urgency = DoseUrgency.LOW_MONITOR,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Geringe Menge – gut beobachten" else "Small amount – monitor closely",
                        guidance = if (isGerman) {
                            "Statistisch meist unter dem typischen Schwellenwert, aber bei wiederholter Aufnahme oder Symptomen (Erbrechen, Mattigkeit) Tierarzt fragen."
                        } else {
                            "Typically below acute toxicity thresholds, though repeated exposure or any symptoms warrant a vet check."
                        }
                    )
                }
            }

            ToxicSubstanceId.CAFFEINE -> {
                val mgPerKg = amount / safeWeight
                val doseStr = String.format(locale, if (mgPerKg < 10.0) "%.1f mg/kg" else "%.0f mg/kg", mgPerKg)
                when {
                    mgPerKg >= 40.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.SEVERE_EMERGENCY,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "SOFORT Tierklinik / Notdienst" else "IMMEDIATE emergency vet",
                        guidance = if (isGerman) {
                            "Hohes Risiko für Herzrhythmusstörungen, starkes Zittern und Krampfanfälle. Sofort tierärztlich behandeln lassen."
                        } else {
                            "High risk of cardiac arrhythmias, severe tremors, and seizures. Immediate emergency vet care is required."
                        }
                    )
                    mgPerKg >= 20.0 -> ToxicDoseAssessment(
                        urgency = DoseUrgency.MODERATE_CALL_VET,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Tierarzt sofort anrufen" else "Call vet immediately",
                        guidance = if (isGerman) {
                            "Unruhe, Hecheln, Herzrasen und Erbrechen sind wahrscheinlich. Bitte direkt mit dem Tierarzt/Notdienst abstimmen."
                        } else {
                            "Restlessness, panting, rapid heart rate, and vomiting are likely. Contact your vet or emergency clinic promptly."
                        }
                    )
                    else -> ToxicDoseAssessment(
                        urgency = DoseUrgency.LOW_MONITOR,
                        estimatedDosePerKgText = doseStr,
                        headline = if (isGerman) "Eher gering – beobachten" else "Lower dose – monitor",
                        guidance = if (isGerman) {
                            "Bei Unruhe, Herzrasen oder Erbrechen sofort Tierarzt kontaktieren. Kaffeesatz/Teebeutel sicher wegräumen."
                        } else {
                            "Watch closely for agitation, racing heart, or vomiting, and call your vet if any symptoms appear."
                        }
                    )
                }
            }
        }
    }

    private fun evaluateTheobromine(
        estimatedTheobromineMg: Double,
        weightKg: Double,
        isGerman: Boolean,
        locale: Locale
    ): ToxicDoseAssessment {
        val mgPerKg = estimatedTheobromineMg / weightKg
        val theobromineLabel = if (isGerman) "Theobromin" else "theobromine"
        val doseStr = String.format(locale, if (mgPerKg < 10.0) "~%.1f mg/kg %s" else "~%.0f mg/kg %s", mgPerKg, theobromineLabel)
        return when {
            mgPerKg >= 40.0 -> ToxicDoseAssessment(
                urgency = DoseUrgency.SEVERE_EMERGENCY,
                estimatedDosePerKgText = doseStr,
                headline = if (isGerman) "SOFORT Tierklinik / Notdienst" else "IMMEDIATE emergency vet",
                guidance = if (isGerman) {
                    "Deutlich toxischer Bereich (Herzrasen, Krämpfe, Rhythmusstörungen möglich). Bitte Verpackung einpacken und sofort losfahren."
                } else {
                    "Significantly toxic range (rapid heart rate, arrhythmias, and seizures possible). Bring the wrapper and go immediately."
                }
            )
            mgPerKg >= 20.0 -> ToxicDoseAssessment(
                urgency = DoseUrgency.MODERATE_CALL_VET,
                estimatedDosePerKgText = doseStr,
                headline = if (isGerman) "Tierarzt sofort anrufen" else "Call vet immediately",
                guidance = if (isGerman) {
                    "Ab ~20 mg/kg drohen Erbrechen, Durchfall und Unruhe. Schnellstmöglich mit Tierarzt/Notdienst klären, ob Erbrechen ausgelöst werden muss."
                } else {
                    "Starting around 20 mg/kg, vomiting, diarrhea, and agitation are likely. Call your vet right away to check if decontamination is needed."
                }
            )
            else -> ToxicDoseAssessment(
                urgency = DoseUrgency.LOW_MONITOR,
                estimatedDosePerKgText = doseStr,
                headline = if (isGerman) "Meist mild – gut beobachten" else "Likely mild – monitor closely",
                guidance = if (isGerman) {
                    "Unterhalb von ~20 mg/kg Theobromin meist höchstens Magen-Darm-Reizung. Bei sehr dunkler Schokolade, Vorerkrankungen oder Symptomen kurz anrufen."
                } else {
                    "Below ~20 mg/kg theobromine, effects are usually mild GI upset. Call your vet if cocoa content is very high or symptoms appear."
                }
            )
        }
    }
}
