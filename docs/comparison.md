# How Sahayak compares with existing tools

Reviewed 13 December 2026. The comparison uses published product descriptions and repository documentation. We have not tested the other products head to head.

| Alternative | What it already does | Why someone might still try Sahayak |
|---|---|---|
| [Phone by Google](https://blog.google/security/new-android-security-features-dec-2026/) | Scam detection on eligible Pixel devices in India. Google also describes availability on select Samsung Galaxy devices. | The Android quick check works with a tap even when the phone cannot supply call audio. |
| [Truecaller Family Protection](https://support.truecaller.com/support/solutions/articles/81000419396-faq-family-protection) | Family administrators can get fraud alerts and intervene remotely for supported Android members. | The person taking the call can ask about the request independently while a family member is unavailable. Sahayak has no comparable remote hang-up service. |
| [ScamShield](https://github.com/pranam-s/ScamShield) | The project describes live Indian-language transcription and DistilBERT risk classification. Its authors report a survey of 13 people. | Sahayak’s rules and purpose questions can be tested with paired examples. Independent user research is still missing for Sahayak. |
| [DesiShield](https://github.com/Jasmitha1474/DesiShield) | The project describes multilingual phishing checks, Hinglish examples and browser speech input. | Sahayak also offers Android call controls and a local laptop path for consenting shared-tab audio. |

## A decision a reviewer can test

Keep caller identity unknown. Compare “Never share your OTP”, “Delivery OTP” and “Tell me your bank OTP”. The first is advice. The second needs a check that the parcel is present. The last triggers a warning. Then try “Read out the six digits we sent you” to test an indirect request. Use fictional scenarios throughout.

The live checker also lets the user clarify a code by choosing bank, delivery, ride or uncertainty. A physical match still calls for checking the purpose in the official app. The Android shortcut works without overlay or microphone access.

## Where incumbents have an advantage

A system dialer has deeper phone integration. Truecaller has an existing family network. A model trained on representative speech could cover wording our rules miss. Sahayak has no exclusive dataset, signed distribution agreements or measured retention. A useful next experiment is to compare the time to a correct, unassisted decision with and without Sahayak, using the same fictional scenarios in randomized order.

See the [test record](validation.md) for evidence and limitations.
