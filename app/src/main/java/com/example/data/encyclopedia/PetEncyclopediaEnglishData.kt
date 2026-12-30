package com.example.data.encyclopedia

internal data class EncyclopediaEnglishCopy(
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val summary: String,
    val fullExplanation: String,
    val practicalTip: String
)

internal object PetEncyclopediaEnglishData {

    private val entries: Map<String, EncyclopediaEnglishCopy> = mapOf(
        "dog_calming_signals" to EncyclopediaEnglishCopy(
            title = "Calming Signals",
            subtitle = "The subtle diplomacy of dogs described by Turid Rugaas",
            categoryLabel = "BODY LANGUAGE",
            summary = "Dogs use subtle cues like turning the head away, blinking, and lip licking to defuse tension early.",
            fullExplanation = "Long before a dog growls or snaps, it sends dozens of calming signals. These include turning the eyes away, licking the nose, slowing down movement, freezing, or curving around other dogs. They calm both others and the dog's own arousal level.",
            practicalTip = "Watch for lip licking and head turns at the vet or during head petting: your dog is politely asking for a little more space. Reward that communication by stepping back slightly."
        ),
        "dog_shake" to EncyclopediaEnglishCopy(
            title = "The Shake-Off After Stress",
            subtitle = "A dog's biological nervous-system reset",
            categoryLabel = "BODY LANGUAGE",
            summary = "When dogs shake off while completely dry, they rapidly release adrenaline and tension.",
            fullExplanation = "After meeting another dog, visiting the vet, or being handled by a stranger, dogs often shake from nose to tail even without water. Ethologists call this a displacement/release behavior: the parasympathetic system takes back over, muscles loosen, and heart rate drops.",
            practicalTip = "Treat a shake-off as good news! It means: 'That moment was intense, and I just reset myself.'"
        ),
        "dog_yawn" to EncyclopediaEnglishCopy(
            title = "Yawning: Tired or Stressed?",
            subtitle = "Brain cooling and de-escalation signal",
            categoryLabel = "BODY LANGUAGE",
            summary = "A dog yawning during an active moment is rarely sleepy – it is asking for calm and space.",
            fullExplanation = "When someone leans over a dog, hugs it tightly, or crowds it and the dog yawns, it signals discomfort. Inhaling cool air also helps lower sympathetic arousal.",
            practicalTip = "Try a soft yawn and turn your gaze slightly away when your dog looks tense. Many dogs visibly relax in response."
        ),
        "dog_zoomies" to EncyclopediaEnglishCopy(
            title = "The 'Zoomies' (FRAPs)",
            subtitle = "Frenetic Random Activity Periods explained",
            categoryLabel = "PSYCHOLOGY",
            summary = "Wild bursts of running in circles after a bath or walk are a healthy pressure valve.",
            fullExplanation = "Scientists call these Frenetic Random Activity Periods (FRAPs). They happen when pent-up stress (e.g. after a bath or sitting still) or pure joy releases as sudden physical energy.",
            practicalTip = "Smile and clear slippery obstacles or glass doors. Don't try to grab your dog – the burst usually ends on its own in 1–2 minutes."
        ),
        "dog_head_tilt" to EncyclopediaEnglishCopy(
            title = "Tilting the Head When You Speak",
            subtitle = "Why dogs tilt their heads so intently",
            categoryLabel = "PSYCHOLOGY",
            summary = "Dogs tilt their heads to pinpoint sound direction and see our facial expressions past their muzzle.",
            fullExplanation = "Tilting adjusts ear alignment to locate interesting tones accurately. For longer-muzzled dogs, it also moves the snout out of the way so they can clearly read our mouth and expressions.",
            practicalTip = "A head tilt shows focused attention and curiosity – praise your dog for checking in with you."
        ),
        "dog_separation_anxiety" to EncyclopediaEnglishCopy(
            title = "Being Alone & Separation Stress",
            subtitle = "Helping dogs relax calmly while home alone",
            categoryLabel = "TRAINING",
            summary = "True alone-time comfort means sleeping calmly, not merely enduring silence.",
            fullExplanation = "Dogs are deeply social companions. Being alone only feels safe when built up in tiny steps. Separation distress can appear as howling, scratching doors, drooling, or indoor accidents.",
            practicalTip = "Start with seconds: step out of the room, close the door, and return calmly after 5 seconds before stress builds. Only increase duration while your dog remains relaxed."
        ),
        "dog_resource_guarding" to EncyclopediaEnglishCopy(
            title = "Resource Guarding: Why Punishment Backfires",
            subtitle = "Trade chews and toys instead of snatching them away",
            categoryLabel = "TRAINING",
            summary = "Forcibly taking food increases fear of loss and raises bite risk.",
            fullExplanation = "Securing valuable food is completely natural for dogs. Regularly confiscating bowls teaches them that humans steal food. A growl is a polite warning signal that should never be punished.",
            practicalTip = "Practice 'trading up': offer an even higher-value treat, wait for your dog to drop the item voluntarily, reward, and often give the original item back."
        ),
        "cat_purr" to EncyclopediaEnglishCopy(
            title = "The Secret of Purring",
            subtitle = "Low-frequency vibrations from 25 to 150 Hz",
            categoryLabel = "SOUNDS",
            summary = "Cats purr when content – but also when hurt or frightened to self-soothe.",
            fullExplanation = "Low-frequency purring vibrations (roughly 25–150 Hz) may support tissue and bone recovery while releasing calming endorphins. A cat purring at the vet or while hunched up is often coping with pain or anxiety.",
            practicalTip = "Read the whole picture: relaxed on your lap = comfort. Hunched, hidden, and purring constantly = have a vet check for pain."
        ),
        "cat_kneading" to EncyclopediaEnglishCopy(
            title = "Kneading ('Making Biscuits')",
            subtitle = "Comfort reflex from kittenhood",
            categoryLabel = "PSYCHOLOGY",
            summary = "Rhythmically pushing paws into a blanket or lap is a strong sign of trust and comfort.",
            fullExplanation = "Newborn kittens knead their mother to stimulate milk flow. Adult cats keep the reflex when they feel deeply safe. Scent glands on their paw pads also mark you as familiar and safe.",
            practicalTip = "Place a folded blanket over your legs to protect against sharp claws. Never scold a cat for kneading."
        ),
        "feline_slow_blink" to EncyclopediaEnglishCopy(
            title = "The Slow Blink ('Cat Kiss')",
            subtitle = "Saying 'I trust you' in cat body language",
            categoryLabel = "BODY LANGUAGE",
            summary = "Slowly closing and opening the eyes signals peaceful intent and trust.",
            fullExplanation = "In predator communication, unblinking staring signals tension or confrontation. Deliberately closing the eyes shows a cat feels completely safe around you.",
            practicalTip = "Look softly at your cat, slowly close your eyes for 2 seconds, then open them. Many cats blink back right away."
        ),
        "cat_tail_language" to EncyclopediaEnglishCopy(
            title = "Cat Tail Language",
            subtitle = "From an upright question mark to a thrashing tail",
            categoryLabel = "BODY LANGUAGE",
            summary = "A cat's tail is one of its clearest mood indicators.",
            fullExplanation = "A straight upright tail with a soft curve at the tip signals a friendly greeting. A twitching tip shows focus or mild tension. Heavy side-to-side thrashing means overstimulation or readiness to defend.",
            practicalTip = "Stop petting as soon as the tail begins swishing briskly side to side – otherwise a warning nip often follows seconds later."
        ),
        "cat_petting_aggression" to EncyclopediaEnglishCopy(
            title = "Petting-Induced Overstimulation",
            subtitle = "Why cats sometimes nip during gentle petting",
            categoryLabel = "PSYCHOLOGY",
            summary = "A sudden nip while being petted is usually sensory overload, not spite.",
            fullExplanation = "Cats have very sensitive nerve endings in their hair follicles. Repetitive strokes along the back, belly, or tail base can switch from pleasant to uncomfortable. Early warnings include ears turning sideways, wide pupils, and a twitching tail tip.",
            practicalTip = "Stick to the cheeks, chin, and around the ears – most cats tolerate longer petting there. Respect early stop signals immediately."
        ),
        "first_aid_tpr" to EncyclopediaEnglishCopy(
            title = "First Aid: T-P-R Vital Signs",
            subtitle = "Temperature, pulse, and breathing in dogs and cats",
            categoryLabel = "HEALTH",
            summary = "In an emergency, knowing normal vital signs helps you report accurately to your vet.",
            fullExplanation = "Normal adult dog ranges: temperature 37.5–39.0 °C (99.5–102.2 °F), pulse 70–120 bpm (large breeds slower), breathing 15–30/min. Adult cat ranges: temperature 38.0–39.2 °C (100.4–102.5 °F), pulse 140–200 bpm, breathing 20–30/min. Gum capillary refill time should be under 2 seconds.",
            practicalTip = "Practice gently finding the femoral pulse inside the upper thigh while your pet is calm so you're prepared in an emergency."
        ),
        "gastric_torsion" to EncyclopediaEnglishCopy(
            title = "Bloat / Gastric Torsion (GDV)",
            subtitle = "Life-threatening emergency: every minute counts",
            categoryLabel = "HEALTH",
            summary = "A hard swollen belly and unproductive retching require immediate emergency surgery.",
            fullExplanation = "Deep-chested large breeds (Great Danes, Shepherds, Retrievers, Boxers) are at highest risk. The stomach twists, trapping gas and cutting off blood flow. Warning signs: retching with only white foam, restless pacing, frantic panting, and asymmetrical belly swelling.",
            practicalTip = "Drive to the nearest emergency vet clinic IMMEDIATELY and call ahead! Avoid heavy exercise for ~2 hours after meals."
        ),
        "poison_emergency" to EncyclopediaEnglishCopy(
            title = "Poison Emergency: Immediate Steps",
            subtitle = "What to do if your pet ate chocolate, xylitol, or another toxin",
            categoryLabel = "HEALTH",
            summary = "Never induce vomiting on your own – save the packaging and call a vet clinic immediately.",
            fullExplanation = "With poisoning, fast action matters. Vomiting may only be induced by a vet with medication because caustic substances can severely burn the esophagus twice. Prepare: what was eaten, when, how much, and your pet's weight.",
            practicalTip = "Save your nearest 24-hour emergency vet clinic number directly in PawLens!"
        ),
        "moro_soup" to EncyclopediaEnglishCopy(
            title = "Moro Carrot Soup",
            subtitle = "Traditional supportive recipe for mild diarrhea",
            categoryLabel = "HEALTH",
            summary = "Simmering carrots for 60+ minutes produces sugars that help bind certain gut bacteria.",
            fullExplanation = "Named after pediatrician Ernst Moro: boiling 500 g of carrots in 1 liter of water for at least 60 minutes releases oligogalacturonides. These resemble gut-wall receptors so some bacteria attach to them and pass harmlessly.",
            practicalTip = "Recipe: simmer 500 g carrots in 1 L water for 60–90 min, blend smooth, top back up to 1 L with water, and offer small lukewarm portions. Seek vet care if diarrhea persists, contains blood, or affects a puppy/kitten."
        ),
        "senior_pet_care" to EncyclopediaEnglishCopy(
            title = "Senior Pet Care: Arthritis & Cognitive Support",
            subtitle = "Making golden years comfortable for older dogs and cats",
            categoryLabel = "HEALTH",
            summary = "Night pacing and confusion can be early signs of cognitive dysfunction (CDS).",
            fullExplanation = "Joints and brains age in pets just as in people. Non-slip rugs, ramps, raised bowls, and calm routines make daily life easier. Omega-3 fatty acids (EPA/DHA) and vet-approved care help support mobility and comfort.",
            practicalTip = "For cats aged 8+, ask your vet about annual blood pressure and kidney checks (SDMA/creatinine)."
        ),
        "dog_cat_integration" to EncyclopediaEnglishCopy(
            title = "Introducing Dogs and Cats Safely",
            subtitle = "Step-by-step introductions without chases or scratches",
            categoryLabel = "TRAINING",
            summary = "Scent swapping and high escape routes for the cat are the keys to harmony.",
            fullExplanation = "Dogs and cats speak opposite body languages: a wagging tail means excitement in dogs, irritation in cats. Gradual scent exchange, baby gates, and calm leashed sessions prevent chasing.",
            practicalTip = "Always ensure the cat has elevated safe zones the dog cannot reach. Reward the dog for looking calmly at the cat and turning back toward you."
        )
    )

    fun localize(article: EncyclopediaArticle): EncyclopediaArticle {
        val en = entries[article.id] ?: return article.copy(
            sourceLabel = "Behavior & everyday care guide",
            lastReviewed = "Editorial summary",
            reviewStatus = "Not a substitute for a vet"
        )
        return article.copy(
            titleGerman = en.title,
            subtitleGerman = en.subtitle,
            category = en.categoryLabel,
            summary = en.summary,
            fullExplanation = en.fullExplanation,
            practicalTip = en.practicalTip,
            sourceLabel = "Behavior & everyday care guide",
            lastReviewed = "Editorial summary",
            reviewStatus = "Not a substitute for a vet"
        )
    }

    fun matchesEnglish(id: String, q: String): Boolean {
        val en = entries[id] ?: return false
        return en.title.lowercase().contains(q) ||
            en.subtitle.lowercase().contains(q) ||
            en.categoryLabel.lowercase().contains(q) ||
            en.summary.lowercase().contains(q) ||
            en.fullExplanation.lowercase().contains(q)
    }
}
