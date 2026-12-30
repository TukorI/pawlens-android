package com.example.data.ai

import com.example.model.BehaviorAnalysisResult
import com.example.model.PetSpecies

internal object AiEnglishCopy {

    fun remoteAnalysisFailed(providerLabel: String, errorMessage: String?): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "External image analysis failed",
            emotionCategory = "UNKLAR",
            confidencePercent = 0,
            stressLevel = 0,
            summaryGerman = errorMessage ?: "The request to $providerLabel could not be completed.",
            detailedMeaning = "Check the server URL, model name, API key, and internet connection in Settings.",
            whatToDo = listOf(
                "Open Settings → Photo recognition and tap \"Test connection\".",
                "Alternatively, use a local .tflite model or evaluate body-language cues manually."
            ),
            whatToAvoid = listOf(
                "Do not infer breed or mood from a failed request."
            ),
            expertBioInsight = "Provider: $providerLabel (enabled by you, no Google services).",
            isOfflineEngine = false
        )

    fun noImageModelConfigured(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "No image model configured",
            emotionCategory = "UNKLAR",
            confidencePercent = 0,
            stressLevel = 0,
            summaryGerman = "Your photo was opened locally only — no breed or behavior was automatically detected from the image.",
            detailedMeaning = "In Settings you can either import a local .tflite breed model (e.g., Stanford Dogs or Oxford-IIIT Pet) or optionally enable an external vision provider such as Ollama, OpenRouter, Mistral Pixtral, or Hugging Face.",
            whatToDo = listOf(
                "Open Settings → Photo recognition to set up a .tflite model or an open vision provider.",
                "Or use the Features tab for an immediate offline assessment.",
                "If needed, select your pet's breed manually from the breed list."
            ),
            whatToAvoid = listOf(
                "Do not assume reliable behavior or breed conclusions from a photo alone.",
                "Avoid repeatedly photographing or crowding your pet."
            ),
            expertBioInsight = "Wikipedia and DuckDuckGo are text-only services and cannot analyze uploaded photos.",
            isOfflineEngine = true
        )

    fun localModelReadFailed(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Could not evaluate photo",
            emotionCategory = "UNKLAR",
            confidencePercent = 0,
            stressLevel = 0,
            summaryGerman = "The selected image could not be read or classified by the local model.",
            detailedMeaning = "No behavior or breed assessment was created. Possible causes include an unsupported image format or an incompatible .tflite model.",
            whatToDo = listOf(
                "Pick another JPEG or PNG photo.",
                "Check in Settings whether the imported .tflite model is valid.",
                "Enter the observation manually in the Features tab."
            ),
            whatToAvoid = listOf(
                "Do not draw conclusions from a failed image check.",
                "Do not stress your pet by repeating photos."
            ),
            expertBioInsight = "A failed image check gives no reliable clue about mood or breed.",
            isOfflineEngine = true
        )

    fun noPetDetected(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "No pet clearly detected in image",
            emotionCategory = "UNKLAR",
            confidencePercent = 0,
            stressLevel = 0,
            summaryGerman = "No dog or cat breed could be reliably recognized in this photo. This often happens with poor lighting, distance, or busy backgrounds (such as a sofa or blanket).",
            detailedMeaning = "General offline models only know typical photos of purebred pets and easily confuse everyday objects with the background. They cannot read mood or behavior either.",
            whatToDo = listOf(
                "Choose a closer, well-lit photo of the head and body against a calm background.",
                "Use the Features tab to classify your pet's posture directly.",
                "Optionally enable a vision provider in Settings for stronger breed and behavior descriptions."
            ),
            whatToAvoid = listOf(
                "Do not jump to breed or behavior conclusions from an uncertain photo."
            ),
            expertBioInsight = "This check ran completely offline on your device.",
            isOfflineEngine = true
        )

    fun lowConfidence(topPercent: Int): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Recognition too uncertain",
            emotionCategory = "UNKLAR",
            confidencePercent = topPercent,
            stressLevel = 0,
            summaryGerman = "The similarity score was too low to responsibly suggest a breed.",
            detailedMeaning = "With mixed breeds, puppies/kittens, side angles, or cluttered backgrounds, probability spreads across too many similar classes.",
            whatToDo = listOf(
                "Try a sharper front-facing photo in daylight.",
                "Select the breed manually in the profile if you know it.",
                "Assess the current mood easily in the Features tab."
            ),
            whatToAvoid = listOf(
                "Do not treat low percentages as proof of a breed."
            ),
            expertBioInsight = "Processed completely offline — no data sent.",
            isOfflineEngine = true
        )

    fun dogWarning(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Warning and request for space",
            emotionCategory = "WARNUNG_DISTANZ",
            confidencePercent = 96,
            stressLevel = 9,
            summaryGerman = "Your dog feels strongly pressured or threatened and is clearly asking for distance.",
            detailedMeaning = "Visible teeth, a stiff frozen posture, and a hard stare are serious warning signals. Your dog wants the uncomfortable situation to end, not a conflict.",
            whatToDo = listOf(
                "Immediately increase distance and turn your body slightly sideways",
                "Calmly break eye contact and avoid staring at your dog",
                "Speak in a calm, low voice and ease the situation",
                "Have children or guests step back quietly"
            ),
            whatToAvoid = listOf(
                "Never punish growling or showing teeth — it is a vital early warning",
                "Do not walk toward or lean over the dog",
                "Avoid sudden movements or a loud voice"
            ),
            expertBioInsight = "Good to know: Growling is normal communication. If it is suppressed, a dog loses an important way to warn before reacting.",
            isOfflineEngine = true
        )

    fun dogPlay(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Playful joy and invitation",
            emotionCategory = "SPIEL_AUFREGUNG",
            confidencePercent = 94,
            stressLevel = 2,
            summaryGerman = "Your dog is in great spirits and inviting you or another dog to play.",
            detailedMeaning = "A lowered front body combined with soft eyes and loose movement almost always means: \"What comes next is just for fun.\"",
            whatToDo = listOf(
                "Respond calmly with a favorite toy",
                "Praise in a friendly, relaxed tone",
                "Mix in brief sniffing or tug games"
            ),
            whatToAvoid = listOf(
                "Do not stop play abruptly in frustration",
                "Do not let your dog over-arouse — take a short water break if panting heavily"
            ),
            expertBioInsight = "Good to know: The play bow is one of the most thoroughly studied signals in canine communication.",
            isOfflineEngine = true
        )

    fun dogStress(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Stress and calming signals",
            emotionCategory = "STRESS_BESCHWICHTIGUNG",
            confidencePercent = 91,
            stressLevel = 7,
            summaryGerman = "Your dog feels uneasy or unsure and is trying to calm the situation.",
            detailedMeaning = "Yawning without tiredness, visible whites of the eyes (whale eye), and a tucked tail are classic calming signals described by Turid Rugaas. Your dog wants more calm and space.",
            whatToDo = listOf(
                "Identify the trigger (such as noise, visitors, or crowding) and create space",
                "Offer a sheltered retreat like a bed or open crate",
                "Let your dog decide whether to seek closeness",
                "Pet gently on the chest only if your dog leans in voluntarily"
            ),
            whatToAvoid = listOf(
                "Do not reach over the top of the head",
                "Do not raise your voice or scold nervousness",
                "Do not restrain the dog or force it to endure the trigger"
            ),
            expertBioInsight = "Good to know: Dogs use over 30 calming signals to defuse tension peacefully. Brief lip licking and yawning are among the most common.",
            isOfflineEngine = true
        )

    fun dogStiffWag(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "High arousal and tension",
            emotionCategory = "WARNUNG_DISTANZ",
            confidencePercent = 88,
            stressLevel = 6,
            summaryGerman = "A high, stiffly wagging tail does not automatically mean joy — it often signals clear tension.",
            detailedMeaning = "Not every wag is friendly. When the tail stands straight up and beats in short, tight strokes, the dog is highly alert or ready for conflict.",
            whatToDo = listOf(
                "Calmly interrupt the hard stare and call your dog's name",
                "Redirect focus with a known cue like \"Look\" or \"Watch me\"",
                "Walk in a gentle arc instead of straight toward the trigger"
            ),
            whatToAvoid = listOf(
                "Do not assume your dog \"just wants to say hello\"",
                "Do not jerk the leash — it often increases tension"
            ),
            expertBioInsight = "Good to know: Behavioral studies show tail-wag direction matters — loose right-biased wagging tends to signal curiosity, while stiff left-biased wagging leans toward caution.",
            isOfflineEngine = true
        )

    fun dogRelaxed(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Relaxed and content",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 95,
            stressLevel = 1,
            summaryGerman = "Your dog appears safe, relaxed, and comfortable.",
            detailedMeaning = "Soft facial features, a loosely carried tail, and relaxed muscles indicate a calm state. Your dog feels secure in its surroundings.",
            whatToDo = listOf(
                "Simply enjoy this peaceful moment",
                "Offer gentle petting if your dog welcomes it",
                "Protect quiet rest time (adult dogs often sleep 16 to 18 hours a day)"
            ),
            whatToAvoid = listOf(
                "Do not disturb deep sleep unnecessarily",
                "Avoid waking your dog abruptly or loudly"
            ),
            expertBioInsight = "Good to know: Sleeping relaxed on the side or back with an exposed belly is a strong sign of trust.",
            isOfflineEngine = true
        )

    fun catDefense(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Strong defense and fear",
            emotionCategory = "WARNUNG_DISTANZ",
            confidencePercent = 97,
            stressLevel = 10,
            summaryGerman = "Your cat is on maximum alert and trying to look larger.",
            detailedMeaning = "An arched back with a puffed-up tail is meant to deter threats. The cat feels acutely threatened and may defend itself with claws or teeth if approached.",
            whatToDo = listOf(
                "Stop immediately and slowly step back two or three paces",
                "Leave a clear escape route upward or into a quiet room",
                "Calmly guide children and other pets out of the room",
                "Wait until fur and breathing settle on their own"
            ),
            whatToAvoid = listOf(
                "Never touch or pick up a cat in this state",
                "Do not crowd or corner the cat"
            ),
            expertBioInsight = "Good to know: Fur bristling happens reflexively via tiny muscles at each hair follicle when stress hormones surge.",
            isOfflineEngine = true
        )

    fun catOverstimulation(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Overstimulation and restlessness",
            emotionCategory = "STRESS_BESCHWICHTIGUNG",
            confidencePercent = 92,
            stressLevel = 6,
            summaryGerman = "Your cat is showing early signs of overstimulation — often just before a defensive nip or swat.",
            detailedMeaning = "When the tail tip twitches restlessly or ears flatten sideways, comfort can quickly turn into tension and touch may feel unpleasant.",
            whatToDo = listOf(
                "Calmly pause petting or brushing",
                "Slowly move your hands away and offer space",
                "Let your cat walk away whenever it chooses"
            ),
            whatToAvoid = listOf(
                "Do not keep petting just because it is still purring — cats occasionally purr when stressed",
                "Avoid touching the sensitive belly when ears turn restless"
            ),
            expertBioInsight = "Good to know: Many cats grow sensitive after a few minutes of petting. A brief pause prevents friction reliably.",
            isOfflineEngine = true
        )

    fun catAffection(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Affection and trust",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 96,
            stressLevel = 1,
            summaryGerman = "Your cat is greeting you warmly and showing clear trust.",
            detailedMeaning = "An upright tail with a gently curved tip is a classic greeting signal. Slow blinking is a feline sign of relaxation and affection.",
            whatToDo = listOf(
                "Blink slowly back to return the friendly signal",
                "Offer the back of your hand or a finger to sniff",
                "Scratch cheeks or chin gently if your cat leans in"
            ),
            whatToAvoid = listOf(
                "Do not stare steadily without blinking",
                "Avoid reaching out abruptly"
            ),
            expertBioInsight = "Good to know: Behavioral research from 2020 found cats approach people significantly more often after slow-blinking exchanges.",
            isOfflineEngine = true
        )

    fun catRelaxed(): BehaviorAnalysisResult =
        BehaviorAnalysisResult(
            emotionTitle = "Calm and balanced",
            emotionCategory = "WOHLBEFINDEN",
            confidencePercent = 93,
            stressLevel = 1,
            summaryGerman = "Your cat looks relaxed and enjoys the quiet environment.",
            detailedMeaning = "Ears sit loosely forward, breathing is steady, and paws are often tucked comfortably underneath the body.",
            whatToDo = listOf(
                "Respect the quiet moment",
                "Offer a warm, sunny, or elevated resting perch"
            ),
            whatToAvoid = listOf(
                "Avoid sudden loud noises next to the sleeping spot"
            ),
            expertBioInsight = "Good to know: Adult cats sleep an average of 12 to 16 hours per day, and senior cats often sleep even longer.",
            isOfflineEngine = true
        )

    fun adviceReply(species: PetSpecies, q: String): String {
        val isDog = species == PetSpecies.DOG
        return when {
            q.contains("paw") || q.contains("lick") || q.contains("pfote") || q.contains("lecken") -> {
                if (isDog) {
                    "Frequent paw licking in dogs often has three main causes: 1. Allergies (grass pollen, food sensitivities), 2. Physical irritation (road salt, thorns, burrs between toes), 3. Stress or boredom (compulsive licking). Gently inspect between the toes for redness and rinse paws with lukewarm water after walks."
                } else {
                    "Cats groom thoroughly, but if a paw is licked bare or looks swollen, a claw injury, insect sting, or joint pain (arthritis) is often behind it. Have reddened skin checked by a vet."
                }
            }
            q.contains("carrier") || q.contains("crate") || q.contains("transportbox") || q.contains("box") -> {
                "Stress-free carrier tips: 1. Keep the carrier open in your living space as a cozy den instead of hiding it away. 2. Place a familiar-smelling blanket and occasional treats inside. 3. Only once your pet naps in it willingly, close the door for a few seconds, reward, and reopen immediately. That breaks the link between the carrier and vet trips."
            }
            q.contains("thunder") || q.contains("storm") || q.contains("firework") || q.contains("panic") || q.contains("anxiety") ||
                q.contains("gewitter") || q.contains("silvester") || q.contains("angst") -> {
                "During acute noise anxiety (${species.localizedName(false)}): 1. Offer a darkened, windowless retreat (like a bathroom or cozy corner with blankets). 2. Close blinds and play calm music or soft white noise. 3. Stay steady and reassuring without panicked fussing. 4. For severe phobias, ask your vet in advance about pet-safe calming aids (such as pheromones)."
            }
            q.contains("litter") || q.contains("pee") || q.contains("urin") || q.contains("accident") ||
                q.contains("unsauber") || q.contains("pinkelt") || q.contains("klo") -> {
                if (isDog) {
                    "Sudden house-soiling in dogs is often medical (urinary tract infection, kidney issues, or incontinence). Always have a urine sample checked by a vet first before assuming a behavioral cause like separation anxiety."
                } else {
                    "Litter-box avoidance is a red flag: 1. Very often a painful bladder infection or urinary crystals (FLUTD) is behind it — see a vet promptly! 2. Box setup rule: number of cats + 1 boxes, open trays without hoods, fine unscented clumping litter. 3. Clean accidents only with enzyme cleaner (no ammonia)."
                }
            }
            q.contains("bloat") || q.contains("gdv") || q.contains("magendrehung") ||
                (q.contains("stomach") && (q.contains("hard") || q.contains("swollen"))) -> {
                "🚨 LIFE-THREATENING BLOAT (GDV): Symptoms include unproductive retching, heavy drooling, pacing, shallow breathing, and a tight, drum-like swollen abdomen. This is a critical emergency — shock can follow within 30 to 60 minutes! Call ahead and go straight to the nearest emergency vet clinic."
            }
            q.contains("diarrhea") || q.contains("bland") || q.contains("carrot soup") || q.contains("durchfall") || q.contains("schonkost") -> {
                "Classic gentle first aid for mild upset stomach: Moro's carrot soup. Simmer 500 g peeled carrots in 1 liter of water for a full 60 minutes, blend smoothly, add 3 g table salt, and top back up to 1 liter with boiled water. Long cooking forms oligosaccharides that help keep bacteria from clinging to the gut wall. See a vet immediately for fever, blood, or lethargy!"
            }
            q.contains("grass") || q.contains("gras") -> {
                "Dogs and cats instinctively nibble fresh grass for fiber, folate, gut stimulation, and (for cats) moving hairballs along. As long as the grass is untreated and there is no persistent vomiting or blood, this is usually harmless."
            }
            q.contains("growl") || q.contains("bite") || q.contains("aggress") || q.contains("knurren") || q.contains("beissen") -> {
                "Essential behavior rule: Growling is an indispensable, de-escalating warning saying \"I feel threatened — please give me space.\" Never punish growling! A punished dog may learn to skip the warning and bite without notice next time. Stop the trigger, create distance, and address the root cause."
            }
            q.contains("purr") || q.contains("schnurren") -> {
                "Cats do not only purr when happy! They also purr (at 20–50 Hz) to self-soothe during pain, illness, or intense stress. Research suggests those vibrations may even support bone maintenance and tissue healing."
            }
            q.contains("deworm") || q.contains("worm") || q.contains("parasit") || q.contains("tick") || q.contains("entwurmen") || q.contains("zecke") -> {
                "Parasite prevention tip: Outdoor cats and sniffing dogs face high exposure to tapeworms and roundworms. Vets typically recommend either deworming every 3 months or submitting a 3-day fecal sample every 3 months so medication is used only when needed."
            }
            else -> {
                "Tip for ${species.localizedName(false)}: Well-being grows from species-appropriate enrichment, balanced nutrition, and safe quiet zones. Explore the guides in the Signals tab or use the toxicity checker in the Food menu for detailed practical help."
            }
        }
    }
}
