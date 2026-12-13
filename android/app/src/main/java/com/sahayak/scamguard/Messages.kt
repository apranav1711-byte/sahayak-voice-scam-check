package com.sahayak.scamguard

import java.util.Locale

/** Short, calm sentences, spoken and shown. One clear action each. */
class Pack(
    val code: String,
    val name: String,
    val tag: String,
    val listening: String,
    val unsure: String,
    val safe: String,
    val askShared: String,
    val sharedYes: String,
    val sharedNo: String,
    val yes: String,
    val no: String,
) {
    val locale: Locale get() = Locale.forLanguageTag(tag)
}

/** Labels for the call panel. Short, with an icon, readable at a glance. */
object UiText {
    private val mute = mapOf("hi" to "धीरे बोलो: कॉलर सुन सकता है", "en" to "Speak softly: the caller can hear you",
        "ta" to "மெதுவாகப் பேசுங்கள்: அழைப்பவர் கேட்பார்", "te" to "మెల్లగా మాట్లాడండి: కాలర్ వినగలడు",
        "bn" to "আস্তে বলুন: কলার শুনতে পারে", "mr" to "हळू बोला: कॉलर ऐकू शकतो")

    private fun get(m: Map<String, String>, code: String) = m[code] ?: m.getValue("en")
    fun softly(code: String) = get(mute, code)
}

object Messages {
    val all: List<Pack> = listOf(
        Pack("hi", "हिन्दी", "hi-IN",
            listening = "सुन रहा हूँ…",
            unsure = "पक्का नहीं कह सकता। कुछ भी मत बताओ। बैंक के नंबर पर खुद कॉल करो।",
            safe = "अभी तक स्कैम जैसा कुछ नहीं मिला। फिर भी OTP या पैसे किसी को मत दो।",
            askShared = "क्या आपने कुछ बता दिया?",
            sharedYes = "घबराओ मत। अभी बैंक को कॉल करके कार्ड ब्लॉक करवाओ और 1930 पर शिकायत करो।",
            sharedNo = "बहुत अच्छा। नंबर ब्लॉक कर दो।",
            yes = "हाँ", no = "नहीं"),
        Pack("en", "English", "en-IN",
            listening = "Listening…",
            unsure = "I am not sure. Do not share anything. Call your bank yourself on its official number.",
            safe = "I found nothing that looks like a scam so far. Still, never give an OTP or money to anyone.",
            askShared = "Did you share anything?",
            sharedYes = "Do not panic. Call your bank now to block your card, and report on 1930.",
            sharedNo = "Very good. Block that number.",
            yes = "Yes", no = "No"),
        Pack("ta", "தமிழ்", "ta-IN",
            listening = "கேட்கிறேன்…",
            unsure = "உறுதியாகச் சொல்ல முடியவில்லை. எதையும் சொல்லாதீர்கள். வங்கியின் எண்ணை நீங்களே அழையுங்கள்.",
            safe = "இதுவரை மோசடி அறிகுறி இல்லை. இருந்தாலும் OTP அல்லது பணம் யாருக்கும் கொடுக்காதீர்கள்.",
            askShared = "நீங்கள் ஏதாவது சொல்லிவிட்டீர்களா?",
            sharedYes = "பயப்படாதீர்கள். உடனே வங்கியை அழைத்து கார்டை முடக்குங்கள், 1930க்கு புகார் செய்யுங்கள்.",
            sharedNo = "மிகவும் நல்லது. அந்த எண்ணை பிளாக் செய்யுங்கள்.",
            yes = "ஆம்", no = "இல்லை"),
        Pack("te", "తెలుగు", "te-IN",
            listening = "వింటున్నాను…",
            unsure = "ఖచ్చితంగా చెప్పలేను. ఏమీ చెప్పకండి. బ్యాంక్ నంబర్‌కి మీరే కాల్ చేయండి.",
            safe = "ఇప్పటివరకు స్కామ్ లక్షణాలు కనిపించలేదు. అయినా OTP లేదా డబ్బు ఎవరికీ ఇవ్వకండి.",
            askShared = "మీరు ఏమైనా చెప్పేశారా?",
            sharedYes = "భయపడకండి. వెంటనే బ్యాంక్‌కి కాల్ చేసి కార్డ్ బ్లాక్ చేయించండి, 1930కి ఫిర్యాదు చేయండి.",
            sharedNo = "చాలా మంచిది. ఆ నంబర్‌ను బ్లాక్ చేయండి.",
            yes = "అవును", no = "కాదు"),
        Pack("bn", "বাংলা", "bn-IN",
            listening = "শুনছি…",
            unsure = "নিশ্চিত বলতে পারছি না। কিছু বলবেন না। ব্যাংকের নম্বরে নিজে ফোন করুন।",
            safe = "এখনো স্ক্যামের কিছু পাইনি। তবুও OTP বা টাকা কাউকে দেবেন না।",
            askShared = "আপনি কি কিছু বলে ফেলেছেন?",
            sharedYes = "ঘাবড়াবেন না। এখনই ব্যাংকে ফোন করে কার্ড ব্লক করান এবং 1930-তে অভিযোগ করুন।",
            sharedNo = "খুব ভালো। নম্বরটা ব্লক করে দিন।",
            yes = "হ্যাঁ", no = "না"),
        Pack("mr", "मराठी", "mr-IN",
            listening = "ऐकत आहे…",
            unsure = "खात्री सांगता येत नाही. काहीही सांगू नका. बँकेच्या नंबरवर स्वतः कॉल करा.",
            safe = "अजून स्कॅमसारखे काही आढळले नाही. तरीही OTP किंवा पैसे कोणालाही देऊ नका.",
            askShared = "तुम्ही काही सांगितले का?",
            sharedYes = "घाबरू नका. लगेच बँकेला कॉल करून कार्ड ब्लॉक करा आणि 1930 वर तक्रार करा.",
            sharedNo = "छान. तो नंबर ब्लॉक करा.",
            yes = "हो", no = "नाही"),
    )

    fun byCode(code: String): Pack = all.firstOrNull { it.code == code } ?: all[0]
}
