package com.example.data.reminders

import com.example.data.local.HealthEntryEntity
import com.example.data.local.PetProfileEntity
import com.example.model.PetSpecies
import java.util.Calendar
import java.util.Locale

enum class VaccineTemplatePlanId {
    DOG_PUPPY,
    DOG_ADULT,
    CAT_KITTEN,
    CAT_ADULT_INDOOR,
    CAT_ADULT_OUTDOOR
}

data class VaccineScheduleItem(
    val id: String,
    val category: String,
    val titleDe: String,
    val titleEn: String,
    val notesDe: String,
    val notesEn: String,
    val offsetDaysFromStart: Int,
    val repeatIntervalMonths: Int?,
    val isCore: Boolean,
    val dedupKeywords: Set<String>
) {
    fun localizedTitle(isGerman: Boolean): String = if (isGerman) titleDe else titleEn
    fun localizedNotes(isGerman: Boolean): String = if (isGerman) notesDe else notesEn
}

data class VaccineScheduleTemplate(
    val id: VaccineTemplatePlanId,
    val species: PetSpecies,
    val titleDe: String,
    val titleEn: String,
    val subtitleDe: String,
    val subtitleEn: String,
    val items: List<VaccineScheduleItem>
) {
    fun localizedTitle(isGerman: Boolean): String = if (isGerman) titleDe else titleEn
    fun localizedSubtitle(isGerman: Boolean): String = if (isGerman) subtitleDe else subtitleEn
}

/**
 * 100% offline vaccination and parasite schedule templates oriented on StIKo Vet
 * (German Standing Committee on Vaccination in Veterinary Medicine) core recommendations.
 */
object VaccinationScheduleTemplates {

