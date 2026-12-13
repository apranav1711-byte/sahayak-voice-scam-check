const test = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { analyze } = require('../public/analyzer');
const assess = require('../public/flow');

const file = join(__dirname, '../android/app/src/test/resources/phrases.tsv');
const rows = readFileSync(file, 'utf8').trim().split(/\r?\n/);
for (const [name, check] of [['browser', analyze], ['meeting', text => assess(text).result]]) {
  test(name + ' matches the shared Android phrase set', () => {
    for (const row of rows) {
      const [expected, text] = row.split('\t');
      assert.equal(check(text).verdict, expected, text);
    }
  });
}
