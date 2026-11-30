// Zero-dependency server: serves the PWA and exposes POST /api/analyze.
// Starts with no keys. If ANTHROPIC_API_KEY is set, an LLM gives a second opinion
// (it can only raise caution, never lower it).
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const { analyze } = require('./public/analyzer');

const PORT = Number(process.env.PORT) || 3000;
const PUBLIC = path.join(__dirname, 'public');
const API_KEY = process.env.ANTHROPIC_API_KEY || '';
const MODEL = process.env.ANTHROPIC_MODEL || 'claude-haiku-5-5';
const RANK = { listening: 0, safe: 1, unsure: 2, scam: 3 };

const MIME = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.css': 'text/css; charset=utf-8',
  '.json': 'application/json', '.svg': 'image/svg+xml', '.png': 'image/png', '.ico': 'image/x-icon',
};

const SYSTEM_PROMPT = `You protect people in India from phone and SMS fraud. The user message is a transcript of a call
or an SMS (Hindi, Tamil, Telugu, Bengali, Marathi, English or a mix). Decide if it is a scam.
Scam signs: asking for OTP/PIN/CVV, threats of blocking or arrest, fake KYC, lottery, loan-app threats, remote apps
(AnyDesk), paying a fee first, "digital arrest". A genuine bank message that WARNS not to share the OTP is safe.
Reply with ONLY JSON: {"verdict":"safe|unsure|scam","reason":"max 12 words"}. If unsure, choose "unsure".`;

async function llmOpinion(text) {
  const res = await fetch('https://api.anthropic.com/v1/messages', {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'x-api-key': API_KEY, 'anthropic-version': '2023-06-01' },
    body: JSON.stringify({ model: MODEL, max_tokens: 120, system: SYSTEM_PROMPT, messages: [{ role: 'user', content: text.slice(0, 4000) }] }),
    signal: AbortSignal.timeout(6000),
  });
  if (!res.ok) throw new Error('LLM HTTP ' + res.status);
  const data = await res.json();
  const raw = data.content?.[0]?.text || '';
  const parsed = JSON.parse(raw.slice(raw.indexOf('{'), raw.lastIndexOf('}') + 1));
  if (!(parsed.verdict in RANK)) throw new Error('bad verdict');
  return parsed;
}

async function handleAnalyze(text) {
  const result = analyze(text);
  result.llm = API_KEY ? 'ok' : 'off';
  if (API_KEY && result.verdict !== 'listening') {
    try {
      const opinion = await llmOpinion(text);
      if (RANK[opinion.verdict] > RANK[result.verdict]) {
        result.verdict = opinion.verdict;
        result.signals.push({ code: 'ai', label: 'AI check: ' + String(opinion.reason || '').slice(0, 80) });
      }
    } catch (err) {
      result.llm = 'error'; // keep the rule-based verdict
    }
  }
  return result;
}

function readBody(req, limit = 20000) {
  return new Promise((resolve, reject) => {
    let body = '';
    req.on('data', (c) => { body += c; if (body.length > limit) { reject(new Error('too large')); req.destroy(); } });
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
  if (!file.startsWith(PUBLIC)) { res.writeHead(403); return res.end('Forbidden'); }
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); return res.end('Not found'); }
    res.writeHead(200, { 'content-type': MIME[path.extname(file)] || 'application/octet-stream' });
    res.end(data);
  });
}

const server = http.createServer(async (req, res) => {
  try {
    if (req.method === 'GET' && req.url === '/api/config') return sendJson(res, 200, { llm: Boolean(API_KEY) });
    if (req.method === 'POST' && req.url === '/api/analyze') {
      const { text } = JSON.parse((await readBody(req)) || '{}');
      return sendJson(res, 200, await handleAnalyze(String(text || '')));
    }
    if (req.method === 'GET') return serveStatic(req, res);
    res.writeHead(405); res.end();
  } catch (err) {
    sendJson(res, 400, { error: 'bad request' });
  }
});

if (require.main === module) {
  server.listen(PORT, '0.0.0.0', () => {
    console.log(`Sahayak running on http://localhost:${PORT} (AI check: ${API_KEY ? 'on' : 'off - using offline rules'})`);
  });
}

module.exports = { server };