    val allTemplates: List<VaccineScheduleTemplate> = listOf(
        VaccineScheduleTemplate(
            id = VaccineTemplatePlanId.DOG_PUPPY,
            species = PetSpecies.DOG,
            titleDe = "Welpe – Grundimmunisierung",
            titleEn = "Puppy – Primary series",
            subtitleDe = "StIKo-Vet-Schema ab Startdatum (8., 12., 16. Woche & 15. Monat)",
            subtitleEn = "StIKo Vet schedule from start date (weeks 8, 12, 16 & month 15)",
            items = listOf(
                VaccineScheduleItem(
                    id = "dog_puppy_shppi_1",
                    category = "IMPFUNG",
                    titleDe = "SHPPi Grundimmunisierung (1. Impfung)",
                    titleEn = "DHPPi primary series (1st dose)",
                    notesDe = "Core-Impfung (Staupe, Hepatitis, Parvovirose, Parainfluenza) – Start ca. 8. Lebenswoche (StIKo Vet).",
                    notesEn = "Core vaccine (distemper, hepatitis, parvovirus, parainfluenza) – typically at week 8 (StIKo Vet).",
                    offsetDaysFromStart = 0,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("shppi", "dhpp", "parvo", "staupe")
                ),
                VaccineScheduleItem(
                    id = "dog_puppy_lepto_1",
                    category = "IMPFUNG",
                    titleDe = "Leptospirose Grundimmunisierung (1. Impfung)",
                    titleEn = "Leptospirosis primary series (1st dose)",
                    notesDe = "Core-Impfung (L4) – 1. Dosis ca. 8. Woche, 2. Dosis nach 4 Wochen.",
                    notesEn = "Core vaccine (L4) – 1st dose around week 8, 2nd dose 4 weeks later.",
                    offsetDaysFromStart = 0,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("lepto")
                ),
                VaccineScheduleItem(
                    id = "dog_puppy_w12",
                    category = "IMPFUNG",
                    titleDe = "SHPPi + Leptospirose + Tollwut (12. Woche)",
                    titleEn = "DHPPi + Leptospirosis + Rabies (week 12)",
                    notesDe = "2. Impftermin (4 Wochen nach Start) inkl. Erstimpfung Tollwut ab 12. Lebenswoche.",
                    notesEn = "2nd appointment (4 weeks after start) including first rabies dose from week 12.",
                    offsetDaysFromStart = 28,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("tollwut", "rabies")
                ),
                VaccineScheduleItem(
                    id = "dog_puppy_w16",
                    category = "IMPFUNG",
                    titleDe = "SHPPi + Tollwut (16. Woche)",
                    titleEn = "DHPPi + Rabies (week 16)",
                    notesDe = "3. Welpenimpfung (8 Wochen nach Start) zur sicheren Überbrückung maternaler Antikörper.",
                    notesEn = "3rd puppy dose (8 weeks after start) to ensure immunity once maternal antibodies wane.",
                    offsetDaysFromStart = 56,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("16. woche", "week 16")
                ),
                VaccineScheduleItem(
                    id = "dog_puppy_m15",
                    category = "IMPFUNG",
                    titleDe = "Abschluss Grundimmunisierung (SHPPi, Lepto, Tollwut)",
                    titleEn = "Primary series completion (DHPPi, Lepto, Rabies)",
                    notesDe = "Wichtige Auffrischung im 15. Lebensmonat; danach SHPPi/Tollwut meist alle 3 Jahre, Lepto jährlich.",
                    notesEn = "Key booster at 15 months; afterwards DHPPi/Rabies usually every 3 years, Lepto annually.",
                    offsetDaysFromStart = 395,
                    repeatIntervalMonths = 36,
                    isCore = true,
                    dedupKeywords = setOf("abschluss", "15. monat", "15 months")
                ),
                VaccineScheduleItem(
                    id = "dog_puppy_deworm",
                    category = "WURMKUR",
                    titleDe = "Entwurmung / Kotprobe (Welpe)",
                    titleEn = "Deworming / fecal check (puppy)",
                    notesDe = "Regelmäßige Parasitenkontrolle im Welpenalter (Intervall mit Tierarztpraxis abstimmen).",
                    notesEn = "Regular puppy parasite control (confirm interval with your veterinary practice).",
                    offsetDaysFromStart = 14,
                    repeatIntervalMonths = 3,
                    isCore = false,
                    dedupKeywords = setOf("wurm", "deworm", "kotprobe", "fecal")
                )
            )
        ),
        VaccineScheduleTemplate(
            id = VaccineTemplatePlanId.DOG_ADULT,
            species = PetSpecies.DOG,
            titleDe = "Hund – Erwachsen (Auffrischungen)",
            titleEn = "Adult dog – Routine boosters",
            subtitleDe = "Typische StIKo-Vet-Auffrischungsintervalle ab gewähltem Stichtag",
            subtitleEn = "Typical StIKo Vet booster intervals from selected base date",
            items = listOf(
                VaccineScheduleItem(
                    id = "dog_adult_lepto",
                    category = "IMPFUNG",
                    titleDe = "Leptospirose-Auffrischung (jährlich)",
                    titleEn = "Leptospirosis booster (annual)",
                    notesDe = "StIKo Vet empfiehlt für Leptospirose eine jährliche Auffrischung.",
                    notesEn = "StIKo Vet recommends an annual booster for leptospirosis.",
                    offsetDaysFromStart = 365,
                    repeatIntervalMonths = 12,
                    isCore = true,
                    dedupKeywords = setOf("lepto")
                ),
                VaccineScheduleItem(
                    id = "dog_adult_shppi",
                    category = "IMPFUNG",
                    titleDe = "SHPPi-Auffrischung (Kombi-Impfung)",
                    titleEn = "DHPPi booster (core combination)",
                    notesDe = "Nach vollständiger Grundimmunisierung in der Regel alle 3 Jahre (Herstellerangabe im Pass prüfen).",
                    notesEn = "Typically every 3 years after primary series (verify manufacturer label in passport).",
                    offsetDaysFromStart = 1095,
                    repeatIntervalMonths = 36,
                    isCore = true,
                    dedupKeywords = setOf("shppi", "dhpp", "kombi", "staupe", "parvo")
                ),
                VaccineScheduleItem(
                    id = "dog_adult_rabies",
                    category = "IMPFUNG",
                    titleDe = "Tollwut-Auffrischung",
                    titleEn = "Rabies booster",
                    notesDe = "Für EU-Reisen zwingend gültig halten (meist 3-Jahres-Impfstoff laut EU-Heimtierausweis).",
                    notesEn = "Must remain valid for EU travel (typically 3-year vaccine per EU pet passport).",
                    offsetDaysFromStart = 1095,
                    repeatIntervalMonths = 36,
                    isCore = true,
                    dedupKeywords = setOf("tollwut", "rabies")
                ),
                VaccineScheduleItem(
                    id = "dog_adult_deworm",
                    category = "WURMKUR",
                    titleDe = "Wurmkur / Kotprobe (vierteljährlich)",
                    titleEn = "Deworming / fecal check (quarterly)",
                    notesDe = "ESCCAP-Orientierung: alle 3 Monate entwurmen oder Kotuntersuchung durchführen.",
                    notesEn = "ESCCAP guidance: deworm or run a fecal exam every 3 months.",
                    offsetDaysFromStart = 90,
                    repeatIntervalMonths = 3,
                    isCore = false,
                    dedupKeywords = setOf("wurm", "deworm", "kotprobe", "fecal")
                )
            )
        ),
        VaccineScheduleTemplate(
            id = VaccineTemplatePlanId.CAT_KITTEN,
            species = PetSpecies.CAT,
            titleDe = "Kitten – Grundimmunisierung",
            titleEn = "Kitten – Primary series",
            subtitleDe = "StIKo-Vet-Schema RCP ab Startdatum (8., 12., 16. Woche & 15. Monat)",
            subtitleEn = "StIKo Vet FVRCP/RCP schedule from start date (weeks 8, 12, 16 & month 15)",
            items = listOf(
                VaccineScheduleItem(
                    id = "cat_kitten_rcp_1",
                    category = "IMPFUNG",
                    titleDe = "RCP Katzenschnupfen/-seuche (1. Impfung)",
                    titleEn = "FVRCP / RCP primary series (1st dose)",
                    notesDe = "Core-Impfung für alle Katzen (auch Wohnungskatzen) ab ca. 8. Lebenswoche (StIKo Vet).",
                    notesEn = "Core vaccine for all cats (including indoor cats) from around week 8 (StIKo Vet).",
                    offsetDaysFromStart = 0,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("rcp", "fvrcp", "schnupfen", "seuche")
                ),
                VaccineScheduleItem(
                    id = "cat_kitten_rcp_2",
                    category = "IMPFUNG",
                    titleDe = "RCP Auffrischung (12. Woche)",
                    titleEn = "FVRCP / RCP booster (week 12)",
                    notesDe = "2. Impftermin 4 Wochen nach Erstimpfung.",
                    notesEn = "2nd dose 4 weeks after the first vaccination.",
                    offsetDaysFromStart = 28,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("12. woche", "week 12")
                ),
                VaccineScheduleItem(
                    id = "cat_kitten_rcp_3",
                    category = "IMPFUNG",
                    titleDe = "RCP Auffrischung (16. Woche)",
                    titleEn = "FVRCP / RCP booster (week 16)",
                    notesDe = "3. Impftermin 8 Wochen nach Start laut StIKo Vet.",
                    notesEn = "3rd dose 8 weeks after start per StIKo Vet.",
                    offsetDaysFromStart = 56,
                    repeatIntervalMonths = null,
                    isCore = true,
                    dedupKeywords = setOf("16. woche", "week 16")
                ),
                VaccineScheduleItem(
                    id = "cat_kitten_rcp_m15",
                    category = "IMPFUNG",
                    titleDe = "RCP Abschluss Grundimmunisierung (15. Monat)",
                    titleEn = "FVRCP / RCP primary series completion (15 months)",
                    notesDe = "Schließt die Grundimmunisierung vollständig ab.",
                    notesEn = "Completes the primary immunization series.",
                    offsetDaysFromStart = 395,
                    repeatIntervalMonths = 36,
                    isCore = true,
                    dedupKeywords = setOf("abschluss", "15. monat", "15 months")
                ),
                VaccineScheduleItem(
                    id = "cat_kitten_deworm",
                    category = "WURMKUR",
                    titleDe = "Entwurmung / Kotprobe (Kitten)",
                    titleEn = "Deworming / fecal check (kitten)",
                    notesDe = "Regelmäßige Parasitenkontrolle im Kittenalter.",
                    notesEn = "Regular parasite check during kittenhood.",
                    offsetDaysFromStart = 14,
                    repeatIntervalMonths = 3,
                    isCore = false,
                    dedupKeywords = setOf("wurm", "deworm", "kotprobe", "fecal")
                )
            )
        ),
        VaccineScheduleTemplate(
            id = VaccineTemplatePlanId.CAT_ADULT_INDOOR,
            species = PetSpecies.CAT,
            titleDe = "Katze – Wohnung (Auffrischung)",
            titleEn = "Adult cat – Indoor boosters",
            subtitleDe = "Core-Schutz RCP & halbjährlicher Parasiten-Check",
            subtitleEn = "Core FVRCP/RCP protection & semi-annual parasite check",
            items = listOf(
                VaccineScheduleItem(
                    id = "cat_indoor_rcp",
                    category = "IMPFUNG",
                    titleDe = "RCP Katzenschnupfen/-seuche (Auffrischung)",
                    titleEn = "FVRCP / RCP booster",
                    notesDe = "Für Wohnungskatzen nach Grundimmunisierung meist alle 1–3 Jahre (Tierarzt-Impfstoffangabe prüfen).",
                    notesEn = "For indoor cats after primary series, typically every 1–3 years (verify label with vet).",
                    offsetDaysFromStart = 730,
                    repeatIntervalMonths = 24,
                    isCore = true,
                    dedupKeywords = setOf("rcp", "fvrcp", "schnupfen", "seuche")
                ),
                VaccineScheduleItem(
                    id = "cat_indoor_deworm",
                    category = "WURMKUR",
                    titleDe = "Wurmkur / Kotprobe (Wohnungskatze)",
                    titleEn = "Deworming / fecal check (indoor cat)",
                    notesDe = "ESCCAP-Orientierung für reine Wohnungskatzen: 1–2× jährlich prüfen.",
                    notesEn = "ESCCAP guidance for strictly indoor cats: check 1–2 times per year.",
                    offsetDaysFromStart = 180,
                    repeatIntervalMonths = 6,
                    isCore = false,
                    dedupKeywords = setOf("wurm", "deworm", "kotprobe", "fecal")
                )
            )
        ),
        VaccineScheduleTemplate(
            id = VaccineTemplatePlanId.CAT_ADULT_OUTDOOR,
            species = PetSpecies.CAT,
            titleDe = "Katze – Freigänger (Auffrischung)",
            titleEn = "Adult cat – Outdoor boosters",
            subtitleDe = "RCP, Tollwut, FeLV-Check & regelmäßige Entwurmung",
            subtitleEn = "FVRCP/RCP, rabies, FeLV check & regular deworming",
            items = listOf(
                VaccineScheduleItem(
                    id = "cat_outdoor_rcp",
                    category = "IMPFUNG",
                    titleDe = "RCP Katzenschnupfen/-seuche (Freigänger)",
                    titleEn = "FVRCP / RCP booster (outdoor)",
                    notesDe = "Bei hohem Infektionsdruck (Freigang) empfiehlt StIKo Vet jährliche Schnupfen-Auffrischung.",
                    notesEn = "For outdoor cats with higher exposure, StIKo Vet recommends annual respiratory boosters.",
                    offsetDaysFromStart = 365,
                    repeatIntervalMonths = 12,
                    isCore = true,
                    dedupKeywords = setOf("rcp", "fvrcp", "schnupfen", "seuche")
                ),
                VaccineScheduleItem(
                    id = "cat_outdoor_rabies",
                    category = "IMPFUNG",
                    titleDe = "Tollwut-Auffrischung (Freigänger)",
                    titleEn = "Rabies booster (outdoor)",
                    notesDe = "Wichtig bei Freigang und für Reisen; Intervall gemäß Impfstoff (meist 3 Jahre).",
                    notesEn = "Recommended for outdoor access and travel; interval per vaccine label (usually 3 years).",
                    offsetDaysFromStart = 1095,
                    repeatIntervalMonths = 36,
                    isCore = false,
                    dedupKeywords = setOf("tollwut", "rabies")
                ),
                VaccineScheduleItem(
                    id = "cat_outdoor_felv",
                    category = "IMPFUNG",
                    titleDe = "FeLV-Impfschutz prüfen (Leukose)",
                    titleEn = "FeLV vaccination check (leukemia)",
                    notesDe = "Non-Core-Impfung für Freigänger mit Kontakt zu fremden Katzen (vor Erstimpfung FeLV-Test).",
                    notesEn = "Non-core vaccine for outdoor cats exposed to other cats (FeLV test prior to first dose).",
                    offsetDaysFromStart = 365,
                    repeatIntervalMonths = 12,
                    isCore = false,
                    dedupKeywords = setOf("felv", "leukose", "leukemia")
                ),
                VaccineScheduleItem(
                    id = "cat_outdoor_deworm",
                    category = "WURMKUR",
                    titleDe = "Wurmkur / Parasiten-Check (Freigänger)",
                    titleEn = "Deworming / parasite check (outdoor)",
                    notesDe = "Bei Beutefang (Mäuse/Vögel) empfiehlt ESCCAP alle 1–3 Monate zu entwurmen.",
                    notesEn = "For hunting outdoor cats, ESCCAP recommends deworming every 1–3 months.",
                    offsetDaysFromStart = 90,
                    repeatIntervalMonths = 3,
                    isCore = false,
                    dedupKeywords = setOf("wurm", "deworm", "kotprobe", "fecal", "parasit")
                )
            )
        )
    )

