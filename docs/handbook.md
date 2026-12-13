# Sahayak product and engineering handbook

Version 2.1.0, Scaler × Wispr finale, 13 December 2026

[Try the checker](https://apranav1711-byte.github.io/sahayak-voice-scam-check/app.html) · [Slides](Sahayak.pptx) · [Demo script](demo-script.md) · [Release notes](release-notes.md) · [Build instructions](../README.md#3-try-it)

[Validation report](validation.md) covers phrase parity, synthetic speech and end-to-end tab timing.

## Evaluate the product in one minute

An older Android user who normally asks a family member for digital payment help receives an unexpected call. The caller wants a code. The user describes the request or taps OTP. Sahayak asks about its purpose and can speak a warning before the user responds. The first question for a reviewer is whether the app distinguishes a reminder, an ambiguous request and a demand for a bank credential.

Open the web checker and choose **Check a message**. Try each line separately without entering any real credentials. The following results come from the browser rules with the optional second opinion off.

| Test input | Score | Expected behavior |
|---|---:|---|
| Never share your OTP | 0 | Recognizes protective advice |
| OTP | 2 | Asks what the code is for |
| They want my delivery OTP. | 2 | Asks whether the parcel is present |
| Tell me your bank OTP. | 5 | Shows a high-risk warning |

A score measures matched rules. It cannot establish identity, estimate a probability of fraud or certify a transaction. The Android user can open the call circle from Settings to try these choices without an incoming call.

## Which experience to use

| Surface | Input and output | Operational boundary |
|---|---|---|
| [Landing page](https://apranav1711-byte.github.io/sahayak-voice-scam-check/) | Synthetic caller, captions, audio warning, interactive orb and examples | Illustrates the product. The sample has a known outcome. |
| Public web checker | Typed text, browser speech input or dictation, with context questions and warnings | No local Meet service on GitHub Pages. Browser recognition can use the network. |
| Laptop live checker | Consented remote tab audio, local transcription, rules and spoken Hindi warning | Requires a running Python service and a browser offering tab audio. No verified caller number. |
| [Android debug build](https://github.com/apranav1711-byte/sahayak-voice-scam-check/releases/tag/v2.1.0) | Voice description, category buttons, optional screening, local model, family help | Android controls access to the microphone. No direct cellular audio feed. |

The six interface languages are Hindi, English, Marathi, Bengali, Tamil and Telugu. Speech model language support, installed speech voices and rule coverage are separate. A translated screen gives no assurance of recognition quality for an accent or mixed-language call.

## Reproduce the live voice path

On Windows, install Docker Desktop and Python 3.13. From the repository root run the following commands in PowerShell.

```powershell
python -m pip install -r requirements-demo.txt
.\Start-Live-Demo.cmd
```

If launching the services separately, run `docker compose up -d --build sahayak` and `python demo.py`. The first transcription may need a model download. Check both readiness and actual decoding.

```powershell
Invoke-RestMethod http://localhost:8765/ready
Invoke-RestMethod http://localhost:8765/sample -Method Post -Headers @{Origin='http://localhost:3000'}
```

1. Open [the local voice checker](http://localhost:3000/app.html#live) in Chrome or Edge. Join Meet in another tab. Get everyone’s permission. Use a headset to prevent warning feedback.
2. Keep Auto detect for mixed speech. When the language is known, select Hindi or English to skip detection. Choose **Connect Meet tab**. Share just the meeting tab and include tab audio. Have the remote volunteer say “Main bank se bol rahi hoon. Apna OTP abhi bataiye.” Use no real account details.
3. Watch the audio meter, transcript and matching reasons. Check that the warning is audible. The presenter’s microphone is separate from the shared remote track.
4. Stop sharing. Reset the session before testing a new caller. Close the demo and stop Python with Ctrl+C when finished. Stop the web container with `docker compose stop sahayak`.

**If the meter stays flat**, check the selected tab, remote mute state and audio checkbox. **If text is missing**, retry the sample and check the Python console for model download or decoding errors. **If the alert is silent**, check the output device and browser playback permission. Use a fresh Android voice description or an interactive category check when the meeting path fails. Tell the audience which input you used.

## Android setup and recovery

The APK is a debug build for evaluation. The app targets SDK 34 and requires Android API 26 or later. Follow the [permission walkthrough](../README.md#3-try-it) on a test phone. Try **Check an OTP without the mic** on Home for a text-only decision without permissions. Use the microphone or Settings preview for the voice path. The overlay needs additional permissions. Contact access helps distinguish saved callers. Selecting the screening role can replace the current screening app.

For offline recognition, enable offline voice and run the bundled sample. In a consented speaker test the phone tries microphone input for up to 30 seconds. The meter reports available sound. If the call occupies the microphone, use the buttons or describe the request after hanging up. The file picker can process up to one minute of permitted audio. A spoken alert may be audible to others.

After testing, stop capture, remove the overlay and screening permissions if no longer needed, restore the previous caller ID app and clear test data. Opening a family alert hands a draft to WhatsApp. The user chooses whether to send it.

## Architecture and ownership

```mermaid
flowchart TD
  A[Shared browser tab] --> B[Local Python and Whisper Small]
  B --> C[Speaker and phrase normalization]
  C --> D[JavaScript scoring]
  E[Web message or dictation] --> D
  D --> F[Question or warning]
  G[Android microphone or category] --> H[Kotlin scoring and purpose logic]
  H --> I[Overlay and spoken guidance]
  J[Personal flags and reviewed reports] --> K[Separate caller status]
```

| Responsibility | Implementation | What to inspect |
|---|---|---|
| Recognition | [Python](../demo.py), [Android source](../android/app/src/main/java/com/sahayak/scamguard/) | faster-whisper Small on laptop. Whisper Tiny through sherpa-onnx on Android. System recognition is an alternative. |
| Intent and follow-up | [Web rules](../public/analyzer.js), [Android rules](../android/app/src/main/java/com/sahayak/scamguard/Analyzer.kt) | Weighted categories, protective advice, code purpose, delivery and ride questions |
| Meeting context | [Transcript handling](../public/flow.js), [live interface](../public/live.html) | Speaker grouping, multilingual requests, acronym normalization and highest-risk phrase |
| In-call UX | [BubbleService](../android/app/src/main/java/com/sahayak/scamguard/BubbleService.kt), [AudioPump](../android/app/src/main/java/com/sahayak/scamguard/AudioPump.kt) | User controls, microphone retry, category fallback and spoken response |
| Reports | [Server](../server.js), [moderation](../moderate.js) | Pending digests, manual review, published list and rate limits |
| Web presentation | [Landing logic](../public/landing.js), [orb](../public/orb.js) | Audio controls, keyboard input, reduced motion and fallback rendering |

The team built the capture workflow, contextual decisions, UI, warning delivery and report review. Whisper supplies transcription. Wispr Flow can enter dictated text in a field. It does not transcribe the shared Meet track in this implementation. No Truecaller feed is connected.

## When the purpose matters

The rules check for a refund paired with a QR scan, a transfer paired with pressure or a supposed safe account, and screen sharing paired with financial context. Bank identity and caller reports stay separate. The action-specific text uses six language packs. The desktop audio alert remains a fixed Hindi warning. See [NPCI fraud awareness](https://www.npci.org.in/fraud-awareness) for the payment rationale.

After a live warning, choose **Already shared something?** to stop tab capture and view next steps. The user can contact their bank and choose whether to open [India’s reporting portal](https://cybercrime.gov.in/) or call 1930. This button does not end the Meet call. The browser masks groups of three or more numeric digits in shared-tab captions and submitted message bubbles. This display filter does not remove spoken number words, raw dictation input or data passed through recognition. Use fictional examples.

## How decisions can fail

The web engine normalizes text and adds each matched category once. A sensitive code without enough context can lead to a question. At 5 points the high-risk branch activates. Scores of 2–4 prompt uncertainty. Short incomplete input can keep listening. Protective advice can suppress a sensitive term, while a separate demand can still trigger a warning.

These are reproducible text probes from the finale build. They isolate rules from recognition errors.

| Phrase | Basic analyzer | Meeting text path | Engineering implication |
|---|---|---|---|
| Main SBI se bol raha hoon OTP bhejiye | 7, warns | 7, warns | Common acronym handling corrected the earlier discrepancy. |
| Read out the six digits we sent you | 5, warns | 5, warns | Requests for digits now trigger the sensitive category. Indirect wording outside the covered patterns may still be missed. |

Run from the repository root with Node.js.

```js
// Save as a local CommonJS script in the repository root or paste into node.
const { analyze } = require('./public/analyzer')
const assess = require('./public/flow')
for (const phrase of ['Main SBI se bol raha hoon OTP bhejiye', 'Read out the six digits we sent you']) {
  console.log(phrase, analyze(phrase), assess(phrase).result)
}
```

## Services and privacy

The static public site needs no API key. The Node server defaults to port 3000. Use synthetic inputs for all tests. Keep optional credentials on the server and outside version control.

| Route | Contract |
|---|---|
| GET /api/config | Returns whether the optional model is configured. |
| POST /api/analyze | JSON body with a string field named text. On a configured server this can pass text to an external model. |
| GET /api/reputation | Returns reviewed entries. An empty response provides no assurance about a caller. |
| POST /api/reports | JSON field key contains a phone digest. A 202 response means pending review. A 429 asks clients to slow down. |
| GET /ready on localhost port 8765 | Checks service availability. Run POST /sample to exercise transcription. |
| POST /auto, /hi or /en on port 8765 | Local float32 audio, 4,000–640,000 bytes in multiples of four. Returns JSON text. Requires an accepted origin. |

The Python service binds to loopback. The Node process listens on all interfaces, so restrict network exposure during demos. Configure optional server features with PORT, ANTHROPIC_API_KEY, ANTHROPIC_MODEL and REPORT_DIR. Review the [example configuration](../.env.example). A paid model can introduce latency and per-request charges. Keep it off for local-only checks.

**Data handling.** The laptop processes shared clips in memory. Clear visible transcripts after testing. Browser history stores up to 20 verdicts and timestamps. Family details can persist in local settings. Browser speech, system recognition and external dictation may have separate network policies. Use the offline Android path when that distinction matters.

**Caller reports.** A digest can be matched by guessing phone numbers. Treat it as sensitive. Only sync with a trusted HTTPS service. The Android cache expires after seven days. Inspect submissions with `node moderate.js list`. A reviewer can use approve, dismiss or remove with a digest. Do not promote an entry without independent review. Establish deletion, appeal and abuse procedures before a public rollout.

## Verification and release checklist

- Run `node --test test/*.test.js` from the root. The finale suite has 31 web, API and behavior tests. See [tests](../test/) and [CI](../.github/workflows/checks.yml).
- Install JDK 17 and Android SDK 34. Run `powershell -File android/prepare-voice.ps1` from the root, then `cd android` and `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug`. The 25 Android unit tests cover scoring, microphone windows and regressions. The build writes the debug APK under app/build/outputs/apk/debug.
- Follow the [manual checklist](engineering.md). A public mobile Lighthouse run scored 96 for performance and 100 for accessibility, best practices and SEO. It measured the landing page only.
- The earlier Realme RMX3940 test missed both voices on a cellular call. The revised meter and input retry need another real call. A synthetic shared-tab warning passed. A live two-person Meet session remains unverified.
- Before a wider release, expand the shared fixtures and add signed distribution, permission review and device testing. Benchmark cold start, memory, battery and time from the end of speech to the first audible warning.

## Evidence and proposed field study

The [published Vashi interview](https://timesofindia.indiatimes.com/city/navi-mumbai/cheated-vashi-woman-suspects-bank-insider-in-e-fraud/articleshow/46257594.cms) illustrates a loss mechanism. The [Home Ministry figures](https://www.mha.gov.in/MHA1/Par2017/pdfs/par2025-pdfs/RS12032025/1505.pdf) cover digital arrest and related cybercrime. The [India Ageing Report](https://india.unfpa.org/sites/default/files/pub-pdf/20230926_india_ageing_report_2023_web_version_.pdf) provides demographic context. None establishes adoption or the number of reachable Android households.

Start with five consenting older adults. Use fictional bank, parcel, advice and indirect code scripts in random order. Ask what they would do next without coaching. Record language, device, input mode, intended action, actual action, help needed and elapsed seconds. Avoid names, phone numbers, real codes and raw recordings. Report counts and failures alongside successes.

For a later pilot, invite 100 households through five groups. The planning assumption is 60 first checks and 30 households completing a second check within 30 days. Track false alerts per benign scenario, missed warnings per risky scenario, unassisted completion and median warning delay. Separate audio capture failures from rule errors. The project has no measured field accuracy, retention rate or distribution agreements yet.
