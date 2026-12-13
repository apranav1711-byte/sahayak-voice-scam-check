# Contributing

Read the [documentation index](docs/README.md), [setup guide](docs/setup.md) and [known limitations](docs/validation.md) before changing behavior.

## Development loop

1. Create a branch and reproduce the behavior with synthetic input.
2. Update the smallest relevant module.
3. For detection changes, add risky examples and plausible harmless controls to android/app/src/test/resources/phrases.tsv.
4. Keep Kotlin and JavaScript decisions aligned. Speaker grouping belongs in public/flow.js.
5. Run Node tests, the evaluation command and Android checks for affected behavior.
6. Update the documentation when setup, contracts or visible behavior changes.

```shell
node --test
node evaluate.js
```

From android, run `gradlew.bat testDebugUnitTest lintDebug assembleDebug` on Windows or `bash gradlew testDebugUnitTest lintDebug assembleDebug` on Linux. Prepare speech dependencies first.

## Source ownership

| Change | Main files |
|---|---|
| Risk rules | public/analyzer.js and Android Analyzer.kt |
| Meeting transcript handling | public/flow.js |
| Shared-tab interface | public/live.html |
| Browser chat | public/app.js |
| Landing experience | public/index.html, landing.js, landing.css, orb.js |
| Android interface | MainActivity.kt, BubbleService.kt, Design.kt |
| Local recognition | demo.py and Android Whisper.kt |
| Reports and moderation | server.js, moderate.js, Android Community.kt |
| Shared interface text | public/locales/ui.json |

## Test interpretation

Fixture results describe development examples. Keep an independent unseen evaluation set separate if one is collected. Do not turn software test counts into an accuracy claim. Record language, device, input mode, expected result and observed failure without private call content.

## Pull request content

Explain the trigger, behavior change, tests and known limitations. Include screenshots for visible changes and paired examples for detection changes. Do not commit API keys, personal numbers, private audio, local SDK paths or report queues.

The current package declares MIT in package.json, but the repository does not contain a standalone project license grant. Confirm redistribution terms with the owner before reusing project code. Third-party dependencies retain their own licenses.

