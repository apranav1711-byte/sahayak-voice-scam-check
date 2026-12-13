package com.sahayak.scamguard

enum class Verdict { LISTENING, SAFE, UNSURE, SCAM }

data class Signal(val code: String, val label: String)

data class Result(
    val verdict: Verdict,
    val score: Int,
    val signals: List<Signal>,
    val genuineWarning: Boolean,
    val context: String = "",
)

/** Offline multilingual scam detector. Same rules as the web version (analyzer.js). No network needed. */
object Analyzer {
    private class Cat(val weight: Int, val label: String, val terms: List<String>)

    private val cats = linkedMapOf(
        "sensitive" to Cat(5, "Asks for OTP / PIN / password", listOf(
            "o t p", "o.t.p", "ओ टी पी", "otp", "ओटीपी", "ओटिपी", "ஓடிபி", "ఓటీపీ", "ওটিপি", "cvv", "pin$", "password", "पासवर्ड", "पिन",
            "card number", "कार्ड नंबर", "कार्ड का नंबर", "upi pin", "verification code", "code batao", "कोड बताओ")),
        "remote" to Cat(5, "Asks to install a remote-control app", listOf(
            "anydesk", "any desk", "teamviewer", "quicksupport", "quick support", "screen share", "apk",
            "install this application", "install this app", "app download", "एनीडेस्क", "स्क्रीन शेयर", "ऐप डाउनलोड", "ऐप इंस्टॉल")),
        "prize" to Cat(5, "Lottery / prize claim", listOf(
            "lottery", "lucky draw", "you won", "you have won", "prize", "kbc", "लॉटरी", "इनाम", "जीते हैं",
            "जीता है", "லாட்டரி", "பரிசு", "బహుమతి", "లాటరీ", "পুরস্কার", "লটারি", "बक्षीस")),
        "digitalArrest" to Cat(5, "\"Digital arrest\" / fake officer threat", listOf(
            "digital arrest", "डिजिटल अरेस्ट", "narcotics", "money laundering", "मनी लॉन्ड्रिंग", "ड्रग्स")),
        "money" to Cat(4, "Asks to send money first", listOf(
            "money$", "पैसे", "ਪੈਸੇ", "பணம்", "డబ్బు", "টাকা", "processing fee", "registration fee", "send money", "transfer money", "paisa bhejo", "paise bhejo",
            "gift card", "collect request", "पैसे भेजो", "पैसे भेज", "पैसा भेजो", "पैसे ट्रांसफर", "பணம் அனுப்ப",
            "డబ్బు పంపు", "টাকা পাঠান", "पैसे पाठवा")),
        // What a user says during a live call: "he is asking for money / threatening me".
        "demand" to Cat(5, "Caller demands money", listOf(
            "paisa maang", "paise maang", "paisa mang", "paise mang", "asking for money", "wants money", "demanding money",
            "पैसे मांग", "पैसा मांग", "पैसे माँग", "पैसा माँग", "பணம் கேட்கிறார்", "డబ్బు అడుగుతున్నాడు", "টাকা চাইছে", "पैसे मागत")),
        "reported" to Cat(5, "Caller is threatening you", listOf(
            "dhamki de", "dhamka", "threatening", "threatens", "धमकी दे", "धमका रहा", "धमकी दी", "மிரட்டுகிறார்", "బెదిరిస్తున్నాడు", "হুমকি দিচ্ছে", "धमकी देत")),
        "kyc" to Cat(3, "Fake KYC / account update", listOf(
            "kyc", "केवाईसी", "கேஒய்சி", "கேவைசி", "కేవైసీ", "কেওয়াইসি", "pan update", "aadhaar update", "आधार अपडेट")),
        "threat" to Cat(3, "Threat: block / arrest / legal action", listOf(
            "block", "suspend", "arrest", "legal action", "jail", "dhamki", "threat", "धमकी", "धमका", "மிரட்ட", "బెదిరిం", "হুমকি", "sim band", "band ho", "ब्लॉक", "बंद हो",
            "बंद कर", "गिरफ्तार", "जेल", "अटक", "முடக்க", "கைது", "అరెస్ట్", "బ్లాక్", "গ্রেপ্তার", "ব্লক")),
        "loan" to Cat(3, "Loan-app pressure", listOf(
            "instant loan", "loan app", "recovery agent", "photo viral", "लोन ऐप", "लोन", "बदनाम", "loan")),
        "link" to Cat(3, "Suspicious link", listOf(
            "link$", "लिंक", "லிங்க்", "లింక్", "লিঙ্ক", "click the link", "click this link", "link par click", "bit.ly", "tinyurl", "http", ".apk",
            "लिंक पर क्लिक", "लिंक खोल")),
        "impersonation" to Cat(2, "Pretends to be bank / officer", listOf(
            "bank officer", "bank manager", "reserve bank", "rbi$", "cbi$", "trai$", "customs",
            "income tax", "bank se bol", "बैंक से बोल", "बैंक मैनेजर", "आरबीआई", "कस्टम", "आयकर")),
        "urgency" to Cat(2, "Creates urgency", listOf(
            "urgent", "immediately", "right now", "turant", "abhi$", "jaldi", "24 hours", "24 ghante", "तुरंत",
            "अभी", "जल्दी", "24 घंटे", "உடனடி", "உடனே", "వెంటనే", "এখনই", "लगेच")),
    )

    // "Do not share your OTP" is a warning, not a request.
    private val safeAdvice = listOf(
        "do not share", "don't share", "dont share", "never share", "never ask", "do not disclose",
        "mat batao", "mat batana", "mat bhejo", "मत बताओ", "मत भेजो", "mat batayen", "mat bataye", "na batayen", "share na kare", "share na karen", "kisi ko na",
        "साझा न करें", "न बताएं", "न बताये", "शेयर न करें", "किसी को न", "कोई नहीं मांगता", "कभी न बताएं",
        "பகிர வேண்டாம்", "பகிராதீர்கள்", "పంచుకోవద్దు", "చెప్పవద్దు", "শেয়ার করবেন না", "শেয়ার করবেন না", "सांगू नका", "शेअर करू नका",
    )

