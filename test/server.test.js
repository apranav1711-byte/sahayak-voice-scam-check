const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');

const localFetch = global.fetch;
const serverPath = require.resolve('../server');
const servers = [];
const fs = require('node:fs');
const temp = fs.mkdtempSync(join(require('node:os').tmpdir(), 'sahayak-test-'));
process.env.REPORT_DIR = temp;
const originalKey = process.env.ANTHROPIC_API_KEY;
let base;
async function start(key) {
  process.env.ANTHROPIC_API_KEY = key;
  delete require.cache[serverPath];
  const { server } = require(serverPath);
  servers.push(server);
  await new Promise((resolve) => server.listen(0, '127.0.0.1', resolve));
  return 'http://127.0.0.1:' + server.address().port;
}
before(async () => {
  base = await start('');
});
after(() => {
  for (const server of servers) server.close();
  for (const name of ['pending.txt', 'approved.json']) {
    const file = join(temp, name);
    if (fs.existsSync(file)) fs.unlinkSync(file);
  }
  fs.rmdirSync(temp);
  if (originalKey == null) delete process.env.ANTHROPIC_API_KEY;
  else process.env.ANTHROPIC_API_KEY = originalKey;
});
const post = (url, text) =>
  localFetch(url + '/api/analyze', { method: 'POST', body: JSON.stringify({ text }) });

test('static site, locale data and APK are served with the right types', async () => {
  for (const [path, mime] of [
    ['/', 'text/html'],
    ['/app.html', 'text/html'],
    ['/orb.js', 'text/javascript'],
    ['/sample.mp3', 'audio/mpeg'],
    ['/fonts/dm.woff2', 'font/woff2'],
    ['/locales/ui.json', 'application/json'],
    ['/sahayak.apk', 'application/vnd.android.package-archive'],
  ]) {
    const r = await localFetch(base + path);
    assert.equal(r.status, 200);
    assert.equal(r.headers.get('content-type').split(';')[0], mime);
    assert.ok((await r.arrayBuffer()).byteLength > 0);
  }
});

test('all six language packs have the same nonempty fields', () => {
  const strings = JSON.parse(readFileSync(join(__dirname, '../public/locales/ui.json'), 'utf8'));
  assert.equal(Object.keys(strings).length, 6);
  for (const pack of Object.values(strings)) {
    assert.deepEqual(Object.keys(pack), Object.keys(strings.en));
    assert.ok(Object.values(pack).every((s) => s.trim().length));
  }
});

test('no-key API evaluates a short Indic request offline', async () => {
  const config = await localFetch(base + '/api/config');
  assert.deepEqual(await config.json(), { llm: false });
  const r = await (await post(base, 'ओटीपी')).json();
  assert.equal(r.llm, 'off');
  assert.equal(r.verdict, 'unsure');
});

test('invalid and oversized input are rejected', async () => {
  assert.equal((await post(base, {})).status, 400);
  assert.equal((await post(base, 'a'.repeat(21000))).status, 413);
  assert.equal((await localFetch(base + '/api/analyze', { method: 'POST', body: 'bad json' })).status, 400);
});

test('mock AI can only increase caution and failures preserve the offline verdict', async () => {
  const url = await start('mock');
  const replies = ['scam', 'safe', 'other', 'fail'];
  global.fetch = async () => {
    const verdict = replies.shift();
    if (verdict === 'fail') throw new Error('offline');
    return Response.json({ content: [{ text: JSON.stringify({ verdict, reason: 'test' }) }] });
  };
  try {
    const analyze = async (text) => (await post(url, text)).json();
    assert.equal((await analyze('OTP')).llm, 'off');
    assert.equal((await analyze('how are you')).verdict, 'scam');
    assert.equal((await analyze('tell me your OTP')).verdict, 'scam');
    assert.equal((await analyze('link')).llm, 'error');
    const result = await analyze('call me urgently');
    assert.equal(result.llm, 'error');
    assert.equal(result.verdict, 'unsure');
  } finally {
    global.fetch = localFetch;
  }
});

test('reports are deduplicated, reviewed separately and never publish raw phone numbers', async () => {
  const submit = (key) =>
    localFetch(base + '/api/reports', {
      method: 'POST',
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ key }),
    });
  const list = async () => (await localFetch(base + '/api/reputation')).json();
  const hash = 'a'.repeat(64);
  assert.equal((await submit('1234567890')).status, 400);
  assert.equal((await submit(hash)).status, 202);
  assert.equal((await submit(hash)).status, 202);
  assert.equal(fs.readFileSync(join(temp, 'pending.txt'), 'utf8'), hash + '\n');
  assert.deepEqual(await list(), []);
  const review = (action) =>
    require('node:child_process').execFileSync(
      process.execPath,
      [require.resolve('../moderate.js'), action, hash],
      { env: { ...process.env, REPORT_DIR: temp } },
    );
  review('approve');
  assert.deepEqual(await list(), [hash]);
  review('remove');
  assert.deepEqual(await list(), []);
  await submit(hash);
  review('dismiss');
  assert.equal(fs.readFileSync(join(temp, 'pending.txt'), 'utf8'), '');
  fs.writeFileSync(join(temp, 'approved.json'), JSON.stringify([hash, '1234']));
  assert.deepEqual(await list(), [hash]);
});

test('download supports a lightweight header check and conditional requests', async () => {
  const url = base + '/sahayak.apk';
  const head = await localFetch(url, { method: 'HEAD' });
  assert.equal(head.status, 200);
  assert.equal(
    Number(head.headers.get('content-length')),
    fs.statSync(join(__dirname, '../public/sahayak.apk')).size,
  );
  assert.equal((await head.arrayBuffer()).byteLength, 0);
  const cached = await localFetch(url, { headers: { 'If-None-Match': head.headers.get('etag') } });
  assert.equal(cached.status, 304);
});

test('compressed web assets decode to the original files', async () => {
  const r = await localFetch(base + '/landing.js', { headers: { 'Accept-Encoding': 'gzip' } });
  assert.equal(r.headers.get('content-encoding'), 'gzip');
  assert.equal(
    await r.text(),
    fs.readFileSync(join(__dirname, '../public/landing.js'), 'utf8').replace(/^\uFEFF/, ''),
  );
});
