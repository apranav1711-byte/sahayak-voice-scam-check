// Zero-dependency server: serves the PWA and exposes POST /api/analyze.
// Starts with no keys. If ANTHROPIC_API_KEY is set, an LLM gives a second opinion
// (it can only raise caution, never lower it).
const http = require('node:http');
const { pipeline } = require('node:stream');
const { createGzip } = require('node:zlib');
const fs = require('node:fs');
const path = require('node:path');
const { analyze } = require('./public/analyzer');

const PORT = Number(process.env.PORT) || 3000;
const PUBLIC = path.join(__dirname, 'public');
const API_KEY = process.env.ANTHROPIC_API_KEY || '';
const MODEL = process.env.ANTHROPIC_MODEL || 'claude-haiku-4-5-20251001';
const RANK = { listening: 0, safe: 1, unsure: 2, scam: 3 };

const MIME = {
  '.woff2': 'font/woff2',
  '.webp': 'image/webp',
  '.mp3': 'audio/mpeg',
  '.wav': 'audio/wav',
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.apk': 'application/vnd.android.package-archive',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.ico': 'image/x-icon',
};

const SYSTEM_PROMPT = `You protect people in India from phone and SMS fraud. The user message is a transcript of a call
or an SMS (Hindi, Tamil, Telugu, Bengali, Marathi, English or a mix). Decide if it is a scam.
Scam signs: asking for OTP/PIN/CVV, threats of blocking or arrest, fake KYC, lottery, loan-app threats, remote apps
(AnyDesk), paying a fee first, "digital arrest". A genuine bank message that WARNS not to share the OTP is safe.
Reply with ONLY JSON: {"verdict":"safe|unsure|scam","reason":"max 12 words"}. If unsure, choose "unsure".`;

async function llmOpinion(text) {
  const res = await fetch('https://api.anthropic.com/v1/messages', {
    method: 'POST',
    headers: {
      'content-type': 'application/json',
      'x-api-key': API_KEY,
      'anthropic-version': '2023-06-01',
    },
    body: JSON.stringify({
      model: MODEL,
      max_tokens: 120,
      system: SYSTEM_PROMPT,
      messages: [{ role: 'user', content: text.slice(0, 4000) }],
    }),
    signal: AbortSignal.timeout(6000),
  });
  if (!res.ok) throw new Error('LLM HTTP ' + res.status);
  const data = await res.json();
  const raw = data.content?.[0]?.text || '';
  const parsed = JSON.parse(raw.slice(raw.indexOf('{'), raw.lastIndexOf('}') + 1));
  if (!['safe', 'unsure', 'scam'].includes(parsed.verdict)) throw new Error('bad verdict');
  return parsed;
}

async function handleAnalyze(text) {
  const result = analyze(text);
  result.llm = 'off';
  if (API_KEY && !result.context && result.verdict !== 'listening') {
    try {
      const opinion = await llmOpinion(text);
      result.llm = 'ok';
      if (RANK[opinion.verdict] > RANK[result.verdict]) {
        result.verdict = opinion.verdict;
        result.signals.push({
          code: 'ai',
          label: 'AI check: ' + String(opinion.reason || '').slice(0, 80),
        });
      }
    } catch (err) {
      result.llm = 'error'; // keep the rule-based verdict
    }
  }
  return result;
}

function readBody(req, limit = 20000) {
  return new Promise((resolve, reject) => {
    req.setEncoding('utf8');
    let body = '';
    req.on('data', (c) => {
      if (body.length <= limit) body += c;
      if (body.length > limit) reject(new Error('too large'));
    });
    req.on('end', () => resolve(body));
    req.on('error', reject);
  });
}

function sendJson(res, status, obj) {
  res.writeHead(status, { 'content-type': 'application/json' });
  res.end(JSON.stringify(obj));
}

