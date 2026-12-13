# Setup and operation

Run commands from the repository root unless a step changes the directory. Use synthetic text and audio when rehearsing.

## Web checker with Node

Node 22 is used in CI. The server has no npm runtime dependencies.

```shell
git clone https://github.com/apranav1711-byte/sahayak-voice-scam-check.git
cd sahayak-voice-scam-check
node server.js
```

Open http://localhost:3000/app.html. Stop with Ctrl+C. The default server listens on all interfaces. Docker Compose limits its published port to loopback.

## Web checker with Docker

Start Docker Desktop on Windows, then run:

```shell
docker compose up -d --build sahayak
docker compose logs --tail 30 sahayak
```

Open http://localhost:3000/app.html. Stop using `docker compose stop sahayak`. The named reports volume persists. Rebuild after changing files because Compose uses a built image.

## Live tab audio

Python 3.13 was used on the development laptop. Recognition uses CPU int8 Whisper Small. The model downloads on first decoding and remains cached under tools/whisper/desktop. Internet is needed for the initial dependency and model downloads.

```powershell
python -m pip install -r requirements-demo.txt
.\Start-Live-Demo.cmd
```

Alternatively, leave the Node server or container running in one terminal and run `python demo.py` in another. Do not launch a second Python service if port 8765 is already occupied.

```powershell
Invoke-RestMethod http://localhost:8765/ready
Invoke-RestMethod http://localhost:8765/sample -Method Post -Headers @{Origin='http://localhost:3000'}
```

Readiness confirms the HTTP service. The sample exercises decoding. Open http://localhost:3000/app.html#live in Chrome or Edge. Join a meeting in another tab, get consent and select that tab with audio. Choose English or Hindi only when appropriate. Auto detect supports mixed and other languages. The fixed desktop warning audio is Hindi.

Use headphones to avoid feeding the warning back into the meeting. Revoking consent or choosing recovery stops tab capture. It does not end the meeting. Stop Python with Ctrl+C after testing.

The public GitHub Pages site supports local text analysis but cannot provide this localhost speech service.

## Android build

Install JDK 17, Android SDK platform 34 and PowerShell. Set JAVA_HOME to the JDK installation and configure ANDROID_HOME or android/local.properties with the SDK path.

```powershell
powershell -File android/prepare-voice.ps1
Set-Location android
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

On Linux, use `pwsh -File android/prepare-voice.ps1` from the root, then `cd android` and `bash gradlew testDebugUnitTest lintDebug assembleDebug`. See CI for the tested Linux setup.

The preparation script downloads checksum-verified speech dependencies into tools/whisper. The APK is written to android/app/build/outputs/apk/debug/app-debug.apk. Android API 26 or newer is required. The distributed APK is debug-signed and targets SDK 34.

Install on your test device, choose a language, and start with **Check an OTP without the mic**. Configure optional permissions only for the features you want. See the [Android walkthrough](../README.md#-android-app) and [handbook](handbook.md#android-setup-and-recovery).

## Optional configuration

| Variable | Default | Effect |
|---|---|---|
| PORT | 3000 | Node listener port |
| ANTHROPIC_API_KEY | Empty | Enables server-side second opinion |
| ANTHROPIC_MODEL | claude-haiku-4-5-20251001 | Model sent to the external API |
| REPORT_DIR | data beside server.js | Report queue and approved digests |

Node does not load .env automatically. Set process environment variables before launching it. Docker Compose reads the root .env for its declared variables. Never place keys in public files.

The live client expects port 8765 for Python and accepts web origins on port 3000. Changing the Node port requires coordinated changes in demo.py and the live client. An API key can send submitted text to Anthropic. The default local rule path requires no paid API.

## Troubleshooting

| Symptom | Check |
|---|---|
| Port already in use | Inspect the existing process and reuse the working service. Avoid starting duplicates. |
| Flat audio meter | Share the correct tab with audio and check the remote participant is unmuted. |
| No transcript | Exercise /sample, inspect the Python console and allow the initial model download. |
| No sound | Test the warning button and check output device and playback permission. |
| Phone hears nothing during a call | Use the manual check. Android can supply silence. |
| New website code is missing locally | Rebuild the Docker image and reload the page. |
| Gradle cannot find the speech library | Run prepare-voice.ps1 before building. |
| Dependency download fails | Retry after the service recovers. Preserve checksum verification. |

Do not use destructive cleanup commands to resolve a port conflict or dependency error.

