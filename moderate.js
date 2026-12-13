// Run locally with "node moderate.js list|approve|dismiss|remove [digest]".
// Only a human reviewer can promote a pending entry. No public admin route.
const fs = require('node:fs');
const path = require('node:path');
const dir = process.env.REPORT_DIR || path.join(__dirname, 'data');
const pending = path.join(dir, 'pending.txt');
const published = path.join(dir, 'approved.json');
const valid = /^[0-9a-f]{64}$/;
const [action, key] = process.argv.slice(2);
const queue = new Set(
  fs.existsSync(pending)
    ? fs
        .readFileSync(pending, 'utf8')
        .trim()
        .split(/\s+/)
        .filter((k) => valid.test(k))
    : [],
);
const approved = new Set(fs.existsSync(published) ? JSON.parse(fs.readFileSync(published, 'utf8')) : []);
if (action === 'list') {
  console.log({ pending: [...queue], approved: [...approved] });
} else {
  if (!valid.test(key) || !['approve', 'remove', 'dismiss'].includes(action))
    throw Error('Expected approve, remove or dismiss and a SHA-256 digest');
  if (action !== 'remove' && !queue.has(key)) throw Error('No pending report');
  if (action === 'approve') approved.add(key);
  if (action === 'remove') approved.delete(key);
  if (approved.size > 10000) throw Error('Approved list is full');
  queue.delete(key);
  fs.mkdirSync(dir, { recursive: true, mode: 0o700 });
  function save(file, text) {
    fs.writeFileSync(file + '.tmp', text, { mode: 0o600 });
    fs.renameSync(file + '.tmp', file);
  }
  save(published, JSON.stringify([...approved]));
  save(pending, [...queue].map((k) => k + '\n').join(''));
}
