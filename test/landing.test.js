const { test } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '../public');

test('public entry points have unique IDs, resolvable paths and working anchors', () => {
  for (const file of ['index.html', 'app.html', 'live.html']) {
    const html = fs.readFileSync(path.join(root, file), 'utf8');
    const ids = Array.from(html.matchAll(/\sid="([^"]+)"/g), (m) => m[1]);
    assert.equal(ids.length, new Set(ids).size, file);
    for (const [, url] of html.matchAll(/(?:href|src)="([^"]+)"/g)) {
      if (url.startsWith('#')) assert.ok(ids.includes(url.slice(1)), url);
      else if (!/^(https?:|tel:|data:)/.test(url)) {
        const local = path.join(root, url.split(/[?#]/)[0]);
        assert.ok(fs.existsSync(local), local);
      }
    }
  }
});

test('the installable app bypasses the promotional page', () => {
  assert.equal(require('../public/manifest.json').start_url, './app.html');
});

test('demo caller, reminder and parcel examples give distinct outcomes', () => {
  const { analyze } = require('../public/analyzer');
  assert.equal(analyze('Tell me your bank OTP right now.').verdict, 'scam');
  assert.equal(analyze('Can you share your delivery OTP?').context, 'parcelCheck');
  assert.equal(analyze('Never share your OTP with anyone.').genuineWarning, true);
  for (const line of [
    'Your bank account will be blocked. Tell me your OTP now.',
    'Install AnyDesk and share your screen.',
    'You won a prize. Send money for the processing fee.',
  ])
    assert.equal(analyze(line).verdict, 'scam');
});
