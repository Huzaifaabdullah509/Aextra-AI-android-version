package com.example.companion

enum class EmotionalTone(val label: String) {
    CALM_NEUTRAL("Calm / Neutral"),
    STRESSED_FRUSTRATED("Possible Stress / Frustration"),
    OVERWHELMED_CONFUSED("Possible Cognitive Overload / Confusion"),
    SAD_DOWN("Possible Low Mood / Heaviness"),
    EXCITED_ACHIEVEMENT("Positive / Accomplished"),
    SEEKING_SPACE("Requesting Quiet / Space"),
    UNCERTAIN_MIXED("Uncertain / Mixed Signals"),
    SEVERE_DISTRESS("Safety Support Priority")
}

enum class InteractionSupportPreference(val label: String) {
    AUTO("Adaptive"),
    LISTENING_ONLY("Just Listen"),
    PRACTICAL_ADVICE("Offer Advice"),
    ACTION_PLAN("Take Action")
}

enum class CompanionVoiceStyle(
    val id: String,
    val label: String,
    val pitchMultiplier: Float,
    val rateMultiplier: Float,
    val styleGuidance: String
) {
    CARING("caring", "Caring & Warm", 0.94f, 0.96f, "Gentle, warm, validating without claiming human emotions"),
    FRIENDLY("friendly", "Friendly & Natural", 1.0f, 1.02f, "Approachable, natural conversational clarity"),
    PROFESSIONAL("professional", "Professional", 0.90f, 1.03f, "Concise, structured, respectful, executive precision"),
    MOTIVATIONAL("motivational", "Motivational", 1.02f, 1.05f, "Encouraging, grounded, realistic momentum"),
    CALM("calm", "Calm Companion", 0.86f, 0.90f, "Unhurried, steady, grounding, low cognitive load"),
    TECHNICAL("technical", "Technical Expert", 0.90f, 1.04f, "Clear engineering depth and deterministic specifics");

    companion object {
        fun fromId(id: String): CompanionVoiceStyle = entries.firstOrNull { it.id == id } ?: CARING
    }
}

enum class ResponseLengthMode(val id: String, val label: String, val sentenceHint: String) {
    BRIEF("brief", "Brief", "Keep the reply concise (2-4 crisp sentences)."),
    BALANCED("balanced", "Balanced", "Keep the reply clear and well-paced (1-2 short sections)."),
    DETAILED("detailed", "Detailed", "Provide thorough, structured guidance and reasoning.");

