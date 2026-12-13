# Sahayak 2.1.0

This update adds QR refund, pressured transfer and financial screen-sharing checks. It includes six-language written guidance, a recovery option on the live checker and numeric masking for browser previews. The Android home-screen OTP shortcut still works without microphone or overlay permissions. Android, browser and meeting rules now recognize indirect digit requests and SBI variants. The [validation report](https://github.com/apranav1711-byte/sahayak-voice-scam-check/blob/main/docs/validation.md) covers 72 shared examples and measured synthetic speech delays.

Android includes a mic meter, local in-call Whisper and a fallback input when Android supplies silence. A real cellular test missed speech on the previous build. The new audio path passed a synthetic on-device test. Cellular reliability still needs field validation.

The laptop demo processes shared Meet tab audio with local Whisper and speaks a Hindi warning. See [setup and rehearsal](https://github.com/apranav1711-byte/sahayak-voice-scam-check/blob/main/docs/demo-script.md).

## Try the new checks

- In the call circle, tap **OTP**. Choose banking or login for a warning. Delivery and ride codes get a follow-up about whether the parcel or vehicle is present. Verify the purpose in the official app. Never read a banking or login code to a caller.
- In **Settings → Caller checks**, try the English sample. It uses bundled Whisper Tiny. Enable offline voice to use Whisper for your own speech. Otherwise the system recognizer may use the network.
- The speaker test uses the microphone in short bursts for up to 30 seconds with consent. It may miss words during decoding or hear silence during calls. Android does not provide this app with the other party's cellular audio stream. Only analyze audio you have permission to use. The file picker processes up to one minute locally. Choose the app language to match the recording.
- Select Sahayak in Android's caller ID and spam settings to enable screening where supported. This may replace an existing screening app. Local flags, a carrier verification failure when available and a reviewed list can raise concern. Unrated means there is no evidence either way. Calls remain connected.
- Community data starts empty. Set a trusted HTTPS server and sync manually. The Android cache expires after seven days. Opt-in reports contain a SHA-256 phone digest that can be matched by guessing numbers. No Truecaller data is bundled.

## Review reports

Use `docker compose exec -T sahayak node moderate.js list` on the server. Independently verify each report before running the same command with `approve <digest>` in place of `list`. Use `dismiss <digest>` for pending reports or `remove <digest>` to withdraw an approved entry. Local Docker binds to loopback. Phone sync requires a reachable HTTPS service.

## Verification

25 Android and 31 Node tests passed. The Realme RMX3940 ran the offline English sample. Carrier coverage, microphone availability and recognition accuracy vary. The APK is a debug build targeting SDK 34.
