# Third-party components and media

Sahayak builds its own interfaces, contextual rules, capture workflow and report moderation around external recognition tools.

| Component | Role | Repository evidence |
|---|---|---|
| Whisper | Speech model | android/app/src/main/assets/whisper-license.txt |
| sherpa-onnx | Android inference runtime | android/app/src/main/assets/sherpa-license.txt |
| ONNX dependencies | Android model execution | android/app/src/main/assets/onnx-license.txt |
| faster-whisper | Laptop recognition | requirements-demo.txt |
| NumPy | Audio sample handling | requirements-demo.txt |
| Bundled fonts | Landing typography | public/fonts license files |

The Android preparation script checks hashes for downloaded artifacts. Review each component’s upstream license and bundled notices before redistribution. This table is an inventory, not a replacement for those terms.

App images are screenshots. The sample caller audio and fixed Hindi alert are synthesized. The animated presentation illustrates an OTP flow with screenshots. It is separate from live detection evidence. Competitor names and descriptions are attributed in docs/comparison.md. No competitor source code was copied into these improvements.

The package metadata declares MIT, but no standalone project LICENSE file is present. The owner should resolve the intended grant before third-party redistribution.

