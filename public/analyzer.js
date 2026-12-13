// Sahayak scam analyzer: multilingual rule engine (works offline, no keys needed).
// Optional LLM second opinion lives in server.js and can only make the verdict MORE cautious.

const CATEGORIES = {
  sensitive: { weight: 5, label: 'Asks for OTP / PIN / password', terms: [
    'o t p', 'o.t.p', 'ओ टी पी', 'otp', 'ओटीपी', 'ओटिपी', 'ஓடிபி', 'ఓటీపీ', 'ওটিপি', 'cvv', 'pin$', 'password', 'पासवर्ड', 'पिन',
    'card number', 'कार्ड नंबर', 'कार्ड का नंबर', 'upi pin', 'verification code', 'code batao', 'कोड बताओ'] },
  remote: { weight: 5, label: 'Asks to install a remote-control app', terms: [
    'anydesk', 'any desk', 'teamviewer', 'quicksupport', 'quick support', 'screen share', 'apk',
    'install this application', 'install this app', 'app download', 'एनीडेस्क', 'स्क्रीन शेयर', 'ऐप डाउनलोड', 'ऐप इंस्टॉल'] },
  prize: { weight: 5, label: 'Lottery / prize claim', terms: [
    'lottery', 'lucky draw', 'you won', 'you have won', 'prize', 'kbc', 'लॉटरी', 'इनाम', 'जीते हैं', 'जीता है',
    'லாட்டரி', 'பரிசு', 'బహుమతి', 'లాటరీ', 'পুরস্কার', 'লটারি', 'बक्षीस'] },
  digitalArrest: { weight: 5, label: '"Digital arrest" / fake officer threat', terms: [
    'digital arrest', 'डिजिटल अरेस्ट', 'narcotics', 'money laundering', 'मनी लॉन्ड्रिंग', 'ड्रग्स'] },
  money: { weight: 4, label: 'Asks to send money first', terms: [
    'money$', 'पैसे', 'ਪੈਸੇ', 'பணம்', 'డబ్బు', 'টাকা', 'processing fee', 'registration fee', 'send money', 'transfer money', 'paisa bhejo', 'paise bhejo',
    'gift card', 'collect request', 'पैसे भेजो', 'पैसे भेज', 'पैसा भेजो', 'पैसे ट्रांसफर', 'பணம் அனுப்ப',
    'డబ్బు పంపు', 'টাকা পাঠান', 'पैसे पाठवा'] },
  // What a user says during a live call: "he is asking for money / threatening me".
  demand: { weight: 5, label: 'Caller demands money', terms: [
    'paisa maang', 'paise maang', 'paisa mang', 'paise mang', 'asking for money', 'wants money', 'demanding money',
    'पैसे मांग', 'पैसा मांग', 'पैसे माँग', 'पैसा माँग', 'பணம் கேட்கிறார்', 'డబ్బు అడుగుతున్నాడు', 'টাকা চাইছে', 'पैसे मागत'] },
  reported: { weight: 5, label: 'Caller is threatening you', terms: [
    'dhamki de', 'dhamka', 'threatening', 'threatens', 'धमकी दे', 'धमका रहा', 'धमकी दी', 'மிரட்டுகிறார்', 'బెదిరిస్తున్నాడు', 'হুমকি দিচ্ছে', 'धमकी देत'] },
  kyc: { weight: 3, label: 'Fake KYC / account update', terms: [
    'kyc', 'केवाईसी', 'கேஒய்சி', 'கேவைசி', 'కేవైసీ', 'কেওয়াইসি', 'pan update', 'aadhaar update', 'आधार अपडेट'] },
  threat: { weight: 3, label: 'Threat: block / arrest / legal action', terms: [
    'block', 'suspend', 'arrest', 'legal action', 'jail', 'dhamki', 'threat', 'धमकी', 'धमका', 'மிரட்ட', 'బెదిరిం', 'হুমকি', 'sim band', 'band ho', 'ब्लॉक', 'बंद हो', 'बंद कर',
    'गिरफ्तार', 'जेल', 'अटक', 'முடக்க', 'கைது', 'అరెస్ట్', 'బ్లాక్', 'গ্রেপ্তার', 'ব্লক'] },
  loan: { weight: 3, label: 'Loan-app pressure', terms: [
    'instant loan', 'loan app', 'recovery agent', 'photo viral', 'लोन ऐप', 'लोन', 'बदनाम', 'loan'] },
  link: { weight: 3, label: 'Suspicious link', terms: [
    'link$', 'लिंक', 'லிங்க்', 'లింక్', 'লিঙ্ক', 'click the link', 'click this link', 'link par click', 'bit.ly', 'tinyurl', 'http', '.apk',
    'लिंक पर क्लिक', 'लिंक खोल'] },
  impersonation: { weight: 2, label: 'Pretends to be bank / officer', terms: [
    'bank officer', 'bank manager', 'reserve bank', 'rbi$', 'cbi$', 'trai$', 'customs',
    'income tax', 'bank se bol', 'बैंक से बोल', 'बैंक मैनेजर', 'आरबीआई', 'कस्टम', 'आयकर'] },
  urgency: { weight: 2, label: 'Creates urgency', terms: [
    'urgent', 'immediately', 'right now', 'turant', 'abhi$', 'jaldi', '24 hours', '24 ghante', 'तुरंत', 'अभी',
    'जल्दी', '24 घंटे', 'உடனடி', 'உடனே', 'వెంటనే', 'এখনই', 'लगेच'] },
};

