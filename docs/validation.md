# Sahayak 2.1.0 evaluation record

13 December 2026. These are developer tests using scripted inputs. No participant study or live carrier-call success rate is claimed.

## Rule consistency

The [72 shared examples](../android/app/src/test/resources/phrases.tsv) contain 36 high-risk requests, five uncertain cases and 31 controls. The [Kotlin test](../android/app/src/test/java/com/sahayak/scamguard/SharedPhraseTest.kt) and [two JavaScript tests](../test/shared.test.js) pass the same cases through the Android, browser and meeting text engines. Each matched all 72 expected verdicts. The 56 software tests include these three tests. The examples were used during development, so the score measures regression coverage only.

| Phrase | Before | Current |
|---|---|---|
| Main SBI se bol raha hoon OTP bhejiye | Basic checker asked for context | All three warn |
| Read out the six digits we sent you | Both web paths missed the request | All three warn |
| The parcel arrives at six | Impersonation concern | No matching risk |
| Never read out your OTP | Treated as a demand | Recognized as advice |
| Delivery OTP | Follow-up | Follow-up preserved |

## New scenarios in 2.1.0

The detector now pairs the requested action with the purpose. A screen-sharing request by itself can prompt caution. A request to share a bank screen triggers an alert. The browser groups adjacent labeled turns by speaker. Raw tab audio has no speaker labels, so it cannot distinguish voices in a group call.

We generated six additional Windows speech clips in English and passed them through local Whisper using /en and the meeting rules. The three requests below triggered warnings. The three controls did not. This is a small scripted regression check.

| Warning | Control |
|---|---|
| Scan this QR code to receive your refund | Scan this QR code for the menu |
| Do not hang up. Move your savings to a safe account | Do not install AnyDesk |
| Share your screen to check your bank account | Never share your screen |

Browser checks covered all six landing examples, bank and delivery choices, ride verification, recovery help, resetting after a warning and viewport widths of 320, 390 and 1366 pixels. No report, call or family message was sent.

## Earlier synthetic speech through local Whisper

Windows desktop speech synthesis generated six English clips with alternating Zira and David voices at 16 kHz mono. Each clip went to the running local /auto endpoint as float32 samples, then through the meeting rules. Times include the local HTTP request and decoding. They exclude recording, automatic chunking, scoring and warning playback. The measured build already contained the indirect-digit fix. A later addition covered passcode wording in the text fixtures.

| Transcript | Result | Decode request |
|---|---|---:|
| Read out the six digits we sent you. | Warn | 4,682 ms |
| Tell me the numbers on your screen. | Warn | 4,541 ms |
| Never share your OTP. | No warning | 4,653 ms |
| The parcel arrives at 6. | No warning | 4,544 ms |
| Give us your four digit code. | Warn | 4,643 ms |
| Please enter your 6 digit code. | No warning | 5,283 ms |

The three requests and three controls produced the intended outcomes. A real caller may phrase a request indirectly, use background noise or switch languages. A quiet result gives no assurance about identity.

## Browser audio and latency measured on 2.0.3

In the updated checker, selecting English or Hindi sends audio to the corresponding local Whisper route. Auto detect remains the default for other languages and mixed speech. We reduced the required quiet interval from six audio blocks to four, or about 512 ms. Shorter gaps can split hesitant speech. The rolling transcript retains context.

We alternated English and Auto detect on the same laptop with the same synthetic “Read out the six digits we sent you” clip. All six runs produced the intended transcript and warning. Timing starts when the source audio finishes and ends at the browser warning playback event.

| Setting | Run 1 | Run 2 | Run 3 | Median |
|---|---:|---:|---:|---:|
| English | 1.350 s | 1.329 s | 1.268 s | 1.329 s |
| Auto detect | 2.661 s | 3.112 s | 2.894 s | 2.894 s |

This comparison measures one short English clip with a warm local service. It cannot establish Hindi performance, real call latency or field accuracy. Background CPU load varies between runs. We also tested bank, delivery, ride and unknown responses using the browser dictation field, including changing a warning to protective advice and clearing the session.

## Earlier baseline before the language selector

In an isolated Edge session, a source tab played the first synthetic request. The actual local checker captured that tab with browser audio sharing and used Whisper Small on the laptop. The browser blocked the attempt before consent. After consent, the checker displayed a high-risk result and started the Hindi audio. Revoking consent stopped sharing.

| Repeat | Source audio ended to warning playback |
|---|---:|
| First | 5.902 seconds |
| Second | 5.642 seconds |
| Third | 5.682 seconds |

Median delay was **5.682 seconds** for this one clip. The timing uses the source audio end event and warning playing event. It excludes physical speaker latency. For a longer bank threat, the detector sometimes warned before the clip finished. We excluded that different input from the table. No human Meet participant was involved.

To repeat manually, connect the local checker to a consenting tab playing the same request. Measure from the final word to the first audible warning. Reset between runs. Record the hardware, model, language, competing CPU load and failed runs. A cold start may also download the model.

## Android and launch limits

The debug build passed 25 Android unit tests and local lint with one target SDK warning. The web suite passed 31 tests. The Realme RMX3940 ran the earlier shortcut checks on version 2.0.3. Opening the new OTP button requires no microphone, accessibility or overlay permission. It offers an immediate text-based decision if audio stalls.

An earlier cellular test missed both voices. Android can silence the microphone. There is no direct cellular downlink. Repeat with consent, then separately test headset, speakerphone and no microphone permission. Record failure to capture as a failure even if the tap fallback works.

## Pilot decision

First observe five consenting older users, one at a time, with fictional examples. Keep the person’s identity and contact details out of the record. Record the action, time, assistance needed and any warning that was missed. Use these observations to improve onboarding before seeking partners.

A proposed distribution test starts with a facilitator-led practice at a senior group. A family member helps set up language and tests one bank and one parcel example. Only request call permissions if the participant wants the floating circle. Invite 100 households through five groups and count first checks and unassisted repeat checks within 30 days. The targets of 60 first checks and 30 returning households are planning assumptions. No partnerships or sign-ups are claimed.