    fun templatesForSpecies(species: PetSpecies): List<VaccineScheduleTemplate> =
        allTemplates.filter { it.species == species }

    fun recommendedTemplateFor(
        pet: PetProfileEntity,
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): VaccineScheduleTemplate {
        val species = if (pet.species == "CAT") PetSpecies.CAT else PetSpecies.DOG
        val ageYears = (currentYear - pet.birthYear).coerceAtLeast(0)
        val planId = when {
            species == PetSpecies.DOG && ageYears <= 1 -> VaccineTemplatePlanId.DOG_PUPPY
            species == PetSpecies.DOG -> VaccineTemplatePlanId.DOG_ADULT
            species == PetSpecies.CAT && ageYears <= 1 -> VaccineTemplatePlanId.CAT_KITTEN
            else -> VaccineTemplatePlanId.CAT_ADULT_OUTDOOR
        }
        return allTemplates.first { it.id == planId }
    }

    /**
     * Computes a deterministic due date normalized to 09:00 local time.
     */
    fun computeDueDateMillis(baseDateMillis: Long, offsetDays: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = baseDateMillis
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, offsetDays)
        }
        return cal.timeInMillis
    }

    /**
     * Finds template items that likely overlap with already-scheduled upcoming reminders
     * on the same pet so users do not accidentally double-book them.
     */
    fun findDuplicateItemIds(
        template: VaccineScheduleTemplate,
        existingEntries: List<HealthEntryEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): Set<String> {
        val upcomingTitles = existingEntries
            .filter { it.nextDueDate != null && it.nextDueDate >= nowMillis - 86_400_000L }
            .map { it.title.lowercase(Locale.ROOT) }
        if (upcomingTitles.isEmpty()) return emptySet()

        return template.items.filter { item ->
            upcomingTitles.any { existingTitle ->
                item.dedupKeywords.any { kw -> existingTitle.contains(kw) }
            }
        }.map { it.id }.toSet()
    }
}