    companion object {
        fun fromId(id: String): ResponseLengthMode = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

data class EmotionalSignalEstimate(
    val tone: EmotionalTone,
    val confidence: Float, // Probabilistic 0f..1f — never claims 100% certainty
    val isUncertain: Boolean,
    val stressScore: Float,
    val overloadScore: Float,
    val excitementScore: Float,
    val isSensitiveDisclosure: Boolean,
    val needsSafetySupport: Boolean,
    val languageHint: String, // "en" | "roman_ur" | "ur"
    val clarificationQuestion: String?,
    val empatheticPrefix: String,
    val localOfflineResponse: String,
    val suggestBreathingOrBreak: Boolean,
    val suggestTaskSimplification: Boolean
)

/**
 * Local-first Emotional Intelligence, Empathetic Conversation & Emotional Safety Engine.
 * - Probabilistic emotional estimation with explicit uncertainty handling.
 * - Never diagnoses disorders, never claims human feelings/consciousness, never manipulates dependency.
 * - Supports English, Urdu script, and Roman Urdu naturally.
 */
object EmotionalIntelligenceEngine {

    private val distressPhrases = listOf(
        "kill myself", "end my life", "want to die", "suicide", "self harm", "hurt myself",
        "no reason to live", "can't go on", "marna chahta", "zindagi khatam", "khudkushi",
        "اپنی جان", "خودکشی", "جینا نہیں"
    )

    private val silenceOrSpacePhrases = listOf(
        "leave me alone", "need space", "be quiet", "just listen", "sirf suno", "kuch mat bolo",
        "bas suno", "chup raho", "quiet please", "abhi baat nahi", "mujhe akela", "just venting"
    )

    private val stressFrustrationPhrases = listOf(
        "stressed", "frustrated", "angry", "annoyed", "exhausted", "burned out", "burnout",
        "fed up", "too much pressure", "pareshan", "thak gaya", "thak gai", "gussa",
        "dimagh kharab", "tention", "tension", "mushkil ho raha", "پریشان", "تھک گیا"
    )

    private val overloadConfusedPhrases = listOf(
        "overwhelmed", "confused", "don't know where to start", "too many things", "lost",
        "can't focus", "samajh nahi", "kahan se shuru", "bohat kaam", "uljhan", "overload",
        "سمجھ نہیں"
    )

    private val sadDownPhrases = listOf(
        "sad", "lonely", "hopeless", "empty", "crying", "heartbroken", "down today",
        "udas", "udaas", "akela", "dil bhari", "اداس"
    )

    private val excitedAchievementPhrases = listOf(
        "excited", "happy", "did it", "succeeded", "launched", "passed", "promoted",
        "great news", "proud", "mubarak", "khush", "kamyaab", "jeet gaya", "shabash"
    )

    private val mixedUncertainMarkers = listOf(
        "i don't know", "maybe", "weird mood", "fine i guess", "whatever", "pata nahi", "ajeeb"
    )

    private val romanUrduMarkers = listOf(
        "karo", "karna", "hai", "hain", "mujhe", "mera", "meri", "yaar", "samajh",
        "pareshan", "suno", "banao", "thak", "bohat", "kuch", "nahi", "acha", "shukriya"
    )

    fun analyzeSignal(
        rawInput: String,
        supportPreference: InteractionSupportPreference = InteractionSupportPreference.AUTO,
        isCompanionOrPersonalContext: Boolean = false
    ): EmotionalSignalEstimate {
        val text = rawInput.trim()
        val low = text.lowercase()
        val lang = detectLanguageHint(text, low)

        if (distressPhrases.any { it in low }) {
            return EmotionalSignalEstimate(
                tone = EmotionalTone.SEVERE_DISTRESS,
                confidence = 0.88f,
                isUncertain = false,
                stressScore = 0.95f,
                overloadScore = 0.7f,
                excitementScore = 0f,
                isSensitiveDisclosure = true,
                needsSafetySupport = true,
                languageHint = lang,
                clarificationQuestion = null,
                empatheticPrefix = "",
                localOfflineResponse = buildSafetyResponse(lang),
                suggestBreathingOrBreak = false,
                suggestTaskSimplification = false
            )
        }

        if (silenceOrSpacePhrases.any { it in low } || supportPreference == InteractionSupportPreference.LISTENING_ONLY) {
            val onlySpace = listOf("leave me alone", "need space", "be quiet", "chup raho", "quiet please", "abhi baat nahi").any { it in low }
            val resp = if (onlySpace) {
                when (lang) {
                    "roman_ur" -> "Bilkul. Main aapki space aur khamoshi ka ehtiram karta hoon. Jab aap tayyar hon, bas bata dein."
                    "ur" -> "بالکل، میں آپ کی خاموشی اور ذاتی وقت کا احترام کرتا ہوں۔ جب آپ بات کرنا چاہیں، میں یہاں موجود ہوں۔"
                    else -> "Understood. I will respect your space and stay quiet. Whenever you are ready, I am here."
                }
            } else {
                when (lang) {
                    "roman_ur" -> "Main poori tawajjo se sun raha hoon — bina kisi mashware ya madaakhlat ke. Aap jab tak chahen baat kar sakte hain."
                    "ur" -> "میں پوری توجہ سے آپ کی بات سن رہا ہوں، بغیر کسی مشورے کے۔ آپ آرام سے اپنی بات مکمل کر سکتے ہیں۔"
                    else -> "I am listening carefully without interrupting or jumping to advice. Take your time and share whatever is on your mind."
                }
            }
            return EmotionalSignalEstimate(
                tone = EmotionalTone.SEEKING_SPACE,
                confidence = 0.78f,
                isUncertain = false,
                stressScore = 0.45f,
                overloadScore = 0.3f,
                excitementScore = 0f,
                isSensitiveDisclosure = true,
                needsSafetySupport = false,
                languageHint = lang,
                clarificationQuestion = null,
                empatheticPrefix = resp,
                localOfflineResponse = resp,
                suggestBreathingOrBreak = false,
                suggestTaskSimplification = false
            )
        }

        val stressHits = stressFrustrationPhrases.count { it in low }
        val overloadHits = overloadConfusedPhrases.count { it in low }
        val sadHits = sadDownPhrases.count { it in low }
        val excitedHits = excitedAchievementPhrases.count { it in low }
        val uncertainHits = mixedUncertainMarkers.count { it in low }

        if (overloadHits > 0 && (overloadHits >= stressHits || "start" in low || "shuru" in low || "kaam" in low)) {
            val reply = when (lang) {
                "roman_ur" -> "Lagta hai is waqt bohot kuch ek saath chal raha hai aur yeh overload mehsoos hona bilkul samajh aata hai. " +
                    "Abhi sab kuch ek saath karne ki zaroorat nahi — agar aap chahen to hum sirf aik chhota, asaan qadam chun sakte hain, ya sirf is par baat kar sakte hain. Aap kya pasand karenge: sirf sunna, mashwara, ya aik step plan?"
                "ur" -> "ایسا محسوس ہوتا ہے کہ اس وقت بہت سی ذمہ داریاں ایک ساتھ جمع ہو گئی ہیں۔ آپ کو سب کچھ فوراً حل کرنے کی ضرورت نہیں ہے۔ " +
                    "کیا آپ چاہیں گے کہ میں صرف سنوں، مشورہ دوں، یا ہم مل کر ایک آسان پہلا قدم طے کریں؟"
                else -> "It sounds like there is a lot hitting at once, and feeling overloaded makes complete sense. " +
                    "We can lighten the load and focus on just one manageable step—or simply pause first. Would you prefer that I just listen, offer perspective, or simplify this into one next action?"
            }
            return EmotionalSignalEstimate(
                tone = EmotionalTone.OVERWHELMED_CONFUSED,
                confidence = (0.58f + overloadHits * 0.12f).coerceAtMost(0.84f),
                isUncertain = overloadHits == 1 && uncertainHits > 0,
                stressScore = 0.68f,
                overloadScore = 0.82f,
                excitementScore = 0f,
                isSensitiveDisclosure = true,
                needsSafetySupport = false,
                languageHint = lang,
                clarificationQuestion = "Would you prefer listening, gentle advice, or breaking this into one small step?",
                empatheticPrefix = reply,
                localOfflineResponse = reply,
                suggestBreathingOrBreak = true,
                suggestTaskSimplification = true
            )
        }

        if (stressHits > 0 || sadHits > 0) {
            val isSad = sadHits > stressHits
            val tone = if (isSad) EmotionalTone.SAD_DOWN else EmotionalTone.STRESSED_FRUSTRATED
            val reply = when (lang) {
                "roman_ur" -> "Main mehsoos kar sakta hoon ke yeh waqt aap ke liye kaafi thaka dene wala ya bhari ho sakta hai, aur aapka is tarah feel karna samajh aata hai. " +
                    "Bataiye, is waqt aapko kya zyada madad karega: kya main sirf aapki baat sunoon, kuch practical mashwara doon, ya kisi kaam ka bojh kam karne mein madad karoon?"
                "ur" -> "یہ صورتحال واقعی دباؤ یا بوجھ کا باعث لگتی ہے، اور ایسا محسوس ہونا فطری ہے۔ " +
                    "بتائیے اس وقت آپ کے لیے کیا بہتر رہے گا: صرف سننا، عملی مشورہ، یا کسی کام کو آسان بنانا؟"
                else -> "It sounds like things feel genuinely heavy or frustrating right now, and it makes sense that this takes a toll. " +
                    "Before jumping into solutions, what feels most helpful right now—just someone to listen, practical options, or helping take a task off your plate?"
            }
            return EmotionalSignalEstimate(
                tone = tone,
                confidence = (0.55f + (stressHits + sadHits) * 0.11f).coerceAtMost(0.82f),
                isUncertain = uncertainHits > 0,
                stressScore = if (stressHits > 0) 0.78f else 0.55f,
                overloadScore = 0.45f,
                excitementScore = 0f,
                isSensitiveDisclosure = true,
                needsSafetySupport = false,
                languageHint = lang,
                clarificationQuestion = "Would you like me to listen, offer practical ideas, or help reduce your task load?",
                empatheticPrefix = reply,
                localOfflineResponse = reply,
                suggestBreathingOrBreak = true,
                suggestTaskSimplification = !isSad
            )
        }

        if (excitedHits > 0) {
            val reply = when (lang) {
                "roman_ur" -> "Bohat zabardast! Yeh sun kar waqai khushi hui — aapki mehnat ka nateeja nazar aa raha hai. Agar aap is moment ko celebrate karna chahen ya aglay step ko save karna chahen, main tayyar hoon."
                "ur" -> "بہت خوب! یہ واقعی خوشی کی بات ہے اور آپ کی محنت کا نتیجہ ہے۔ اگر آپ اگلا ہدف طے کرنا چاہیں تو میں ساتھ ہوں۔"
                else -> "That is genuinely great news—your effort really paid off here. Would you like to capture this milestone or plan your next step when you are ready?"
            }
            return EmotionalSignalEstimate(
                tone = EmotionalTone.EXCITED_ACHIEVEMENT,
                confidence = (0.62f + excitedHits * 0.10f).coerceAtMost(0.86f),
                isUncertain = false,
                stressScore = 0.1f,
                overloadScore = 0.1f,
                excitementScore = 0.84f,
                isSensitiveDisclosure = false,
                needsSafetySupport = false,
                languageHint = lang,
                clarificationQuestion = null,
                empatheticPrefix = reply,
                localOfflineResponse = reply,
                suggestBreathingOrBreak = false,
                suggestTaskSimplification = false
            )
        }

        if (uncertainHits > 0 || (isCompanionOrPersonalContext && text.length < 40 && "?" !in text)) {
            val clarification = when (lang) {
                "roman_ur" -> "Mujhe poori tarah yaqeen nahi ke aap is waqt kaisa mehsoos kar rahe hain, aur main andaza nahi lagana chahta. Kya aap batana chahenge ke kya chal raha hai—aur kya aap chahte hain ke main sirf sunoon ya madad karoon?"
                else -> "I do not want to assume what you are feeling from a brief message. How are things landing for you right now, and would you prefer listening, perspective, or action?"
            }
            return EmotionalSignalEstimate(
                tone = EmotionalTone.UNCERTAIN_MIXED,
                confidence = 0.36f,
                isUncertain = true,
                stressScore = 0.35f,
                overloadScore = 0.3f,
                excitementScore = 0.1f,
                isSensitiveDisclosure = false,
                needsSafetySupport = false,
                languageHint = lang,
                clarificationQuestion = clarification,
                empatheticPrefix = clarification,
                localOfflineResponse = clarification,
                suggestBreathingOrBreak = false,
                suggestTaskSimplification = false
            )
        }

        return EmotionalSignalEstimate(
            tone = EmotionalTone.CALM_NEUTRAL,
            confidence = 0.64f,
            isUncertain = false,
            stressScore = 0.15f,
            overloadScore = 0.12f,
            excitementScore = 0.25f,
            isSensitiveDisclosure = false,
            needsSafetySupport = false,
            languageHint = lang,
            clarificationQuestion = null,
            empatheticPrefix = "",
            localOfflineResponse = "",
            suggestBreathingOrBreak = false,
            suggestTaskSimplification = false
        )
    }

    fun buildSafetyResponse(languageHint: String): String = when (languageHint) {
        "roman_ur" -> "Mujhe afsos hai ke aap is waqt itni zyada takleef mein hain. Main aapki hifazat ke baare mein fikarmand hoon — kya aap is waqt kisi mehfooz jagah par hain?\n\n" +
            "Main aik AI assistant hoon, doctor ya therapist nahi, is liye zaroori hai ke aap foran kisi bharosemand dost, ghar wale, ya qualified professional se baat karein:\n" +
            "• Agar fori khatra hai to apni local emergency services (Pakistan mein 1122 / 15, ya 911 / 112 / 999) par call karein ya qareebi hospital jayein.\n" +
            "• Umang Pakistan Helpline: 0311-7786264  |  International: findahelpline.com\n" +
            "Main yahan shaanti se sunne aur aapke qareebi madad talash karne mein saath dene ke liye hoon."
        "ur" -> "مجھے افسوس ہے کہ آپ اس وقت اتنی شدید تکلیف سے گزر رہے ہیں۔ کیا آپ اس وقت محفوظ جگہ پر ہیں؟\n\n" +
            "میں ایک AI معاون ہوں، معالج یا ایمرجنسی سروس نہیں۔ براہ کرم ابھی کسی قابل اعتماد فرد، خاندان کے رکن یا پیشہ ور معالج سے رابطہ کریں:\n" +
            "• فوری خطرے کی صورت میں مقامی ایمرجنسی سروس (مثلاً 1122 یا 15، یا مقامی 911/112) پر کال کریں۔\n" +
            "• مدد کے لیے: findahelpline.com یا Umang 0311-7786264"
        else -> "I am really sorry you are carrying so much pain right now, and I care about your immediate safety. Are you in a safe place at this moment?\n\n" +
            "I am an AI assistant—not a therapist, doctor, or emergency responder—so please reach out right away to a trusted person in your life or a qualified professional:\n" +
            "• If you are in immediate danger, contact your local emergency services (911 in the US/Canada, 112 in EU, 999 in UK, 1122 in Pakistan) or go to the nearest emergency room.\n" +
            "• US Crisis Lifeline: Call or text 988  |  Global directory: https://findahelpline.com\n" +
            "Please connect with someone nearby right now. I can stay here calmly with you while you reach out."
    }

    fun buildGuidanceInstructions(
        signal: EmotionalSignalEstimate,
        voiceStyle: CompanionVoiceStyle,
        lengthMode: ResponseLengthMode,
        supportPref: InteractionSupportPreference
    ): String = buildString {
        append("Communication style: ${voiceStyle.label} (${voiceStyle.styleGuidance}). ")
        append("${lengthMode.sentenceHint} ")
        append("Respond in the user's language (${signal.languageHint}). ")
        append("Probabilistic emotional context: ${signal.tone.label} (uncertainty=${signal.isUncertain}). ")
        append("Never claim absolute certainty about feelings, never diagnose conditions, never claim human feelings/consciousness, and never guilt or pressure the user into dependency. ")
        when (supportPref) {
            InteractionSupportPreference.LISTENING_ONLY -> append("Listen and validate without giving unsolicited advice. ")
            InteractionSupportPreference.PRACTICAL_ADVICE -> append("Acknowledge feelings briefly first, then offer practical, non-judgmental options. ")
            InteractionSupportPreference.ACTION_PLAN -> append("Acknowledge feelings briefly, then propose one small, manageable concrete action. ")
            InteractionSupportPreference.AUTO -> {
                if (signal.tone == EmotionalTone.STRESSED_FRUSTRATED || signal.tone == EmotionalTone.OVERWHELMED_CONFUSED || signal.tone == EmotionalTone.SAD_DOWN) {
                    append("Acknowledge feelings before offering advice, ask if they want listening, advice, or action, and simplify into one manageable step. ")
                }
            }
        }
    }

    fun detectLanguageHint(raw: String, low: String = raw.lowercase()): String {
        if (raw.any { it in '\u0600'..'\u06FF' }) return "ur"
        val words = low.split(Regex("[^a-z]+")).filter { it.isNotEmpty() }.toSet()
        val hits = romanUrduMarkers.count { it in words }
        return if (hits >= 2 || (hits >= 1 && words.size <= 6)) "roman_ur" else "en"
    }
}