    private val requests = listOf("tell", "send", "share", "give", "read out", "forward", "provide", "disclose", "batao", "bhejo", "bhejiye", "bhejie", "bataiye", "बताइए", "भेजिए", "maang", "mang", "बताओ", "बताएं", "भेजो", "मांग", "माँग", "सांगा", "पाठवा", "சொல்லுங்கள்", "அனுப்ப", "చెప్పండి", "పంపు", "বলুন", "পাঠান")

    private val bank = listOf("bank", "payment", "account", "login", "upi", "card", "password", "cvv", "kyc", "withdraw", "transfer", "refund", "बैंक", "खाता", "लॉगिन", "पैसे भेज", "வங்கி", "బ్యాంక్", "ব্যাংক", "बँक", "लॉगिन", "பணம் செலுத்த", "లాగిన్", "লগইন")
    private val delivery = listOf("delivery", "parcel", "amazon", "flipkart", "courier", "डिलीवरी", "पार्सल", "டெலிவரி", "பார்சல்", "డెలివరీ", "পার্সেল", "ডেলিভারি", "डिलिव्हरी")
    private val ride = listOf("uber", "ola$", "ride", "cab$", "taxi", "कैब", "राइड", "टैक्सी", "டாக்ஸி", "క్యాబ్", "ক্যাব", "टॅक्सी")
    private val otpLetters = Regex("""\bo[. -]*t[. -]*p\b|ओ[. ]*टी[. ]*पी""")
    private val sbiLetters = Regex("""\bs[. ]*b[. ]*i\b|एस\s*बी\s*आई""")
    // Cross-platform cases live in src/test/resources/phrases.tsv.
    private val digitRequest = Regex("""\b(?:read (?:out |back )?|tell |give |send |share |repeat |say )(?:me |us |to me )?(?:the |your |those |that )?(?:(?:four|six|4|6)[ -](?:digits?|numbers?)\b(?! (?:order|tracking|ticket|reference|invoice|booking|postal|zip)\b)|(?:passcode|pass code|security code|login code)\b|(?:digits|numbers|code) (?:we sent|i sent|on your screen|in (?:your |the )?(?:sms|text|message)))|(?:छह|छः|चार|[46]) (?:अंक|डिजिट)(?:ों)?(?: का कोड)? (?:बताइए|बताओ|भेजिए)|\b(?:chhe|chaar|char|six|four|[46]) digits?(?: ka code)? (?:batao|bataiye|bhejo|bhejiye)\b""")
    private val negatedRequest = Regex("""\b(?:never|don't|do not|won't|will not|shouldn't) (?:read|give|send|share|tell|say|repeat)\b""")

    private val zeroWidth = Regex("[" + 0x200b.toChar() + "-" + 0x200d.toChar() + "]")
    private val spaces = Regex("\\s+")
    private val regexCache = java.util.concurrent.ConcurrentHashMap<String, Regex>()

    private fun normalize(text: String) =
        java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC)
            .lowercase().replace("’", "'").replace(zeroWidth, "")
            .replace(otpLetters, "otp").replace(sbiLetters, "bank").replace(spaces, " ").trim()

    private fun has(text: String, term: String): Boolean {
        val mustEnd = term.endsWith("$")
        val t = if (mustEnd) term.dropLast(1) else term
        if (t.any { it.code >= 128 }) return text.contains(t)
        val re = regexCache.getOrPut(term) {
            Regex("(^|[^a-z0-9])" + Regex.escape(t) + (if (mustEnd) "([^a-z0-9]|$)" else ""))
        }
        return re.containsMatchIn(text)
    }

    /** [minWords] = 3 for pasted text; 1 during a live call, where the user reports short phrases like "OTP maang raha hai". */
    fun analyze(raw: String, minWords: Int = 3): Result {
        val text = normalize(raw)
        val words = text.split(" ").filter { it.isNotEmpty() }
        if (words.isEmpty()) return Result(Verdict.LISTENING, 0, emptyList(), false)

        val remainder = safeAdvice.fold(text.replace(negatedRequest, " ")) { value, phrase -> value.replace(phrase, " ") }
        val safeWarn = remainder != text && requests.none { has(remainder, it) }
        val indirect = digitRequest.containsMatchIn(remainder)
        var score = 0
        var genuine = false
        val signals = ArrayList<Signal>()
        for ((code, cat) in cats) {
            if (!(code == "sensitive" && indirect) && cat.terms.none { has(text, it) }) continue
            if (code == "sensitive" && safeWarn && !indirect) { genuine = true; continue }
            score += cat.weight
            signals += Signal(code, cat.label)
        }
        var context = ""
        if (signals.any { it.code=="sensitive" } && signals.all { it.code in listOf("sensitive","impersonation") }) {
            fun hits(terms: List<String>) = terms.any { has(text,it) }
            context = when {
                hits(bank) -> ""
                hits(delivery) -> "parcelCheck"
                hits(ride) -> "rideCheck"
                !indirect && !hits(requests) && signals.size == 1 -> "purpose"
                else -> ""
            }
            if (context.isNotEmpty()) score = 2
        }
        val verdict = when {
            score >= 5 -> Verdict.SCAM
            score >= 2 -> Verdict.UNSURE
            words.size < minWords && !genuine -> Verdict.LISTENING
            else -> Verdict.SAFE
        }
        return Result(verdict, score, signals, genuine, context)
    }
}
