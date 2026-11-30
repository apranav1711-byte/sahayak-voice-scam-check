<div align="center">

# 🛡 Sahayak (सहायक)

### A voice-first scam-call shield for India

When a stranger calls and says *"your account will be blocked, tell me the OTP"*, a green circle floats over the call.
Tap it, say or tap what the caller is asking for, and Sahayak warns you **out loud, in your own language**.

[![Live demo](https://img.shields.io/badge/Live%20demo-try%20it%20now-7b61ff?style=for-the-badge)](https://apranav1711-byte.github.io/sahayak-voice-scam-check/)
[![Android APK](https://img.shields.io/badge/Android-download%20APK-25272c?style=for-the-badge&logo=android)](https://github.com/apranav1711-byte/sahayak-voice-scam-check/releases/latest)
![Languages](https://img.shields.io/badge/languages-6-ffe7a6?style=for-the-badge&labelColor=25272c)
![Tests](https://img.shields.io/badge/tests-23%20passing-2e9e6b?style=for-the-badge)
![Runs offline](https://img.shields.io/badge/scam%20check-100%25%20on--device-d9d1fb?style=for-the-badge&labelColor=25272c)

**Android app**

<img src="docs/img/android-home.jpg" width="240" alt="Android home: tiles and protection status"> &nbsp;
<img src="docs/img/android-panel.jpg" width="240" alt="Floating panel over the home screen: what is the caller asking for?"> &nbsp;
<img src="docs/img/android-warning.jpg" width="240" alt="Red spoken warning after tapping OTP">

**Live web version**

<img src="docs/img/web-home.jpg" width="240" alt="Web home screen"> &nbsp;
<img src="docs/img/web-chat.jpg" width="240" alt="Web scam warning with score chart"> &nbsp;
<img src="docs/img/web-facts.jpg" width="240" alt="Web scam facts with charts">

</div>

---

## Contents
1. [The problem, in numbers](#1-the-problem-in-numbers)
2. [What Sahayak does](#2-what-sahayak-does)
3. [Try it](#3-try-it): live link, Android APK, Docker
4. [How it works](#4-how-it-works): flow, architecture, detector
5. [Languages and voice](#5-languages-and-voice)
6. [Honest limits and design decisions](#6-honest-limits-and-design-decisions)
7. [Dependencies and fallbacks](#7-dependencies-and-fallbacks)
8. [Testing](#8-testing)
9. [Privacy](#9-privacy)
10. [Roadmap](#10-roadmap)
11. [Project structure](#11-project-structure)

---

## 1. The problem, in numbers

Phone fraud in India is no longer a niche crime. The people who lose the most are the ones least able to read a warning or type a question into an app: elders, first-time smartphone users, daily-wage workers and small shopkeepers.

| Figure | Value | Source |
|---|---|---|
| Lost to cyber fraud in **2024** | **₹22,845.73 crore** | Ministry of Home Affairs reply, via [Telangana Today](https://telanganatoday.com/indians-lost-a-whopping-rs-22845-crore-to-cyber-fraud-in-2024-govt) |
| Financial-fraud complaints in 2024 | **36.37 lakh** | [Risk Awareness](https://riskawareness.in/indias-cyber-fraud-crisis-escalates-36-lakh-cases-rs-22845-crore-lost-in-2024/), citing I4C data |
| Change from 2023 (₹7,465 crore) | **+206%** | same |
| Stock-trading scams, 2024 | ₹4,636 crore | same |
| Investment frauds, 2024 | ₹3,216 crore | same |
| "Digital arrest" scams, 2024 | about ₹1,900–2,000 crore, roughly 1.2 lakh cases | reported range, see [note](#a-note-on-the-numbers) |
| Mobile subscribers in India | **1,173.88 million** (Nov 2025) | [TRAI press release](https://www.trai.gov.in/sites/default/files/2025-12/English%20Press%20Release%20of%20Telecom%20Subscription%20Data-November-25_English-31.12.2025_1815-sd_0.pdf) |
| People aged 60 and above | **about 153 million**, projected 347 million by 2050 | [UNFPA India](https://india.unfpa.org/en/news/indias-ageing-population-why-it-matters-more-ever) |

```mermaid
xychart-beta
    title "Cyber-fraud losses in India (₹ crore)"
    x-axis ["2023", "2024"]
    y-axis "₹ crore" 0 --> 25000
    bar [7465, 22845]
```

```mermaid
pie showData
    title "Where the ₹22,845 crore went in 2024 (₹ crore)"
    "Stock-trading scams" : 4636
    "Investment frauds" : 3216
    "Digital-arrest scams" : 1935
    "All other types (remainder)" : 13058
```

### A note on the numbers
Official and press figures differ because of different definitions and reporting periods (for example, financial-fraud complaints versus all cyber-crime complaints, or full-year versus part-year counts). We use the Ministry of Home Affairs' headline numbers and say "about" or "reported range" where sources disagree. The "remainder" slice above is simply the total minus the three named types. The 60+ population is a UNFPA estimate and the subscriber count is TRAI's monthly figure.

---

## 2. What Sahayak does

> **Sahayak turns the 20 seconds after a scary phone call into a calm, spoken answer.**

| | Feature | Detail |
|---|---|---|
| 📞 | **Floating circle on unknown calls** | Appears over the call screen only when the number is **not** in your contacts. Disappears when the call ends. |
| 🎙 | **Voice or one tap** | Say *"OTP maang raha hai"* or tap one of four big buttons: OTP, money, threat, link/app. Tapping is silent, so the caller does not hear you. |
| 🔊 | **Spoken warning, in your language** | Red card, beep, vibration, and a spoken *"Careful! This is a scam. Do not share the OTP. Hang up."* in Hindi, English, Tamil, Telugu, Bengali or Marathi. |
| 🧠 | **Offline scam detector** | A transparent, rule-based score (5 or more = scam) with a bar chart of *why*. A genuine "never share your OTP" bank SMS is recognised as safe. |
| 🆘 | **One-tap help** | "Did you share anything?" leads to **1930** (national cybercrime helpline) and a pre-written **WhatsApp alert** to a family member. |
| 🌐 | **Live web version** | The same detector in the browser, with a chat-style check screen and a facts page. Works on a phone or laptop with no install. |

---

## 3. Try it

### 🌐 Live web version (nothing to install)
**https://apranav1711-byte.github.io/sahayak-voice-scam-check/**

Tap **Check a message**, then a quick chip such as **OTP**, or paste a message. Use **Talk to Sahayak** for voice (Chrome or Edge). The scam check runs entirely in your browser.

### 📲 Android app (the real product)

1. On your phone open the **[latest release](https://github.com/apranav1711-byte/sahayak-voice-scam-check/releases/latest)** and download `sahayak.apk` (about 1 MB). Direct file: [`public/sahayak.apk`](public/sahayak.apk).
2. Open it and allow **"Install unknown apps"** for your browser or file manager. Play Protect may warn, because this is a debug-signed build for the hackathon.
3. Open Sahayak. The **Protection status** card lists six items. Tap each red one:

   | Item | Why it is needed |
   |---|---|
   | Microphone | to hear you |
   | Know when a call comes | to show the circle on ringing |
   | Notifications | Android requires one for the floating circle |
   | Know who calls | to skip numbers saved in your contacts |
   | Show the circle over calls | the floating circle itself |
   | Keep the mic open during calls | Accessibility switch: Android silences the mic during calls for normal apps |

4. For the Accessibility item: **Settings → Accessibility → Sahayak → On**. If Android says *"Restricted setting"*, open **Settings → Apps → Sahayak → ⋮ (top right) → Allow restricted settings**, then try again. Turn it on again after any app update, because Android switches it off.
5. Pick your **language**, optionally save a **family contact**, and tap the **Talk to Sahayak** tile to see the circle without a real call.
6. For the real thing, have someone call you from a number that is **not in your contacts**.

### 🐳 Run the web app with Docker (one command)
```bash
docker compose up --build
```
Open http://localhost:3000. No keys or `.env` file are needed. (Optional: set `ANTHROPIC_API_KEY` to add an AI second opinion that can only make the verdict *more* cautious. See [`.env.example`](.env.example).)

Without Docker: `node server.js` (Node 18 or newer, zero dependencies).

### 🔧 Build and test
```bash
node --test                                   # 10 web/engine tests
cd android && ./gradlew testDebugUnitTest     # 13 Android tests
cd android && ./gradlew assembleDebug         # builds the APK (JDK 17+, Android SDK)
```

---

## 4. How it works

### The call flow

```mermaid
sequenceDiagram
    autonumber
    participant C as Caller (unknown number)
    participant OS as Android
    participant S as Sahayak
    participant U as You
    C->>OS: Incoming call
    OS->>S: PHONE_STATE = RINGING (with number)
    S->>S: Number saved in contacts? Skip. Otherwise show the green circle
    U->>S: Tap the circle
    S->>U: "What is the caller asking for?" (spoken, your language)
    U->>S: Say it, or tap OTP / Money / Threat / Link
    S->>S: Rule engine adds up the signals (5 or more = scam)
    S->>U: Red card, beep, vibration and a spoken warning
    S->>U: "Did you share anything?"
    U->>S: Yes
    S->>U: Call your bank, report on 1930, or alert family on WhatsApp
```

### Architecture

```mermaid
flowchart LR
    subgraph Android["Android app (Kotlin)"]
        R[CallReceiver<br/>ringing / idle] --> B[BubbleService<br/>floating circle + panel]
        B --> V[Voice in<br/>SpeechRecognizer + AudioPump]
        B --> T[Four tap buttons]
        V --> A1[Analyzer.kt<br/>offline rules]
        T --> A1
        A1 --> O[Spoken warning · beep · vibration<br/>1930 · WhatsApp alert]
        AX[Accessibility service<br/>keeps mic open on calls] -.-> V
    end
    subgraph Web["Web version (static page)"]
        W[Browser UI] --> A2[analyzer.js<br/>same rules]
        W --> SP[Web Speech API]
    end
    subgraph Opt["Optional server (Docker)"]
        S[server.js] --> L[LLM second opinion<br/>can only raise caution]
    end
    W -.-> S
```

### The detector (transparent, not a black box)

Every signal has a weight. Signals are added once each, and **5 or more is a scam**, 2 to 4 is "not sure", below 2 is "nothing found". "Not sure" tells the user to share nothing and call the bank on its official number. Weak evidence never produces a green "safe" during a call.

```mermaid
xychart-beta
    title "Signal weights (5 or more = scam)"
    x-axis ["OTP/PIN", "Remote app", "Prize", "Digital arrest", "Money ask", "Threat reported", "Money first", "Fake KYC", "Threat", "Loan app", "Link", "Fake officer", "Urgency"]
    y-axis "weight" 0 --> 6
    bar [5, 5, 5, 5, 5, 5, 4, 3, 3, 3, 3, 2, 2]
```

Worked example from the live demo: *"Main bank se bol raha hoon, aapka KYC pending hai, account block ho jayega, abhi OTP batao"*

| Signal found | Weight |
|---|---|
| Asks for OTP / PIN / password | +5 |
| Fake KYC / account update | +3 |
| Threat: block / arrest / legal action | +3 |
| Pretends to be bank / officer | +2 |
| Creates urgency | +2 |
| **Score** | **15, so SCAM** |

A bank SMS that says *"Do not share this OTP with anyone"* is detected as a **warning, not a request**, so it stays green.

---

## 5. Languages and voice

| Language | Spoken warning | Voice input |
|---|---|---|
| हिन्दी (Hindi) | ✅ | ✅ |
| English (India) | ✅ | ✅ |
| தமிழ் (Tamil) | ✅ | ✅ |
| తెలుగు (Telugu) | ✅ | ✅ |
| বাংলা (Bengali) | ✅ | ✅ |
| मराठी (Marathi) | ✅ | ✅ |

Hinglish and other mixed speech are handled because scam words (OTP, KYC, block, arrest, AnyDesk) are matched in every supported script and in romanised form. Speech recognition quality depends on the phone's Google speech service and installed voices.

---

## 6. Honest limits and design decisions

We tested on a real phone (Realme, Android 16) over USB debugging and found out what Android really allows.

| What we tried | What happened | What we built instead |
|---|---|---|
| Record the **caller's** voice on a call | Android never lets a normal app record the other person. With speaker on, the phone's echo cancellation and call priority left the speech recogniser with nothing usable. | **The user is the sensor.** You say or tap what the caller asks for. Voice stays the main way to use it. |
| Use the mic during a call | Normal apps are **silenced** during a call. Three of four mic modes returned zero. | An **Accessibility service** keeps one mic mode open, and the app captures audio itself and feeds it to the recogniser. |
| Draw over the call screen | Works with the *Display over other apps* permission. | The floating circle. |
| Know the caller's number | Needs the call-log permission. | Number is read on ringing, and saved contacts are skipped. |

Other limits to know about:
- The APK is **debug-signed** (not on Play Store). Distribution would go through partners such as banks, Common Service Centres or device makers.
- Rule-based detection can miss brand-new scam wording. The optional AI second opinion and a growing phrase list address this.
- If you speak aloud on the call, the caller can hear you. Tap a button instead, or speak softly (the panel reminds you).
- Android resets the Accessibility switch whenever the app is updated.

---

## 7. Dependencies and fallbacks

| Dependency | Used for | If it becomes costly or stops working |
|---|---|---|
| Android speech recognition (Google service) | Understanding what you say, in 6 languages | The four tap buttons need no speech. An on-device model (Whisper or Vosk) can replace it. |
| Android text-to-speech | Spoken warnings | The red card, beep and vibration still warn you. |
| Our offline rule engine | Deciding scam, unsure or safe | Runs on the phone. No cost, no internet. |
| Optional AI model (web server only) | A second opinion on new wording | Off by default. If the key is missing or the call fails, the rules decide. |
| Android permissions: overlay, call state, accessibility | Circle over calls, mic during calls | If rules tighten: partner distribution, or the call-screening role. |

**Cost of one scam check on the phone: zero.**

---

## 8. Testing

| Area | What is covered | Result |
|---|---|---|
| Detector (Kotlin) | Hinglish, Hindi, Tamil, Telugu, Bengali scams; lottery; remote apps; genuine bank SMS; ordinary chat; false-positive words ("pink", "Abhishek"); live phrases from a caller report | 13 tests, all pass |
| Detector (JavaScript, web) | The same rules in the browser engine | 10 tests, all pass |
| Docker | Fresh `git clone`, `docker compose up`, page, API and APK all respond | verified |
| Real phone | Install, all permissions, floating circle on a real incoming call from an unsaved number, Hindi panel, red alert, 1930 and WhatsApp buttons, circle removed when the call ends | verified on a Realme RMX3940, Android 16 |

---

## 9. Privacy

- **Audio is never recorded or stored.** Only the text of what you say or type is checked, then discarded.
- The scam check runs **on the device** (or in your browser). The only network use is the phone's own speech service and the optional AI second opinion.
- Your family contact and recent checks stay in the app's local storage on your device.
- The Accessibility service **does not read the screen** (`canRetrieveWindowContent="false"`). It exists only so Android keeps the microphone available during a call.

---

## 10. Roadmap

- 🔎 A **call-screening role** and a shared list of reported scam numbers
- 🗣 Fully **on-device Indic speech recognition** (no Google dependency)
- 🤝 Partnership with a **device maker or telecom** to hear the caller directly and safely
- 👨‍👩‍👧 A **family dashboard** so children can see and answer a parent's alerts
- 📦 Play Store release with a reviewed permissions declaration

---

## 11. Project structure

```
sahayak-voice-scam-check/
├── android/                     Native Kotlin app (the real product)
│   └── app/src/main/java/com/sahayak/scamguard/
│       ├── CallReceiver.kt          ringing / idle, skips saved contacts
│       ├── BubbleService.kt         floating circle, panel, voice, warnings
│       ├── Analyzer.kt              offline multilingual scam rules
│       ├── AudioPump.kt             feeds mic audio to the speech recogniser
│       ├── CallAudioAccessibilityService.kt   keeps the mic open on calls
│       ├── MainActivity.kt          home, set-up status, language, family
│       └── Messages.kt              spoken and shown text in 6 languages
├── public/                      Web app (also published as the live site)
│   ├── index.html · style.css · app.js
│   ├── analyzer.js                  same rules, runs in Node and the browser
│   ├── i18n.js                      the 6 languages
│   └── sahayak.apk                  latest Android build
├── server.js                    Zero-dependency server (+ optional AI opinion)
├── test/                        Node tests
├── docs/                        Pitch deck (PDF + source), demo script, screenshots
├── Dockerfile · docker-compose.yml · .env.example
└── .github/workflows/pages.yml  Deploys public/ to GitHub Pages
```

---

<div align="center">

**Built for the Scalr × Wispr voice-first hackathon · Theme: Everyday access for all**

*Sahayak is a helper, not a guarantee. Never share an OTP, PIN or money on a call. Report fraud on **1930**.*

</div>
