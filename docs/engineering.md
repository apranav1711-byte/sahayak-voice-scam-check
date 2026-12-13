# How to evaluate Sahayak

## What runs where

| Input | Recognition | Decision | When it fails |
| --- | --- | --- | --- |
| Caller description on Android | In-call Whisper Tiny on device, system recognition or offline Whisper outside calls | Kotlin rules and purpose questions | Mic meter, input retry and manual categories |
| Google Meet tab on the laptop | Browser shares tab audio with permission. Python runs multilingual Whisper Small locally. | Browser rules, rolling text and a Hindi voice warning | The user can switch to dictation or the phone. |
| Web dictation | Wispr Flow or a chosen text input | Browser rules | Enter a message manually. |
| Public example | Bundled synthetic audio and matching text | Browser rules | Interactive text examples remain available without audio or WebGL. |

The detector treats a bare OTP differently from a bank demand and checks for advice against sharing. A result is a heuristic warning. It cannot prove identity. Number reports only affect the reviewed list after a moderator approves them. Number digests are susceptible to guessing.

## Implementation decisions

- The landing page uses a WebGL mesh with a shader for its surface. Audio energy moves the surface. Rendering pauses off screen and in background tabs, and the page respects reduced motion. The fallback image comes from the same renderer.
- Fonts, images and audio live with the web app. WOFF2 fonts, responsive WebP images and opt-in MP3 playback reduce startup transfers. The server streams downloads, compresses text responses and supports ETags and HEAD requests.
- The Android audio worker passes bounded PCM segments to the model. The app can try another source if the first returns silence. Android does not provide a direct cellular stream. The laptop processes short chunks in memory. Disconnecting the tab ends capture.
- Local checks require no paid language model. Optional server opinions only increase caution. Keep secrets outside public files and leave optional cloud checks disabled for the demo.

## Reproduce

Run the [setup steps](../README.md#live-meet-check-on-a-laptop), then run these from the project root.

```powershell
node --test
npx lighthouse@12.8.2 http://localhost:3000/ --only-categories=performance,accessibility,best-practices,seo --output=html --output-path=./tools/audit.html --chrome-flags="--headless"
powershell -File android/prepare-voice.ps1
cd android
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Lighthouse is a lab check of one web page. The public host and local server may perform differently. Check Android separately on physical phones, including an actual call with consent.

## Manual acceptance checks

1. Play the sample. Pause, resume and wait for the Hindi warning. Check captions with sound muted.
2. Disable motion. Navigate with Tab and Enter. Open a language from the language row.
3. Compare the bank request, delivery question and advice in the interactive checker. Try a phrase of your own without real credentials.
4. In a local Meet session, share only the consenting tab. Stop sharing midway through a sentence. Reset and verify the previous result does not return.
5. In Android, try a short, quiet description. Use the category buttons if the microphone is unavailable. Try both bank and delivery follow-ups.

## Dependencies and evidence

The project uses [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx), [Whisper](https://github.com/openai/whisper) and [faster-whisper](https://github.com/SYSTRAN/faster-whisper). Model preparation verifies the Android dependencies by checksum. See android/app/src/main/assets for license notices and public/fonts for the font licenses. The call example uses synthesized speech and the Hindi warning uses a fixed synthesized phrase. The illustrations of the phone are app screenshots. No customer call audio is bundled.
