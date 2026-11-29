package com.sahayak.scamguard

import java.util.Locale

/** Short, calm sentences, spoken and shown. One clear action each. */
class Pack(
    val code: String,
    val name: String,
    val tag: String,
    val greet: String,
    val listening: String,
    val scam: String,
    val unsure: String,
    val safe: String,
    val askShared: String,
    val sharedYes: String,
    val sharedNo: String,
    val noisy: String,
    val silence: String,
    val faint: String,
    val wa: String,
    val yes: String,
    val no: String,
) {
    val locale: Locale get() = Locale.forLanguageTag(tag)
}

/** Labels for the call panel. Short, with an icon, readable at a glance. */
object UiText {
    private val ask = mapOf(
        "hi" to "कॉलर क्या माँग रहा है? बोलो या दबाओ", "en" to "What is the caller asking for? Speak or tap",
        "ta" to "அழைப்பவர் என்ன கேட்கிறார்? பேசுங்கள் அல்லது தட்டுங்கள்", "te" to "కాలర్ ఏమి అడుగుతున్నాడు? చెప్పండి లేదా నొక్కండి",
        "bn" to "কলার কী চাইছে? বলুন বা চাপুন", "mr" to "कॉलर काय मागत आहे? बोला किंवा दाबा")
    private val money = mapOf("hi" to "पैसे", "en" to "Money", "ta" to "பணம்", "te" to "డబ్బు", "bn" to "টাকা", "mr" to "पैसे")
    private val threat = mapOf("hi" to "धमकी", "en" to "Threat", "ta" to "மிரட்டல்", "te" to "బెదిరింపు", "bn" to "হুমকি", "mr" to "धमकी")
    private val link = mapOf("hi" to "लिंक / ऐप", "en" to "Link / app", "ta" to "லிங்க் / ஆப்", "te" to "లింక్ / యాప్", "bn" to "লিংক / অ্যাপ", "mr" to "लिंक / अॅप")
    private val mute = mapOf("hi" to "धीरे बोलो: कॉलर सुन सकता है", "en" to "Speak softly: the caller can hear you",
        "ta" to "மெதுவாகப் பேசுங்கள்: அழைப்பவர் கேட்பார்", "te" to "మెల్లగా మాట్లాడండి: కాలర్ వినగలడు",
        "bn" to "আস্তে বলুন: কলার শুনতে পারে", "mr" to "हळू बोला: कॉलर ऐकू शकतो")

    private fun get(m: Map<String, String>, code: String) = m[code] ?: m.getValue("en")
    fun ask(code: String) = get(ask, code)
    fun money(code: String) = get(money, code)
    fun threat(code: String) = get(threat, code)
    fun link(code: String) = get(link, code)
    fun softly(code: String) = get(mute, code)
}