function serveStatic(req, res) {
  const urlPath = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  const file = path.normalize(path.join(PUBLIC, urlPath === '/' ? 'index.html' : urlPath));
  if (!file.startsWith(PUBLIC + path.sep)) {
    res.writeHead(403);
    return res.end('Forbidden');
  }
  fs.stat(file, (err, stat) => {
    if (err || !stat.isFile()) {
      res.writeHead(404);
      return res.end('Not found');
    }
    const ext = path.extname(file);
    const type = MIME[ext] || 'application/octet-stream';
    const tag = 'W/"' + stat.size + '-' + Math.floor(stat.mtimeMs) + '"';
    const compress = /^(text\/|image\/svg|application\/json)/.test(type) && stat.size > 1024;
    const gzip =
      compress && /\bgzip\b(?!\s*;\s*q=0(?:\.0*)?(?:,|$))/.test(req.headers['accept-encoding'] || '');
    const headers = {
      'Content-Type': type,
      ETag: tag,
      'X-Content-Type-Options': 'nosniff',
      'Cache-Control': /\.(woff2|webp|mp3|wav)$/.test(ext) ? 'public, max-age=604800' : 'no-cache',
    };
    if (compress) headers.Vary = 'Accept-Encoding';
    if (tag === req.headers['if-none-match']) {
      res.writeHead(304, headers);
      return res.end();
    }
    if (gzip) headers['Content-Encoding'] = 'gzip';
    else headers['Content-Length'] = stat.size;
    res.writeHead(200, headers);
    if (req.method === 'HEAD') return res.end();
    // pipeline applies backpressure and closes the file if a download is cancelled.
    const input = fs.createReadStream(file);
    pipeline(input, ...(gzip ? [createGzip()] : []), res, (error) => {
      if (error && !res.destroyed) res.destroy(error);
    });
  });
}

// Reports never affect a warning until a moderator reviews the digest.
const directory = process.env.REPORT_DIR || path.join(__dirname, 'data');
const digest = /^[a-f0-9]{64}$/;
const attempts = new Map();
function approved() {
  const file = path.join(directory, 'approved.json');
  if (!fs.existsSync(file)) return [];
  const entries = JSON.parse(fs.readFileSync(file, 'utf8'));
  return entries.filter((key) => typeof key === 'string' && digest.test(key)).slice(0, 10000);
}
async function receiveReport(req, res) {
  if (req.headers['content-type']?.split(';')[0] !== 'application/json')
    return sendJson(res, 415, { error: 'JSON required' });
  const { key } = JSON.parse(await readBody(req, 256));
  if (typeof key !== 'string' || !digest.test(key)) return sendJson(res, 400, { error: 'invalid digest' });
  const now = Date.now();
  for (const [ip, item] of attempts) if (item.until < now) attempts.delete(ip);
  const ip = req.socket.remoteAddress;
  const item = attempts.get(ip) || { count: 0, until: now + 60000 };
  if (++item.count > 10 || attempts.size >= 5000) return sendJson(res, 429, { error: 'slow down' });
  attempts.set(ip, item);
  fs.mkdirSync(directory, { recursive: true, mode: 0o700 });
  const queue = path.join(directory, 'pending.txt');
  if (fs.existsSync(queue) && fs.statSync(queue).size >= 650000)
    return sendJson(res, 503, { error: 'review queue full' });
  if (!fs.existsSync(queue) || !fs.readFileSync(queue, 'utf8').includes(key))
    fs.appendFileSync(queue, key + '\n', { mode: 0o600 });
  sendJson(res, 202, { status: 'pending' });
}

const server = http.createServer(async (req, res) => {
  try {
    if (req.method === 'GET' && req.url === '/api/reputation') return sendJson(res, 200, approved());
    if (req.method === 'POST' && req.url === '/api/reports') return await receiveReport(req, res);
    if (req.method === 'GET' && req.url === '/api/config')
      return sendJson(res, 200, { llm: Boolean(API_KEY) });
    if (req.method === 'POST' && req.url === '/api/analyze') {
      const { text } = JSON.parse((await readBody(req)) || '{}');
      if (typeof text !== 'string') return sendJson(res, 400, { error: 'text required' });
      return sendJson(res, 200, await handleAnalyze(text));
    }
    if (req.method === 'GET' || req.method === 'HEAD') return serveStatic(req, res);
    res.writeHead(405);
    res.end();
  } catch (err) {
    sendJson(res, err.message === 'too large' ? 413 : 400, { error: 'bad request' });
  }
});

if (require.main === module) {
  server.listen(PORT, '0.0.0.0', () => {
    console.log(
      `Sahayak running on http://localhost:${PORT} (AI check: ${API_KEY ? 'on' : 'off - using offline rules'})`,
    );
  });
}

module.exports = { server };
