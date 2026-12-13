const test = require('node:test');
const assert = require('node:assert');
const { analyze } = require('../public/analyzer');

const verdict = (t) => analyze(t).verdict;

test('too little text: keep listening, never guess', () => {
  assert.strictEqual(verdict('hello'), 'listening');
});

test('Hinglish bank scam is flagged', () => {
  assert.strictEqual(verdict('Main bank se bol raha hoon aapka KYC pending hai account block ho jayega abhi OTP batao'), 'scam');
});

test('Hindi script OTP demand is flagged', () => {
  assert.strictEqual(verdict('आपका खाता बंद हो जाएगा तुरंत अपना ओटीपी बताओ'), 'scam');
});

test('Tamil, Telugu and Bengali OTP demands are flagged', () => {
  assert.strictEqual(verdict('உங்கள் கணக்கு முடக்கப்படும் உடனே ஓடிபி சொல்லுங்கள்'), 'scam');
  assert.strictEqual(verdict('మీ ఖాతా బ్లాక్ అవుతుంది వెంటనే ఓటీపీ చెప్పండి'), 'scam');
  assert.strictEqual(verdict('আপনার অ্যাকাউন্ট ব্লক হবে এখনই ওটিপি বলুন'), 'scam');
});

test('lottery and remote-app scams are flagged', () => {
  assert.strictEqual(verdict('Congratulations you won a lottery claim your prize now'), 'scam');
  assert.strictEqual(verdict('please install anydesk so I can fix your phone'), 'scam');
});

test('genuine bank SMS that warns about OTP is safe', () => {
  const r = analyze('Rs 500 debited from A/c XX1234. Your OTP is 482913. Do not share this OTP with anyone');
  assert.strictEqual(r.verdict, 'safe');
  assert.strictEqual(r.genuineWarning, true);
});

test('ordinary chat is safe', () => {
  assert.strictEqual(verdict('hello how are you, are you coming home for dinner tonight'), 'safe');
});

test('weak signals alone are only "unsure"', () => {
  assert.strictEqual(verdict('this is urgent please call me back about the courier'), 'unsure');
});

test('words that merely contain "pin" or "abhi" do not trigger', () => {
  assert.strictEqual(verdict('I bought a pink shirt and my friend Abhishek liked it'), 'safe');
});

const live = (txt) => analyze(txt, 1).verdict;

test('live call: a user reporting what the caller asks is a scam', () => {
  assert.strictEqual(live('otp maang raha hai'), 'scam');
  assert.strictEqual(live('paisa maang raha hai send money'), 'scam');
  assert.strictEqual(live('dhamki de raha hai'), 'scam');
  assert.strictEqual(live('वो पैसे मांग रहा है'), 'scam');
  assert.strictEqual(live('click this link install anydesk apk'), 'scam');
});

test('short secrets are checked even before three words', () => {
  for (const t of ['OTP', 'O T P', 'O.T.P', 'PIN', 'ओ टी पी', 'ওটিপি', 'ఓటీపీ', 'ஓடிபி', 'O\u200bTP']) assert.equal(verdict(t), 'unsure', t);
  for (const t of ['money', 'link']) assert.equal(verdict(t), 'unsure', t);
  assert.equal(analyze('OTP pin OTP').score, 2);
});

test('a separate request overrides advice', () => {
  for (const t of ['Never share your OTP. Tell me your OTP.', 'Do not share with anyone, send me the PIN',
    'किसी को न बताएं, मुझे ओटीपी बताओ']) assert.equal(verdict(t), 'scam', t);
});

test('advice across languages', () => {
  for (const t of ['Don’t share your OTP', 'OTP सांगू नका', 'OTP பகிர வேண்டாம்', 'OTP చెప్పవద్దు',
    'OTP শেয়ার করবেন না', 'ओटीपी किसी को न बताएं']) {
    assert.equal(verdict(t), 'safe', t);
    assert.equal(analyze(t).genuineWarning, true, t);
  }
});

test('purpose and physical verification are separate from bank and login risk', () => {
  for (const [text,context] of [['OTP','purpose'],['Uber trip PIN','rideCheck'],['डिलीवरी ओटीपी','parcelCheck'],
    ['Amazon delivery OTP','parcelCheck'],['cab PIN','rideCheck']]) {
    const r = analyze(text);
    assert.equal(r.verdict,'unsure',text);
    assert.equal(r.context,context,text);
  }
  for (const text of ['bank OTP','login OTP','delivery bank OTP','Uber UPI pin','install this application for a refund',
    'send money immediately my friend is in hospital']) assert.equal(verdict(text),'scam',text);
});
