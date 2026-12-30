package com.example.data.food

import com.example.model.ToxicFoodItem

internal data class ToxicFoodEnglishCopy(
    val name: String,
    val toxicAgent: String,
    val symptoms: String,
    val emergencyAdvice: String,
    val safeServingTip: String? = null
)

internal object ToxicFoodEnglishData {

    private val entries: Map<String, ToxicFoodEnglishCopy> = mapOf(
        // --- TOXIC / EMERGENCY ---
        "xylit" to ToxicFoodEnglishCopy(
            name = "Xylitol / Birch sugar (E967)",
            toxicAgent = "Sugar alcohol xylitol",
            symptoms = "Dogs: sudden insulin spike within 15–30 min causing trembling, staggering, seizures, coma, and acute liver failure. Cats: far less sensitive, still unsafe and unsuitable.",
            emergencyAdvice = "EMERGENCY FOR DOGS: See a vet immediately! As little as 0.1 g/kg body weight can be fatal (found in gum, toothpaste, candy, and diet baked goods). For cats, contact a vet if a larger amount was eaten."
        ),
        "schokolade_dunkel" to ToxicFoodEnglishCopy(
            name = "Dark chocolate & cocoa",
            toxicAgent = "Theobromine & caffeine",
            symptoms = "Racing heart, heavy panting, hyperactivity, vomiting, muscle tremors, cardiac arrest.",
            emergencyAdvice = "Call a vet right away! The darker the chocolate, the more dangerous it is. Around 50 g of dark chocolate can be life-threatening for a 10 kg dog."
        ),
        "schokolade_vollmilch" to ToxicFoodEnglishCopy(
            name = "Milk chocolate & pralines",
            toxicAgent = "Theobromine, sugar & fat",
            symptoms = "Vomiting, diarrhea, restlessness, rapid heartbeat. Larger amounts cause severe poisoning.",
            emergencyAdvice = "Contact a vet and report the amount eaten and cocoa percentage."
        ),
        "weintrauben_rosinen" to ToxicFoodEnglishCopy(
            name = "Grapes, raisins & currants",
            toxicAgent = "Tartaric acid",
            symptoms = "Vomiting within hours, lethargy, diarrhea, and acute kidney failure within 24–48 hours (well documented in dogs; potential risk in cats).",
            emergencyAdvice = "DO NOT WAIT – contact a vet immediately! In dogs there is no known safe dose; even a few raisins can be life-threatening. Keep away from cats as well."
        ),
        "lilien" to ToxicFoodEnglishCopy(
            name = "Lilies (flowers, leaves & vase water)",
            toxicAgent = "Water-soluble lily toxins",
            symptoms = "Drooling, vomiting, loss of appetite, irreversible kidney failure within 36 hours.",
            emergencyAdvice = "EXTREME EMERGENCY FOR CATS: Even licking pollen off fur or drinking vase water can be fatal. Take your cat to an emergency vet clinic immediately!"
        ),
        "zwiebeln_lauch" to ToxicFoodEnglishCopy(
            name = "Onions, leeks & shallots",
            toxicAgent = "N-propyl disulfide (destroys red blood cells)",
            symptoms = "Hemolytic anemia: pale gums, shortness of breath, dark/reddish urine, weakness.",
            emergencyAdvice = "Toxic raw, cooked, fried, and powdered (including broths, soups, and seasoned meat). Contact a vet."
        ),
        "knoblauch_baerlauch" to ToxicFoodEnglishCopy(
            name = "Garlic, wild garlic & chives",
            toxicAgent = "Alliin & disulfides",
            symptoms = "Severe anemia, gastrointestinal inflammation, rapid pulse, jaundice.",
            emergencyAdvice = "Toxic for dogs and cats – avoid 'garlic remedies' for ticks, as they damage red blood cells."
        ),
        "macadamia" to ToxicFoodEnglishCopy(
            name = "Macadamia nuts",
            toxicAgent = "Unknown neurotoxin",
            symptoms = "Hind-leg weakness, trembling, fever, vomiting, difficulty walking 6–24 hours after ingestion.",
            emergencyAdvice = "Call a vet. Just 1–2 nuts per kg of body weight can cause severe symptoms."
        ),
        "walnuesse_schwarznuss" to ToxicFoodEnglishCopy(
            name = "Unripe walnuts & black walnuts",
            toxicAgent = "Mold toxin roquefortine C (tremorgenic mycotoxin)",
            symptoms = "Severe seizures, muscle tremors, loss of coordination, potentially fatal.",
            emergencyAdvice = "Avoid green-hulled walnuts outdoors! Go to an emergency clinic immediately if eaten."
        ),
        "avocado" to ToxicFoodEnglishCopy(
            name = "Avocado (flesh, peel & pit)",
            toxicAgent = "Persin & choking/obstruction risk from pit",
            symptoms = "Heart muscle irritation, breathing difficulty, cough, GI upset, intestinal blockage from the pit.",
            emergencyAdvice = "Keep avocados out of reach. Contact a vet if eaten."
        ),
        "alkohol" to ToxicFoodEnglishCopy(
            name = "Alcohol (beer, wine, spirits, liqueur)",
            toxicAgent = "Ethanol",
            symptoms = "Disorientation, vomiting, respiratory depression, hypothermia, coma, cardiac arrest.",
            emergencyAdvice = "Pets cannot safely metabolize alcohol. Call an emergency vet immediately!"
        ),
        "hefeteig_roh" to ToxicFoodEnglishCopy(
            name = "Raw yeast dough / baker's yeast",
            toxicAgent = "Fermentation ethanol & severe gastric expansion",
            symptoms = "Dough expands rapidly in the warm stomach: bloat, breathing distress, acute alcohol poisoning.",
            emergencyAdvice = "Seek emergency veterinary care immediately. Surgical or endoscopic removal is often required."
        ),
        "schweinefleisch_roh" to ToxicFoodEnglishCopy(
            name = "Raw pork & wild boar",
            toxicAgent = "Aujeszky's disease virus (pseudorabies)",
            symptoms = "Severe agitation, intense itching, paralysis. Fatal in dogs and cats within 48 hours.",
            emergencyAdvice = "Never feed raw pork or wild boar! Thoroughly cooked pork (>70 °C / 158 °F) is safe."
        ),
        "medikamente_human" to ToxicFoodEnglishCopy(
            name = "Ibuprofen, acetaminophen (paracetamol), aspirin & diclofenac",
            toxicAgent = "Human painkillers (NSAIDs & acetaminophen)",
            symptoms = "Vomiting, bleeding stomach ulcers, kidney failure; acetaminophen rapidly destroys red blood cells in cats.",
            emergencyAdvice = "EMERGENCY: Never give human painkillers to pets! Bring the packaging and call an emergency clinic immediately."
        ),
        "koffein" to ToxicFoodEnglishCopy(
            name = "Coffee, cola, energy drinks & tea",
            toxicAgent = "Caffeine & theophylline",
            symptoms = "Restlessness, heavy panting, racing heart, trembling, seizures, arrhythmias.",
            emergencyAdvice = "Even small amounts of coffee grounds or energy drinks can be dangerous. Call a vet immediately."
        ),
        "kartoffeln_roh" to ToxicFoodEnglishCopy(
            name = "Raw potatoes, peels & green tomatoes",
            toxicAgent = "Solanine (nightshade alkaloid)",
            symptoms = "Vomiting, diarrhea, mucosal irritation, lethargy, weakness.",
            emergencyAdvice = "Avoid green spots, sprouts, peels, and raw cooking water. Fully boiled potatoes are safe."
        ),
        "steinobstkerne" to ToxicFoodEnglishCopy(
            name = "Cherry, peach, plum & apricot pits",
            toxicAgent = "Amygdalin (cyanide) & obstruction risk",
            symptoms = "Chewed pits release cyanide (breathing distress, seizures); swallowed whole pits can block the intestine.",
            emergencyAdvice = "Always remove pits completely. Contact a vet if a whole pit is swallowed."
        ),
        "bittermandeln" to ToxicFoodEnglishCopy(
            name = "Bitter almonds",
            toxicAgent = "Amygdalin (cyanide)",
            symptoms = "Choking, seizures, paralysis, rapid cardiac arrest.",
            emergencyAdvice = "Call a vet immediately. Do not confuse with sweet almonds."
        ),
        "bohnen_roh" to ToxicFoodEnglishCopy(
            name = "Raw beans & legumes",
            toxicAgent = "Phytohemagglutinin (lectin)",
            symptoms = "Stomach bleeding, vomiting, bloody diarrhea, red blood cell clumping.",
            emergencyAdvice = "Only safe when thoroughly cooked. Keep raw beans away from pets."
        ),
        "gekochte_knochen" to ToxicFoodEnglishCopy(
            name = "Cooked bones (poultry, ribs, chops)",
            toxicAgent = "Mechanical injury hazard (sharp splinters – not a chemical toxin)",
            symptoms = "Cooked bones turn brittle and splinter into needle-sharp shards: esophageal tears, stomach perforation, intestinal blockage.",
            emergencyAdvice = "NEVER feed cooked bones! If swallowed, call a vet immediately – do NOT give home remedies (such as sauerkraut) without veterinary advice."
        ),
        "muskatnuss" to ToxicFoodEnglishCopy(
            name = "Nutmeg & mace",
            toxicAgent = "Myristicin",
            symptoms = "Tremors, disorientation, racing heart, seizures, coma.",
            emergencyAdvice = "Even a pinch can be toxic for small dogs. Contact a vet."
        ),
        "salz_ueberdosierung" to ToxicFoodEnglishCopy(
            name = "Excess salt, pretzels, cured meats & soy sauce",
            toxicAgent = "Sodium chloride (salt poisoning)",
            symptoms = "Extreme thirst, vomiting, diarrhea, brain swelling, seizures.",
            emergencyAdvice = "Salt poisoning can be fatal. Never use salt to induce vomiting! Call an emergency clinic immediately."
        ),
        "zimmerpflanzen_giftig" to ToxicFoodEnglishCopy(
            name = "Monstera, Dieffenbachia, pothos & philodendron",
            toxicAgent = "Insoluble calcium oxalate crystals",
            symptoms = "Intense burning and swelling of tongue and throat, breathing difficulty, heavy drooling.",
            emergencyAdvice = "Keep toxic houseplants out of reach. Go to a vet immediately if oral swelling occurs."
        ),

        // --- CAUTION ---
        "milch_sahne" to ToxicFoodEnglishCopy(
            name = "Cow's milk, cream & coffee creamer",
            toxicAgent = "Lactose (milk sugar)",
            symptoms = "Watery diarrhea, gas, loud stomach noises, abdominal cramps.",
            emergencyAdvice = "Adult dogs and cats produce very little lactase. Use lactose-free pet milk or plain water instead.",
            safeServingTip = "Cottage cheese or plain low-fat quark is low in lactose and usually well tolerated in tiny amounts."
        ),
        "kaese_gelb" to ToxicFoodEnglishCopy(
            name = "Hard & semi-hard cheese (Gouda, Swiss)",
            toxicAgent = "High fat and salt content",
            symptoms = "Diarrhea, weight gain, or pancreas irritation in larger amounts.",
            emergencyAdvice = "A tiny cube to hide a pill is fine occasionally, not as regular food.",
            safeServingTip = "Choose low-fat varieties if needed."
        ),
        "thunfisch_dose" to ToxicFoodEnglishCopy(
            name = "Canned tuna for humans",
            toxicAgent = "Mercury, excess salt & thiaminase",
            symptoms = "With frequent feeding: vitamin E deficiency (steatitis) and heavy-metal accumulation.",
            emergencyAdvice = "Only as a rare treat in spring water (no oil or added salt).",
            safeServingTip = "Prefer cat-specific tuna foods fortified with taurine."
        ),
        "speck_wurst" to ToxicFoodEnglishCopy(
            name = "Salami, ham, bacon & sausages",
            toxicAgent = "Extreme fat, salt & spices (often garlic/onion powder)",
            symptoms = "Acute pancreatitis, severe stomach upset.",
            emergencyAdvice = "Avoid! Fatty grilled meats regularly cause weekend vet emergencies.",
            safeServingTip = "Offer lean, plain boiled chicken breast instead."
        ),
        "pizza_fastfood" to ToxicFoodEnglishCopy(
            name = "Pizza, doner, burgers & fries",
            toxicAgent = "High fat, salt, onion/garlic sauces & hot spices",
            symptoms = "Stomach irritation, vomiting, heartburn, diarrhea, and abdominal pain.",
            emergencyAdvice = "Fast food is unsuitable for pets. Monitor closely after small bites; call a vet if onion/garlic was included.",
            safeServingTip = "Never share fast-food leftovers with pets."
        ),
        "suessigkeiten_zucker" to ToxicFoodEnglishCopy(
            name = "Gummies, candy, sugar & pastries",
            toxicAgent = "Sugar, acids & risk of hidden xylitol/sorbitol",
            symptoms = "GI upset, dental decay, weight gain. If sugar-free: life-threatening xylitol risk for dogs!",
            emergencyAdvice = "Always check the ingredient list! If xylitol/birch sugar is listed, call a vet immediately.",
            safeServingTip = "For something sweet, offer a tiny slice of ripe banana or a blueberry."
        ),
        "brot_teigwaren" to ToxicFoodEnglishCopy(
            name = "Bread, rolls, toast & pasta",
            toxicAgent = "Refined carbs / gluten / mold risk",
            symptoms = "Small plain bites are usually harmless, large amounts cause bloating/weight gain. Moldy bread is highly toxic (mycotoxins)!",
            emergencyAdvice = "Dispose of moldy bread immediately. Small plain crumbs are low risk.",
            safeServingTip = "Well-cooked plain pasta can serve as a small bland-diet carb."
        ),
        "zitrusfruechte" to ToxicFoodEnglishCopy(
            name = "Lemons, limes, oranges & grapefruit",
            toxicAgent = "Essential oils & citric acid",
            symptoms = "Stomach irritation, vomiting, mucosal inflammation. Most pets avoid the scent instinctively.",
            emergencyAdvice = "Do not feed citrus fruits."
        ),
        "paprika_gruen" to ToxicFoodEnglishCopy(
            name = "Green bell pepper (unripe)",
            toxicAgent = "Solanine",
            symptoms = "Stomach discomfort, diarrhea.",
            emergencyAdvice = "Avoid unripe green peppers. Watch for GI upset if a large amount was eaten.",
            safeServingTip = "Fully ripe red or yellow bell pepper (core removed) is tolerated in small bites."
        ),
        "spinat_mange" to ToxicFoodEnglishCopy(
            name = "Spinach & Swiss chard",
            toxicAgent = "Oxalic acid",
            symptoms = "Binds calcium and can stress kidneys (bladder stones) in vulnerable pets.",
            emergencyAdvice = "Only in tiny amounts; avoid for puppies or pets with kidney/bladder disease."
        ),
        "pilze_speise" to ToxicFoodEnglishCopy(
            name = "Button mushrooms & culinary mushrooms",
            toxicAgent = "Hard-to-digest chitin",
            symptoms = "Gas, diarrhea. Wild mushrooms can be fatally toxic!",
            emergencyAdvice = "Never let pets eat wild mushrooms outdoors! Tiny amounts of cooked store-bought mushrooms are usually mild."
        ),

        // --- SAFE ---
        "karotten" to ToxicFoodEnglishCopy(
            name = "Carrots (raw & cooked)",
            toxicAgent = "None",
            symptoms = "None – a great, healthy snack!",
            emergencyAdvice = "Safe.",
            safeServingTip = "Raw carrots help chew exercise for dogs. Long-boiled carrots (Moro soup: boiled 60+ min) are a classic gentle aid for mild diarrhea."
        ),
        "apfel" to ToxicFoodEnglishCopy(
            name = "Apples (core & seeds removed)",
            toxicAgent = "Seeds contain trace cyanide (always remove core)",
            symptoms = "None.",
            emergencyAdvice = "Safe once the core and seeds are removed.",
            safeServingTip = "Provides helpful pectin fiber for gut health."
        ),
        "banane" to ToxicFoodEnglishCopy(
            name = "Banana (ripe)",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe in moderation.",
            safeServingTip = "Rich in potassium, magnesium, and vitamin B6. High in sugar, so keep portions small."
        ),
        "gurke" to ToxicFoodEnglishCopy(
            name = "Cucumber",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "95% water – an ideal low-calorie hydrating snack on hot days."
        ),
        "heidelbeeren" to ToxicFoodEnglishCopy(
            name = "Blueberries",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Packed with antioxidants and vitamins – a great treat for senior pets."
        ),
        "erdbeeren" to ToxicFoodEnglishCopy(
            name = "Strawberries",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Serve fresh and ripe in small pieces."
        ),
        "wassermelone" to ToxicFoodEnglishCopy(
            name = "Watermelon (seedless, no rind)",
            toxicAgent = "Seeds can irritate the gut (remove first)",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Great summer hydration. Do not feed the hard rind."
        ),
        "huhn_gekocht" to ToxicFoodEnglishCopy(
            name = "Plain boiled chicken (boneless, unseasoned)",
            toxicAgent = "Always remove bones before cooking/serving",
            symptoms = "None.",
            emergencyAdvice = "Safe as plain boneless meat.",
            safeServingTip = "Classic bland diet for mild GI upset: 2/3 boiled chicken breast + 1/3 soft-boiled white rice."
        ),
        "rindfleisch_mager" to ToxicFoodEnglishCopy(
            name = "Lean beef (cooked, unseasoned)",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Excellent source of protein and iron when served plain."
        ),
        "kuerbis" to ToxicFoodEnglishCopy(
            name = "Pumpkin (cooked, Hokkaido / butternut)",
            toxicAgent = "None (culinary squash only – never bitter ornamental gourds)",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "A spoonful of plain cooked pumpkin purée helps gently regulate digestion."
        ),
        "zucchini" to ToxicFoodEnglishCopy(
            name = "Zucchini (store-bought, not bitter)",
            toxicAgent = "None (discard immediately if bitter: cucurbitacins)",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Cooked or puréed, a great low-calorie fiber topper."
        ),
        "reis_gekocht" to ToxicFoodEnglishCopy(
            name = "Soft-boiled white rice",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Soft, plain white rice helps soothe an upset stomach."
        ),
        "haferflocken" to ToxicFoodEnglishCopy(
            name = "Oatmeal (cooked in plain water)",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe.",
            safeServingTip = "Source of B vitamins, zinc, and soluble fiber. Serve plain and cooled."
        ),
        "kartoffeln_gekocht" to ToxicFoodEnglishCopy(
            name = "Boiled potatoes (peeled, plain)",
            toxicAgent = "None (cooking breaks down solanine)",
            symptoms = "None.",
            emergencyAdvice = "Safe when fully boiled and unsalted.",
            safeServingTip = "Plain mashed potato is an easy-to-digest carb option."
        ),
        "ei_gekocht" to ToxicFoodEnglishCopy(
            name = "Hard-boiled egg (plain)",
            toxicAgent = "Raw egg white contains avidin – safe once cooked",
            symptoms = "None.",
            emergencyAdvice = "Safe when fully cooked.",
            safeServingTip = "Provides quality protein and fatty acids for coat health."
        ),
        "huettenkaese_quark" to ToxicFoodEnglishCopy(
            name = "Cottage cheese & low-fat quark",
            toxicAgent = "Only trace amounts of lactose",
            symptoms = "None.",
            emergencyAdvice = "Well tolerated in modest amounts.",
            safeServingTip = "Handy plain topper for bland diets."
        ),
        "lachs_fisch" to ToxicFoodEnglishCopy(
            name = "Salmon & white fish (thoroughly cooked)",
            toxicAgent = "Remove every single fish bone first",
            symptoms = "None.",
            emergencyAdvice = "Safe when cooked and boneless.",
            safeServingTip = "Rich in omega-3 fatty acids (EPA/DHA) for joints, heart, and skin."
        ),
        "suesskartoffel" to ToxicFoodEnglishCopy(
            name = "Sweet potato (cooked, plain)",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe when cooked.",
            safeServingTip = "Rich in beta-carotene and fiber. Never feed raw."
        ),
        "erdnussbutter" to ToxicFoodEnglishCopy(
            name = "Pure peanut butter (100% peanuts, NO xylitol or salt)",
            toxicAgent = "WARNING: Some diet brands contain deadly xylitol! Always read the label.",
            symptoms = "Pure peanut butter is safe in moderation.",
            emergencyAdvice = "ONLY feed 100% pure peanut butter without sugar, salt, or sweeteners.",
            safeServingTip = "Great for stuffing enrichment toys in small amounts."
        ),
        "kokosoel" to ToxicFoodEnglishCopy(
            name = "Virgin coconut oil (tiny amounts)",
            toxicAgent = "None",
            symptoms = "None.",
            emergencyAdvice = "Safe in very small amounts.",
            safeServingTip = "High in fat/calories – use sparingly."
        )
    )

    fun localize(item: ToxicFoodItem): ToxicFoodItem {
        val en = entries[item.id] ?: return item.copy(
            sourceLabel = "General reference guide",
            lastReviewed = "Editorial summary",
            reviewStatus = "Not a substitute for a vet"
        )
        return item.copy(
            nameGerman = en.name,
            toxicAgent = en.toxicAgent,
            symptoms = en.symptoms,
            emergencyAdvice = en.emergencyAdvice,
            safeServingTip = en.safeServingTip,
            sourceLabel = "General reference guide",
            lastReviewed = "Editorial summary",
            reviewStatus = "Not a substitute for a vet"
        )
    }

    fun englishName(id: String): String = entries[id]?.name.orEmpty()
    fun englishAgent(id: String): String = entries[id]?.toxicAgent.orEmpty()
    fun englishSymptoms(id: String): String = entries[id]?.symptoms.orEmpty()
}