// Phrases that show the text is a genuine "never share your OTP" warning, not a request for one.
const SAFE_ADVICE = [
  'do not share', "don't share", 'dont share', 'never share', 'never ask', 'do not disclose',
  'mat batao', 'mat batana', 'mat bhejo', 'मत बताओ', 'मत भेजो', 'mat batayen', 'mat bataye', 'na batayen', 'share na kare', 'share na karen', 'kisi ko na',
  'साझा न करें', 'न बताएं', 'न बताये', 'शेयर न करें', 'किसी को न', 'कोई नहीं मांगता', 'कभी न बताएं',
        'பகிர வேண்டாம்', 'பகிராதீர்கள்', 'పంచుకోవద్దు', 'చెప్పవద్దు', 'শেয়ার করবেন না', 'শেয়ার করবেন না', 'सांगू नका', 'शेअर करू नका',
];

const REQUESTS = ["tell", "send", "share", "give", "read out", "forward", "provide", "disclose", "batao", "bhejo", "bhejiye", "bhejie", "bataiye", "बताइए", "भेजिए", "maang", "mang", "बताओ", "बताएं", "भेजो", "मांग", "माँग", "सांगा", "पाठवा", "சொல்லுங்கள்", "அனுப்ப", "చెప్పండి", "పంపు", "বলুন", "পাঠান"];

const bank = ["bank", "payment", "account", "login", "upi", "card", "password", "cvv", "kyc", "withdraw", "transfer", "refund", "बैंक", "खाता", "लॉगिन", "पैसे भेज", "வங்கி", "బ్యాంక్", "ব্যাংক", "बँक", "लॉगिन", "பணம் செலுத்த", "లాగిన్", "লগইন"];
const delivery = ["delivery", "parcel", "amazon", "flipkart", "courier", "डिलीवरी", "पार्सल", "டெலிவரி", "பார்சல்", "డెలివరీ", "পার্সেল", "ডেলিভারি", "डिलिव्हरी"];
const ride = ["uber", "ola$", "ride", "cab$", "taxi", "कैब", "राइड", "टैक्सी", "டாக்ஸி", "క్యాబ్", "ক্যাব", "टॅक्सी"];
const escapeRe = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

function has(text, term) {
  const mustEnd = term.endsWith('$');
  const t = mustEnd ? term.slice(0, -1) : term;
  if (/^[\x00-\x7F]+$/.test(t)) {
    // Latin terms: match at word start (so "arrest" also hits "arrested"); "$" forces a word end too.
    return new RegExp('(^|[^a-z0-9])' + escapeRe(t) + (mustEnd ? '([^a-z0-9]|$)' : ''), 'i').test(text);
  }
  return text.includes(t);
}