object Messages {
    val all: List<Pack> = listOf(
        Pack("hi", "हिन्दी", "hi-IN",
            greet = "स्पीकर ऑन करो, फोन पास रखो, मैं सुन रहा हूँ।",
            listening = "सुन रहा हूँ…",
            scam = "सावधान! यह स्कैम है। कोई बैंक OTP नहीं मांगता। OTP मत बताओ। कॉल काट दो।",
            unsure = "पक्का नहीं कह सकता। कुछ भी मत बताओ। बैंक के नंबर पर खुद कॉल करो।",
            safe = "अभी तक स्कैम जैसा कुछ नहीं मिला। फिर भी OTP या पैसे किसी को मत दो।",
            askShared = "क्या आपने कुछ बता दिया?",
            sharedYes = "घबराओ मत। अभी बैंक को कॉल करके कार्ड ब्लॉक करवाओ और 1930 पर शिकायत करो।",
            sharedNo = "बहुत अच्छा। नंबर ब्लॉक कर दो।",
            noisy = "आवाज़ साफ नहीं आई, दोबारा बोलिए।",
            silence = "मैं सुन रहा हूँ, बोलिए।",
            faint = "स्पीकर की आवाज़ बढ़ाओ और फोन पास रखो।",
            wa = "मुझे अभी एक स्कैम कॉल आया था। मैंने कुछ नहीं बताया। ध्यान रखना।",
            yes = "हाँ", no = "नहीं"),
        Pack("en", "English", "en-IN",
            greet = "Turn on the speaker and keep the phone close. I am listening.",
            listening = "Listening…",
            scam = "Careful! This is a scam. No bank asks for your OTP. Do not share it. Hang up now.",
            unsure = "I am not sure. Do not share anything. Call your bank yourself on its official number.",
            safe = "I found nothing that looks like a scam so far. Still, never give an OTP or money to anyone.",
            askShared = "Did you share anything?",
            sharedYes = "Do not panic. Call your bank now to block your card, and report on 1930.",
            sharedNo = "Very good. Block that number.",
            noisy = "I could not hear clearly, please say it again.",
            silence = "I am listening, please speak.",
            faint = "Turn the speaker volume up and keep the phone close.",
            wa = "I just got a scam call. I did not share anything. Please be careful.",
            yes = "Yes", no = "No"),
        Pack("ta", "தமிழ்", "ta-IN",
            greet = "ஸ்பீக்கரை ஆன் செய்யுங்கள், போனை அருகில் வையுங்கள். நான் கேட்கிறேன்.",
            listening = "கேட்கிறேன்…",
            scam = "எச்சரிக்கை! இது மோசடி. எந்த வங்கியும் OTP கேட்காது. OTP சொல்லாதீர்கள். அழைப்பைத் துண்டியுங்கள்.",
            unsure = "உறுதியாகச் சொல்ல முடியவில்லை. எதையும் சொல்லாதீர்கள். வங்கியின் எண்ணை நீங்களே அழையுங்கள்.",
            safe = "இதுவரை மோசடி அறிகுறி இல்லை. இருந்தாலும் OTP அல்லது பணம் யாருக்கும் கொடுக்காதீர்கள்.",
            askShared = "நீங்கள் ஏதாவது சொல்லிவிட்டீர்களா?",
            sharedYes = "பயப்படாதீர்கள். உடனே வங்கியை அழைத்து கார்டை முடக்குங்கள், 1930க்கு புகார் செய்யுங்கள்.",
            sharedNo = "மிகவும் நல்லது. அந்த எண்ணை பிளாக் செய்யுங்கள்.",
            noisy = "குரல் தெளிவாக இல்லை, மீண்டும் சொல்லுங்கள்.",
            silence = "நான் கேட்கிறேன், பேசுங்கள்.",
            faint = "ஸ்பீக்கர் சத்தத்தை கூட்டுங்கள், போனை அருகில் வையுங்கள்.",
            wa = "எனக்கு இப்போது ஒரு மோசடி அழைப்பு வந்தது. நான் எதுவும் சொல்லவில்லை. கவனமாக இருங்கள்.",
            yes = "ஆம்", no = "இல்லை"),
        Pack("te", "తెలుగు", "te-IN",
            greet = "స్పీకర్ ఆన్ చేయండి, ఫోన్ దగ్గరగా పెట్టండి. నేను వింటున్నాను.",
            listening = "వింటున్నాను…",
            scam = "జాగ్రత్త! ఇది స్కామ్. ఏ బ్యాంకూ OTP అడగదు. OTP చెప్పవద్దు. కాల్ కట్ చేయండి.",
            unsure = "ఖచ్చితంగా చెప్పలేను. ఏమీ చెప్పకండి. బ్యాంక్ నంబర్‌కి మీరే కాల్ చేయండి.",
            safe = "ఇప్పటివరకు స్కామ్ లక్షణాలు కనిపించలేదు. అయినా OTP లేదా డబ్బు ఎవరికీ ఇవ్వకండి.",
            askShared = "మీరు ఏమైనా చెప్పేశారా?",
            sharedYes = "భయపడకండి. వెంటనే బ్యాంక్‌కి కాల్ చేసి కార్డ్ బ్లాక్ చేయించండి, 1930కి ఫిర్యాదు చేయండి.",
            sharedNo = "చాలా మంచిది. ఆ నంబర్‌ను బ్లాక్ చేయండి.",
            noisy = "వాయిస్ స్పష్టంగా లేదు, మళ్లీ చెప్పండి.",
            silence = "నేను వింటున్నాను, చెప్పండి.",
            faint = "స్పీకర్ సౌండ్ పెంచండి, ఫోన్ దగ్గరగా పెట్టండి.",
            wa = "నాకు ఇప్పుడే స్కామ్ కాల్ వచ్చింది. నేను ఏమీ చెప్పలేదు. జాగ్రత్తగా ఉండండి.",
            yes = "అవును", no = "కాదు"),
        Pack("bn", "বাংলা", "bn-IN",
            greet = "স্পিকার চালু করুন, ফোন কাছে রাখুন। আমি শুনছি।",
            listening = "শুনছি…",
            scam = "সাবধান! এটা স্ক্যাম। কোনো ব্যাংক OTP চায় না। OTP বলবেন না। কল কেটে দিন।",
            unsure = "নিশ্চিত বলতে পারছি না। কিছু বলবেন না। ব্যাংকের নম্বরে নিজে ফোন করুন।",
            safe = "এখনো স্ক্যামের কিছু পাইনি। তবুও OTP বা টাকা কাউকে দেবেন না।",
            askShared = "আপনি কি কিছু বলে ফেলেছেন?",
            sharedYes = "ঘাবড়াবেন না। এখনই ব্যাংকে ফোন করে কার্ড ব্লক করান এবং 1930-তে অভিযোগ করুন।",
            sharedNo = "খুব ভালো। নম্বরটা ব্লক করে দিন।",
            noisy = "আওয়াজ স্পষ্ট নয়, আবার বলুন।",
            silence = "আমি শুনছি, বলুন।",
            faint = "স্পিকারের আওয়াজ বাড়ান, ফোন কাছে রাখুন।",
            wa = "আমার কাছে এইমাত্র একটা স্ক্যাম কল এসেছিল। আমি কিছু বলিনি। সাবধানে থেকো।",
            yes = "হ্যাঁ", no = "না"),
        Pack("mr", "मराठी", "mr-IN",
            greet = "स्पीकर सुरू करा, फोन जवळ ठेवा. मी ऐकत आहे.",
            listening = "ऐकत आहे…",
            scam = "सावध! हा स्कॅम आहे. कोणतीही बँक OTP मागत नाही. OTP सांगू नका. कॉल कट करा.",
            unsure = "खात्री सांगता येत नाही. काहीही सांगू नका. बँकेच्या नंबरवर स्वतः कॉल करा.",
            safe = "अजून स्कॅमसारखे काही आढळले नाही. तरीही OTP किंवा पैसे कोणालाही देऊ नका.",
            askShared = "तुम्ही काही सांगितले का?",
            sharedYes = "घाबरू नका. लगेच बँकेला कॉल करून कार्ड ब्लॉक करा आणि 1930 वर तक्रार करा.",
            sharedNo = "छान. तो नंबर ब्लॉक करा.",
            noisy = "आवाज स्पष्ट नाही, पुन्हा बोला.",
            silence = "मी ऐकत आहे, बोला.",
            faint = "स्पीकरचा आवाज वाढवा, फोन जवळ ठेवा.",
            wa = "मला आत्ताच स्कॅम कॉल आला होता. मी काहीही सांगितले नाही. काळजी घ्या.",
            yes = "हो", no = "नाही"),
    )

    fun byCode(code: String): Pack = all.firstOrNull { it.code == code } ?: all[0]
}
