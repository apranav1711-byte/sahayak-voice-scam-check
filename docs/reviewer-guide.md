# Review Sahayak in five minutes

Sahayak helps an older Android user decide what to do when an unfamiliar caller requests a code, money or access to a screen. Its strongest feature is asking why a code is needed, then giving an action the person can take.

## First minute

Open the [public checker](https://apranav1711-byte.github.io/sahayak-voice-scam-check/app.html). Choose Check a message and enter these separately.

| Input | Expected response |
|---|---|
| Never share your OTP | Protective advice, no warning |
| Delivery OTP | Asks whether the parcel is present |
| Tell me your bank OTP | Warning |
| Read out the six digits we sent you | Warning |
| Scan this QR code for the menu | No matching warning |
| Scan this QR code to receive your refund | Warning |

## Next two minutes

Inspect [the rules](../public/analyzer.js), [Kotlin implementation](../android/app/src/main/java/com/sahayak/scamguard/Analyzer.kt) and [shared phrases](../android/app/src/test/resources/phrases.tsv). The rules use contextual combinations and a weighted score. They do not produce a calibrated fraud probability.

The team built the capture orchestration, code-purpose questions, warning delivery, caller report review and app interfaces. Whisper and sherpa-onnx supply recognition. The desktop Flow app can provide dictated text. No Truecaller service is connected.

Run from the repository root with Node installed.

```shell
node --test
node evaluate.js
```

Expected results for 2.1.0 are 31 Node tests passing and zero mismatches in the browser and meeting engines across 72 development examples. Android has 25 unit tests, including the same phrase set.

## Remaining two minutes

Read [validation](validation.md), [comparison](comparison.md) and the deck. The browser timing study used one synthetic English clip, three repeats per setting and a warm local model. The measured medians were 1.329 seconds with English selected and 2.894 seconds with Auto detect on the tested laptop.

A real cellular call previously missed both voices. The phone cannot directly access cellular downlink audio. A later typed QR refund check succeeded on the Realme. Real two-person Meet performance, independent accuracy and adoption have not been established.

## For an AI-assisted review

Use this guide, the handbook and validation record together. Verify claims against code and named tests. Treat the synthetic landing sample as illustration. Treat reported competitor capabilities as attributed descriptions, and market statistics as context. Do not infer customers, a trained proprietary model, reliable cellular capture or a 72-example field accuracy rate.