// Speech engines sometimes emit zero-width characters (U+200B..U+200D).
const ZERO_WIDTH = new RegExp('[' + String.fromCharCode(0x200b) + '-' + String.fromCharCode(0x200d) + ']', 'g');

const otpLetters = /\bo[. -]*t[. -]*p\b|ओ[. ]*टी[. ]*पी/g;
const sbiLetters = /\bs[. ]*b[. ]*i\b|एस\s*बी\s*आई/g;
// Match a request to disclose digits. Mere entry instructions and order references are excluded.
const digitRequest = /\b(?:read (?:out |back )?|tell |give |send |share |repeat |say )(?:me |us |to me )?(?:the |your |those |that )?(?:(?:four|six|4|6)[ -](?:digits?|numbers?)\b(?! (?:order|tracking|ticket|reference|invoice|booking|postal|zip)\b)|(?:passcode|pass code|security code|login code)\b|(?:digits|numbers|code) (?:we sent|i sent|on your screen|in (?:your |the )?(?:sms|text|message)))|(?:छह|छः|चार|[46]) (?:अंक|डिजिट)(?:ों)?(?: का कोड)? (?:बताइए|बताओ|भेजिए)|\b(?:chhe|chaar|char|six|four|[46]) digits?(?: ka code)? (?:batao|bataiye|bhejo|bhejiye)\b/;
const negatedRequest = /\b(?:never|don't|do not|won't|will not|shouldn't) (?:read|give|send|share|tell|say|repeat)\b/g;

function normalize(text) {
  return String(text || '').normalize('NFC').toLowerCase().replace(/’/g, "'").replace(ZERO_WIDTH, '')
    .replace(otpLetters, "otp").replace(sbiLetters, "bank").replace(/\s+/g, ' ').trim();
}

/**
 * @returns {{verdict:'listening'|'safe'|'unsure'|'scam', score:number, signals:{code:string,label:string}[], genuineWarning:boolean}}
 */
function analyze(rawText, minWords = 3) {
  const text = normalize(rawText);
  const words = text.split(' ').filter(Boolean);
  if (words.length === 0) return { verdict: 'listening', score: 0, signals: [], genuineWarning: false };

  // Advice cannot cancel a separate request for a secret in the same message.
  const remainder = SAFE_ADVICE.reduce((s, p) => s.split(p).join(' '), text.replace(negatedRequest, ' '));
  const safeAdvice = remainder !== text && !REQUESTS.some((term) => has(remainder, term));
  const indirect = digitRequest.test(remainder);
  let score = 0;
  let genuineWarning = false;
  const signals = [];

  for (const [code, cat] of Object.entries(CATEGORIES)) {
    if (!(code === "sensitive" && indirect) && !cat.terms.some((term) => has(text, term))) continue;
    // "Do not share your OTP" is advice, not a demand: ignore the OTP signal in that case.
    if (code === 'sensitive' && safeAdvice && !indirect) { genuineWarning = true; continue; }
    score += cat.weight;
    signals.push({ code, label: cat.label });
  }

  let context = '';
  if (signals.some(s => s.code === 'sensitive') && !signals.some(s =>
    ['remote','prize','digitalArrest','demand','reported','threat','kyc','money','link','loan','urgency'].includes(s.code))) {
    const hits = terms => terms.some(term => has(text, term));
    if (!hits(bank)) {
      context = hits(delivery) ? 'parcelCheck' : hits(ride) ? 'rideCheck' :
        !indirect && !hits(REQUESTS) && !signals.some(s => s.code === 'impersonation') ? 'purpose' : '';
      if (context) score = 2;
    }
  }
  const verdict = score >= 5 ? 'scam' : score >= 2 ? 'unsure' : words.length < minWords && !genuineWarning ? 'listening' : 'safe';
  return { verdict, score, signals, genuineWarning, context };
}

const api = { analyze, normalize, CATEGORIES };
if (typeof module !== 'undefined' && module.exports) module.exports = api;
else window.SahayakAnalyzer = api;
