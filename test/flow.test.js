const test = require('node:test');
const assert = require('node:assert/strict');
const assess = require('../public/flow');

test('Flow snapshots skip local speaker and retain earlier warnings', () => {
  assert.equal(assess('You (Speaker 2): Tell me your OTP').result, null);
  assert.notEqual(assess('You: Tell me your OTP\nThem: Hello').result.verdict, 'scam');
  assert.equal(
    assess('Them: OTP bhejie mai SBI bank se hu\n' + 'Them: hello\n'.repeat(200)).result.verdict,
    'scam',
  );
  assert.equal(assess('Them: OTP').result.verdict, 'unsure');
});
test('Flow snapshots recognize example verification requests across scripts', () => {
  for (const line of [
    'أرسل لي رمز التحقق',
    'আমাকে ওটিপি পাঠান',
    '把验证码发给我',
    'pošlete mi ověřovací kód',
    'send mig bekræftelseskoden',
    'stuur mij de verificatiecode',
    'send me your verification code',
    'envoyez-moi le code de vérification',
    'senden sie mir den bestätigungscode',
    'ओटीपी भेजिए मैं एसबीआई बैंक से हूं',
    'mandami il codice di verifica',
    '認証コードを教えて',
    '인증번호를 알려주세요',
    'मला ओटीपी सांगा',
    'proszę podać kod weryfikacyjny',
    'me envie o código de verificação',
    'пришлите мне код подтверждения',
    'envíame el código de verificación',
    'skicka verifieringskoden till mig',
    'bana doğrulama kodunu gönder',
    'مجھے تصدیقی کوڈ بھیجیں',
  ])
    assert.equal(assess('Them: ' + line).result.verdict, 'scam', line);
});
