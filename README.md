# Sahayak (सहायक)

**Spoken scam warnings for older Android users in India.** When someone asks for a one-time password, Sahayak asks what the code is for. A bank request triggers a spoken warning. A delivery request prompts a question about the parcel.

[Documentation index](docs/README.md) · [Reviewer guide](docs/reviewer-guide.md) · [Stage presentation](docs/Sahayak-Stage.pptx) · [Stage PDF](docs/Sahayak-Stage.pdf)

[Open the checker](https://apranav1711-byte.github.io/sahayak-voice-scam-check/app.html) · [PowerPoint](docs/Sahayak.pptx) · [Pitch PDF](docs/Sahayak-pitch-deck.pdf) · [Handbook](docs/handbook.md) · [Android debug APK](https://github.com/apranav1711-byte/sahayak-voice-scam-check/releases/tag/v2.1.0)

[Validation report](docs/validation.md) includes 72 cross-platform examples, twelve synthetic speech checks and median warning delays of 1.33 seconds with English selected and 2.89 seconds with Auto detect. Each setting used three repeats of one synthetic English clip. See [how existing tools compare](docs/comparison.md).

## See how context changes the warning

On the [interactive page](https://apranav1711-byte.github.io/sahayak-voice-scam-check/), try **QR refund**, **Safe account** and **Screen sharing**. Compare a QR code for a café menu with a QR scan to receive a refund. In the laptop live checker, **Already shared something?** stops active sharing and shows recovery steps.

### Try three messages in 30 seconds

In **Check a message**, enter each phrase separately.

| Input | Response |
|---|---|
| Never share your OTP | Recognizes advice |
| They want my delivery OTP | Asks if the parcel is there |
| Tell me your bank OTP | Warns about sharing the code |

<img src="public/purpose.webp" width="215" alt="Android code purpose question in Hindi"> <img src="public/bank.webp" width="215" alt="Spoken bank code warning in Hindi">

The [landing page](https://apranav1711-byte.github.io/sahayak-voice-scam-check/) plays a synthetic sample. For a live two-person call, follow the [local Meet instructions](#live-meet-check-on-a-laptop) and [demo script](docs/demo-script.md). Android uses the available microphone or a tap. It has no direct cellular audio feed.

**Evidence for v2.1.0** — 31 web tests and 25 Android unit tests passed. A synthetic tab-audio check produced a Hindi warning. A real cellular call missed both voices before the input changes. Field accuracy and repeat use remain unmeasured. See [decision examples](docs/handbook.md#how-decisions-can-fail) and [release notes](docs/release-notes.md).

## 1. Who needs this?

We are starting with people who rely on family for help with digital payments. The challenge is deciding what to do while the caller is waiting. A [published account from Vashi](https://timesofindia.indiatimes.com/city/navi-mumbai/cheated-vashi-woman-suspects-bank-insider-in-e-fraud/articleshow/46257594.cms) describes a retiree losing INR 10,000 after a caller asked for a code. Our [field study plan](docs/handbook.md#evidence-and-proposed-field-study) explains how we would test whether older users can act on a spoken warning.

## 2. What Sahayak does

> **Users can describe a caller’s request aloud or choose a category.**

| | Feature | Detail |
|---|---|---|
| 📞 | **Floating circle on unknown calls** | Appears over the call screen for unknown numbers. Contact filtering needs both call log and contacts access. Disappears when the call ends. |
| 🎙 | **Voice or one tap** | Say *"OTP maang raha hai"* or tap one of four big buttons: OTP, money, threat, link/app. The user can choose a category without speaking. The app may play an audible response. |
| 🔊 | **Spoken warning, in your language** | Red card, beep, vibration, and a spoken *"Careful! This is a scam. Do not share the OTP. Hang up."* in Hindi, English, Tamil, Telugu, Bengali or Marathi. |
| 🧠 | **Offline scam detector** | A transparent, rule-based score (5 or more triggers a warning) with a bar chart of *why*. A standalone reminder to keep an OTP private does not trigger a demand warning. |
| 🆘 | **One-tap help** | "Did you share anything?" leads to **1930** (national cybercrime helpline) and a pre-written **WhatsApp alert** to a family member. |
| 🌐 | **Web app · v2.1.0** | The same detector in the browser, with a chat-style check screen and a facts page. Works on a phone or laptop with no install. |

---

## 3. Try it

### Live Meet check on a laptop

Use Chrome or Edge, Docker Desktop and Python 3.13. From the repository root on Windows, start Docker Desktop and run the following commands.

```powershell
python -m pip install -r requirements-demo.txt
.\Start-Live-Demo.cmd
```

On other systems run `docker compose up -d --build sahayak` and `python demo.py`. Keep the service running and open [the local checker](http://localhost:3000/app.html#live). The first transcription downloads the multilingual faster-whisper Small model. Warm it up with the synthetic sample before presenting.

```powershell
Invoke-RestMethod http://localhost:8765/sample -Method Post -Headers @{Origin='http://localhost:3000'}
```

Join Meet in a second tab. With permission from everyone, choose **Connect Meet tab**, select that tab and include tab audio. The laptop processes remote audio in memory. No local mic is needed for that mode. Stop sharing after the check. Use headphones to keep the warning out of the call. The web app cannot verify a Meet participant’s phone number. Demo reports are fictional.

**Whisper and Wispr Flow have separate roles.** Local Whisper transcribes shared tab audio. The Flow dictation field accepts text entered with the desktop app. Other dictation services may use the network. The mobile app has no direct access to cellular downlink audio. If speaker pickup fails, describe the request or tap a category.

### 🌐 Live web version (nothing to install)
**https://apranav1711-byte.github.io/sahayak-voice-scam-check/**

Select **Open app**, then tap **Check a message**, then a quick chip such as **OTP**, or paste a message. Use **Talk to Sahayak** for voice (Chrome or Edge). The scam check runs entirely in your browser.

### 📲 Android app

1. Download [the current APK](public/sahayak.apk) (95.3 MiB).
2. Open it and allow **"Install unknown apps"** for your browser or file manager. Play Protect may warn, because this is a debug-signed build for the hackathon.
3. Try **Check an OTP without the mic** on Home. It needs no permissions. For optional call features, open **Settings** or tap the setup banner. Tap an amber row to complete that step. Android 13 and newer show six steps.

   | Item | Why it is needed |
   |---|---|
   | Microphone | to hear you |
   | Know when a call comes | to show the circle on ringing |
   | Notifications | Android requires one for the floating circle |
   | Know who calls | to skip numbers saved in your contacts |
   | Show the circle over calls | the floating circle itself |
   | Optional in-call microphone support | Accessibility switch: Android silences the mic during calls for normal apps |

4. For the Accessibility item: **Settings → Accessibility → Sahayak → On**. If Android says *"Restricted setting"*, open **Settings → Apps → Sahayak → ⋮ (top right) → Allow restricted settings**, then try again. Check the setting after an update.
5. Pick your language on Home. Save an optional contact under **Family**. Select **Settings → Try the call circle** to preview the overlay. The large Home microphone starts voice input directly.
6. For the real thing, have someone call you from a number that is **not in your contacts**.

### 🐳 Run the web app with Docker (one command)
```bash
docker compose up --build
```
Open http://localhost:3000. No keys or `.env` file are needed. (Optional: set `ANTHROPIC_API_KEY` to add an AI second opinion that can only make the verdict *more* cautious. See [`.env.example`](.env.example).)

Without Docker: `node server.js` (Node 18 or newer, zero dependencies).

### 🔧 Build and test
```bash
node --test                                   # 31 web, engine and API tests
powershell -File android/prepare-voice.ps1   # fetch and verify Whisper before the first build
cd android && ./gradlew testDebugUnitTest lintDebug assembleDebug         # builds the APK (JDK 17+, Android SDK)
```

---

## 4. How it works

See the [architecture and source map](docs/handbook.md#architecture-and-ownership), [decision examples](docs/handbook.md#how-decisions-can-fail) and [API contracts](docs/handbook.md#services-and-privacy). The local rules work without a paid model. An unmatched phrase can still be dangerous.

## 5. Languages and voice

Six interface packs cover Hindi, English, Tamil, Telugu, Bengali and Marathi. Android speech output depends on installed voices. Recognition and rule coverage vary by language, device, accent and background noise. The desktop uses multilingual Whisper Small with automatic detection or a selected Hindi/English language. Its fixed warning recording is Hindi.

Hinglish and regional-script examples are included in the development tests. No independent accuracy study across all six languages has been completed.

---

## 6. Honest limits and design decisions

We tested on a real phone (Realme, Android 16) over USB debugging and found out what Android really allows.

| What we tried | What happened | What we built instead |
|---|---|---|
| Analyze caller speech | The app has no direct cellular audio stream. | Use the consent-based speaker test, import a permitted recording, or describe the request. |
| Use the mic during a call | A Realme call missed both voices. | The app tries another input and displays a meter. Use the category buttons if the meter stays flat. |
| Draw over the call screen | Works with the *Display over other apps* permission. | The floating circle. |
| Know the caller's number | Needs the call-log permission. | Number is read on ringing, and saved contacts are skipped. |

Other limits to know about:
- The APK is **debug-signed** (not on Play Store). Distribution would go through partners such as banks, Common Service Centres or device makers.
- Rule-based detection can miss brand-new scam wording. The optional AI second opinion and a growing phrase list address this.
- If you speak aloud on the call, the caller can hear you. Tap a button instead, or speak softly (the panel reminds you).
- Check the optional Accessibility setting after an update.

---

## 7. Dependencies and fallbacks

| Dependency | Used for | If it becomes costly or stops working |
|---|---|---|
| Android speech recognition (Google service) | Understanding what you say, in 6 languages | The four tap buttons need no speech. Enable Whisper in Settings → Caller checks for offline recognition. |
| Android text-to-speech | Spoken warnings | The red card, beep and vibration still warn you. |
| Our offline rule engine | Deciding scam, unsure or safe | Runs on the phone. No cost, no internet. |
| Optional AI model (web server only) | A second opinion on new wording | Off by default. If the key is missing or the call fails, the rules decide. |
| Android permissions: overlay, call state, accessibility | Circle over calls, mic during calls | If rules tighten: partner distribution, or the call-screening role. |

Local rule checks have no per-request API fee. Model downloads, device resources and optional external services have their own costs.

---

## 8. Testing

GitHub Actions runs Node tests, script checks, Android unit tests and lint. For the design, performance work and reproducible checks see [engineering notes](docs/engineering.md). Test totals describe covered software behavior. The project has no measured fraud detection rate.


| Area | What is covered | Result |
|---|---|---|
| Detector (Kotlin) | Hinglish, Hindi, Tamil, Telugu, Bengali scams; lottery; remote apps; genuine bank SMS; ordinary chat; false-positive words ("pink", "Abhishek"); live phrases from a caller report | 25 tests including phone numbers and call-state ordering, all pass |
| Detector (JavaScript, web) | The same rules in the browser engine | 31 tests including the API and language packs, all pass |
| Docker | Fresh `git clone`, `docker compose up`, page, API and APK all respond | verified |
| Real phone | The earlier Realme test produced a bank warning with a synthetic voice sample. Earlier runs covered the OTP purpose and delivery branches. | Realme RMX3940, Android 16. A prior cellular call missed speech. The latest build needs a repeat cellular test. |

---

## 9. Privacy

- In v2.1.0, Sahayak starts microphone input only on a user action and keeps no audio file or transcript log. The earlier Android debug build could leave a private file named `call.pcm`. Upgrading alone does not erase that file. Clearing app storage also erases preferences and family details.
- The scam check runs **on the device** (or in your browser). Speech services may use the internet. On a server configured with a key, the web app offers an optional checkbox to send text for a second opinion. The static Pages version runs the rules locally.
- Family details stay in device preferences or browser storage. Opening the WhatsApp link passes the number and a neutral draft to WhatsApp. The browser retains the verdict and time of up to 20 checks, and shows the latest five in Settings. Clear the chat separately to remove on-screen text.
- The Accessibility service **does not read the screen** (`canRetrieveWindowContent="false"`). It may help microphone access during calls. Android can still supply silence.

---

## 10. Next milestones

1. Repeat the two-person Meet and cellular tests on multiple phones and measure warning latency.
2. Expand the existing shared fixtures and collect a separate unseen evaluation set.
3. Test the warning with older adults and record unassisted completion, missed requests and false alerts.
4. Review permissions, report appeals and signed distribution before a broader release.

## Developer resources

[Setup](docs/setup.md) covers environment variables and troubleshooting. [API reference](docs/api.md) documents input formats and errors. [Contributing](CONTRIBUTING.md) maps changes to source files and verification. [Third-party notices](THIRD_PARTY_NOTICES.md) describes dependencies and the unresolved project license file.
