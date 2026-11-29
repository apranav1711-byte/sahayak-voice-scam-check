# Sahayak – voice-first scam-call protection for India

When a stranger calls and says "your account will be blocked, tell me the OTP", the person has seconds to decide.
Sahayak listens (speaker on, phone close), checks what is being said, and answers **out loud in their own language**:
*"This is a scam. No bank asks for your OTP. Hang up."* No reading or typing needed.

Languages: Hindi, English, Tamil, Telugu, Bengali, Marathi (Hinglish and mixed speech handled).

## The Android app (main product)

Native Kotlin app in [`android/`](android). When an **unknown number** calls (saved contacts are skipped), a **green
floating circle** appears on top of the call screen. Tap it and tell Sahayak what the caller is asking for, by
**voice** ("OTP maang raha hai", "paisa maang raha hai", "dhamki de raha hai") or by tapping one of four big buttons
(OTP, money, threat, link/app). Sahayak turns the screen red, beeps, vibrates and warns you out loud in your language
("This is a scam, do not share the OTP, hang up"), then asks "Did you share anything?", and offers one-tap **1930**
(cybercrime helpline) and a **WhatsApp alert** to a family member. Everything runs on the phone, no internet or API key.

- Install: download [`public/sahayak.apk`](public/sahayak.apk) (also served at `/sahayak.apk` by the web app), open it,
  and tick every item on the first screen (microphone, call detection, who is calling, display over other apps,
  accessibility). Turn the Accessibility switch back on after each app update (Android resets it).
- Build it yourself: open `android/` in Android Studio, or `cd android && ./gradlew assembleDebug`
  (JDK 17+ and the Android SDK; set `sdk.dir` in `android/local.properties`).
- Unit tests: `cd android && ./gradlew testDebugUnitTest`.

**Why the user reports what the caller says (honest design note):** we tested on a real phone: Android never lets
an app record the other person's voice on a call, and on our test phone the speaker-phone route did not give the
recognizer usable audio of the caller. The user's own voice does get through, so the user is the sensor. The
user does not need to read or type anything, and can tap instead of speaking so the caller does not hear them.

## The web version (also what `docker compose` starts)

A browser version of the same idea, with a type-or-speak test page and the `/api/analyze` server.

## Run the web version (one command)

```bash
docker compose up --build
```

Open http://localhost:3000. No keys or `.env` file needed.

Without Docker: `node server.js` (Node 18+, zero dependencies).

> The microphone only works on `localhost` or HTTPS, and speech recognition needs **Chrome** (Android or desktop).

## How to try it

1. Tap the big mic, allow the microphone, put the call on speaker next to the phone.
2. Speak or play a scam-style sentence, e.g. *"Main bank se bol raha hoon, KYC pending hai, abhi OTP batao."*
3. The card turns red, the phone beeps and vibrates, and Sahayak speaks the warning, then asks *"Did you share anything?"* (answer by voice or button).
4. Use **Report on 1930** (opens the dialler) and **WhatsApp family** (real pre-written message).
5. No mic? Use *Try a sample call* or type/paste an SMS.

Say *"Tamil mein bolo"* / *"speak English"* to switch language by voice.

## How it works

- `public/app.js`: browser speech recognition (Web Speech API) → text → `/api/analyze` → spoken reply (speechSynthesis).
  The mic is paused while Sahayak speaks so it never hears and flags its own words.
- `analyzer.js`: offline multilingual rule engine (OTP/PIN asks, fake KYC, threats, prizes, remote apps, fees,
  loan-app pressure, "digital arrest"). A genuine "never share your OTP" bank SMS is recognised as safe.
  Weak evidence gives "not sure", never "safe".
- `server.js`: tiny Node server. If `ANTHROPIC_API_KEY` is set it asks an LLM for a second opinion, which can only
  make the verdict **more cautious**. If the key is missing or the call fails, it falls back to the rules.
- Audio is never recorded or stored. History and the family contact live only in the browser's localStorage.

## Failure handling

| Problem | What Sahayak does |
|---|---|
| Noise / low confidence | Asks to repeat (max 2), then shows 3 big icon buttons |
| Caller too faint | "Turn the speaker up, keep the phone close" |
| Silence 6 s | "I am listening, please speak" |
| Mixed languages | Scam words are matched across all supported languages |
| Not sure | Yellow card, "share nothing, call your bank yourself" |
| No AI key / no AI | Offline rules keep working |
| Mic blocked by the phone's call | Type or paste the message instead |

## Limits (honest)

- A web app cannot hear the caller directly or draw over the phone's call screen. It listens through the mic with the
  call on speaker. On some phones the active call blocks the mic. A native Android app (overlay + foreground service) is the next step.
- Rule-based detection can miss new scam wording; the LLM option and a growing phrase list improve this.

## Tests

```bash
node --test
```
