# API reference

Implementation sources are [server.js](../server.js) and [demo.py](../demo.py). These are prototype services. Static GitHub Pages does not run the Node or Python endpoints.

## Node service

Default base URL is http://localhost:3000. There is no application authentication. Avoid exposing a server with a paid API key directly to an untrusted network.

### GET /api/config

Returns `{"llm":false}` when no second-opinion key is configured.

### POST /api/analyze

Send JSON with a string named text. The body reader limits input to 20,000 JavaScript string characters.

```powershell
$body = @{text='Tell me your bank OTP'} | ConvertTo-Json
Invoke-RestMethod http://localhost:3000/api/analyze -Method Post -ContentType application/json -Body $body
```

Response fields include verdict, score, signals, genuineWarning, context and llm. A signal has code and label. Verdict is listening, safe, unsure or scam. The internal safe value means no matching risk under these rules. It cannot verify a caller.

The llm field is off, ok or error. A configured model may raise caution. Its verdict does not recalibrate the rule score. Failure preserves the local result. Direct API callers must decide whether sending text to a configured model is appropriate.

An absent string returns 400 with error text required. Invalid JSON returns 400. An oversized body returns 413. Errors use a JSON error field.

### GET /api/reputation

Returns an array of approved lowercase SHA-256 digests, up to 10,000 entries. A missing data file returns an empty array. No match means unrated.

### POST /api/reports

Send application/json with a lowercase 64-character hex string named key. The service accepts digests only. It returns 202 with `{"status":"pending"}`. Approval requires the local moderation command.

| Status | Meaning |
|---|---|
| 400 | Invalid digest or malformed JSON |
| 413 | Body exceeded 256 characters |
| 415 | JSON content type missing |
| 429 | More than ten attempts per socket IP per minute or rate-limit table full |
| 503 | Pending queue reached its configured size limit |

The IP comes from the socket. Proxy deployments need a reviewed rate-limit design. A phone digest remains guessable and sensitive.

### Moderation

Use `node moderate.js list` to inspect the queue. Other commands require a digest argument.

```shell
node moderate.js approve DIGEST
node moderate.js dismiss DIGEST
node moderate.js remove DIGEST
```

Replace DIGEST with a reviewed entry. Approve and dismiss require a pending report. Remove withdraws an approved entry. Inside Docker use `docker compose exec -T sahayak node moderate.js list`. Human review must establish evidence before publishing.

## Local Python service

The service binds to 127.0.0.1:8765. It accepts Host values localhost:8765 and 127.0.0.1:8765. POST requires Origin http://localhost:3000 or http://127.0.0.1:3000.

| Route | Request | Response |
|---|---|---|
| GET /ready | No body | JSON auto=true |
| POST /sample | No audio needed | JSON text from bundled English sample |
| POST /auto | Raw audio | JSON text using automatic language detection |
| POST /hi | Raw audio | JSON text with Hindi selected |
| POST /en | Raw audio | JSON text with English selected |

Audio must be 16 kHz mono little-endian float32 PCM. Content length must be 4,000–640,000 bytes and divisible by four. Samples must be finite. WAV headers must be decoded before submission. Quiet or very short audio can return empty text.

Invalid host or origin returns 403. Invalid audio returns 400. Unknown routes return 404. Decoding failure returns 500. Python errors use the HTTP server’s error response, so clients must check status before parsing JSON. The browser uses a 20-second request timeout.

Audio is decoded in memory. Model loading and transcription share a lock. This is a local demo service and has no production concurrency guarantee.

