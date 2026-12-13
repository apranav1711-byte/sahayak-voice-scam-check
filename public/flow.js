// Wispr Notetaker copies a snapshot as "Speaker: text" lines.
(function () {
  const analyzer = typeof module === 'undefined' ? window.SahayakAnalyzer : require('./analyzer');
  const requests = [
    'أرسل لي رمز التحقق',
    'اعطني رمز التحقق',
    'أعطني رمز التحقق',
    '把验证码发给我',
    '告诉我验证码',
    '請告訴我驗證碼',
    'pošlete mi ověřovací kód',
    'send mig bekræftelseskoden',
    'stuur mij de verificatiecode',
    'stuur me de verificatiecode',
    'envoyez-moi le code de vérification',
    'donnez-moi votre code de vérification',
    'senden sie mir den bestätigungscode',
    'mi invii il codice di verifica',
    'mandami il codice di verifica',
    '認証コードを教えて',
    '인증번호를 알려주세요',
    'proszę podać kod weryfikacyjny',
    'envie-me o código de verificação',
    'me envie o código de verificação',
    'пришлите мне код подтверждения',
    'envíame el código de verificación',
    'dígame el código de verificación',
    'skicka verifieringskoden till mig',
    'bana doğrulama kodunu gönder',
    'مجھے تصدیقی کوڈ بھیجیں',
    'مجھے او ٹی پی بھیجیں',
    'আমাকে ওটিপি পাঠান',
    'मला ओटीपी सांगा',
    'मुझे ओटीपी भेजिए',
    'send me your verification code',
  ];
  function assess(raw) {
    const groups = [];
    let speaker = '',
      excluded = false,
      skipped = false;
    for (let line of raw.split(/\r?\n/)) {
      const match = line.match(/^\s*(?:\[\d[\d: .]*\]\s*)?([^:：\n]{1,60})[:：]\s*(.*)$/u);
      if (match) {
        speaker = match[1].trim();
        excluded = /^you(?:\s*\([^)]*\))?$/i.test(speaker);
        line = match[2];
      }
      if (excluded) {
        skipped = true;
        continue;
      }
      if (!line.trim()) continue;
      const prev = groups[groups.length - 1];
      if (prev && prev.speaker === speaker && prev.text.length + line.length < 350) prev.text += ' ' + line;
      else groups.push({ speaker, text: line });
    }
    let best = null;
    for (const group of groups) {
      for (let i = 0; i < group.text.length; i += 420) {
        const phrase = analyzer
          .normalize(group.text.slice(i, i + 500))
          .replace(/\bo[. -]*t[. -]*p\b|ओ[. ]*टी[. ]*पी/gi, 'otp')
          .replace(/\bs[. ]*b[. ]*i\b|एस\s*बी\s*आई/gi, 'SBI bank');
        const r = analyzer.analyze(phrase);
        if (
          r.verdict !== 'scam' &&
          !r.genuineWarning &&
          requests.some((q) => phrase.split(/[.!?।。;\n]/u).some((s) => s.trim().startsWith(q)))
        ) {
          r.score = 5;
          r.verdict = 'scam';
          r.signals = [{ code: 'sensitive', label: 'Request for a verification code' }];
        }
        if (!best || r.score > best.score) best = r;
        if (r.verdict === 'scam') return { result: r, skipped };
      }
    }
    return { result: best, skipped };
  }
  if (typeof module !== 'undefined') module.exports = assess;
  else window.assessFlow = assess;
})();
