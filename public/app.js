// Sahayak front-end: listens through the phone mic, sends the text for a scam check, answers by voice.
(() => {
  const $ = (id) => document.getElementById(id);
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const RANK = { idle: 0, listening: 0, safe: 1, unsure: 2, scam: 3 };
  const ICON = { idle: '🎙️', listening: '👂', safe: '✅', unsure: '❓', scam: '🚨' };
  const SAMPLES = [
    ['Fake bank call', 'Main bank se bol raha hoon, aapka KYC pending hai, account block ho jayega, abhi OTP batao'],
    ['Loan-app threat', 'Pay the loan today or we will send your photo viral to all your contacts, recovery agent will come'],
    ['Prize SMS', 'Congratulations you won a lottery of 25 lakh, pay processing fee to claim your prize'],
    ['Real bank SMS', 'Rs 500 debited from A/c XX1234 on 29 Nov. Your OTP is 482913. Do not share this OTP with anyone'],
  ];

  const store = {
    get: (k, d) => { try { return JSON.parse(localStorage.getItem(k)) ?? d; } catch { return d; } },
    set: (k, v) => localStorage.setItem(k, JSON.stringify(v)),
  };

  let lang = store.get('lang', 'hi');
  let rec = null, listening = false, speaking = false;
  let transcript = '', analyzedText = '', level = 'idle';
  let noisyCount = 0, silenceCount = 0, silenceTimer = null, tickTimer = null, spoken = {};
  const L = () => window.LANGS[lang];

  // ---------- UI helpers ----------
  function setCard(state, message, signals = []) {
    $('card').className = 'card ' + state;
    $('icon').textContent = ICON[state] || '🎙️';
    $('message').textContent = message;
    $('signals').innerHTML = signals.map((s) => `<span class="chip">${s.label}</span>`).join('');
  }
  const setStatus = (t) => { $('status').textContent = t || ' '; };

  function renderLangs() {
    $('langs').innerHTML = Object.entries(window.LANGS)
      .map(([k, v]) => `<button data-l="${k}" class="${k === lang ? 'on' : ''}">${v.name}</button>`).join('');
    document.documentElement.lang = lang;
  }

  function renderActions() {
    const fam = store.get('family', null);
    $('callFamily').hidden = !(fam && fam.number);
    $('waFamily').hidden = !(fam && fam.number);
    if (fam && fam.number) {
      const num = fam.number.replace(/\D/g, '');
      const signals = (store.get('lastSignals', []) || []).join(', ');
      $('callFamily').href = 'tel:+' + num;
      $('callFamily').textContent = '📞 Call ' + (fam.name || 'family');
      $('waFamily').href = 'https://wa.me/' + num + '?text=' + encodeURIComponent('⚠️ ' + L().wa + (signals ? ' [' + signals + ']' : ''));
    }
  }

  function renderHistory() {
    const items = store.get('history', []);
    $('history').innerHTML = items.length
      ? items.map((h) => `<li class="h-${h.verdict}"><b>${h.verdict.toUpperCase()}</b> · ${new Date(h.t).toLocaleString()}<br>${h.snippet}</li>`).join('')
      : '<li>No checks yet.</li>';
  }

  function remember(verdict, text, signals) {
    const items = store.get('history', []);
    items.unshift({ t: Date.now(), verdict, snippet: text.slice(0, 90), signals: signals.map((s) => s.label) });
    store.set('history', items.slice(0, 20));
    store.set('lastSignals', signals.map((s) => s.label));
    renderHistory(); renderActions();
  }

  // ---------- Voice out ----------
  function beepAndBuzz() {
    if (navigator.vibrate) navigator.vibrate([300, 150, 300, 150, 600]);
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      [0, 0.35, 0.7].forEach((delay) => {
        const o = ctx.createOscillator(), g = ctx.createGain();
        o.frequency.value = 880; o.connect(g); g.connect(ctx.destination);
        g.gain.setValueAtTime(0.4, ctx.currentTime + delay);
        g.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + delay + 0.25);
        o.start(ctx.currentTime + delay); o.stop(ctx.currentTime + delay + 0.28);
      });
    } catch { /* audio blocked: visual alert still shows */ }
  }

  // The mic is paused while the app talks, otherwise it would hear its own "OTP mat batao" and flag itself.
  function speak(text, done) {
    if (!('speechSynthesis' in window)) { done && done(); return; }
    speechSynthesis.cancel();
    pauseRec();
    speaking = true; setStatus(L().speaking);
    const u = new SpeechSynthesisUtterance(text);
    u.lang = L().sr; u.rate = 0.92;
    const finish = () => {
      if (!speaking) return;
      speaking = false; setStatus(listening ? L().listening : '');
      done && done();
      if (listening) resumeRec();
    };
    u.onend = finish; u.onerror = finish;
    speechSynthesis.speak(u);
  }

  // ---------- Voice in ----------
  function makeRec(continuous) {
    if (!SR) return null;
    const r = new SR();
    r.lang = L().sr; r.continuous = continuous; r.interimResults = true; r.maxAlternatives = 1;
    return r;
  }
  function pauseRec() { try { rec && rec.stop(); } catch { /* already stopped */ } }
  function resumeRec() { try { rec && rec.start(); } catch { /* already running */ } }

  function startListening() {
    if (!SR) {
      setCard('unsure', 'यह ब्राउज़र आवाज़ नहीं सुन सकता। Chrome (Android) खोलें, या नीचे टाइप करें। / Use Chrome on Android, or type below.');
      return;
    }
    transcript = ''; analyzedText = ''; level = 'idle'; noisyCount = 0; silenceCount = 0; spoken = {};
    $('follow').hidden = true; $('quick').hidden = true;
    rec = makeRec(true);
    rec.onresult = onResult;
    rec.onerror = (e) => {
      if (e.error === 'not-allowed' || e.error === 'service-not-allowed') {
        stopListening(); setCard('unsure', 'Microphone permission needed. Allow the mic and try again.');
      } else if (e.error === 'no-speech' || e.error === 'audio-capture') onNoise();
    };
    rec.onend = () => { if (listening && !speaking) resumeRec(); };
    listening = true;
    $('mic').classList.add('on');
    setCard('listening', L().listening);
    setStatus(L().listening);
    $('live').hidden = false; $('live').textContent = '';
    speak(L().greet, () => armSilence());
    tickTimer = setInterval(() => { if (transcript !== analyzedText) runCheck(transcript, false); }, 4000);
  }

  function stopListening() {
    listening = false; speechSynthesis.cancel(); speaking = false;
    pauseRec(); clearTimeout(silenceTimer); clearInterval(tickTimer);
    $('mic').classList.remove('on'); setStatus('');
  }

  function armSilence() {
    clearTimeout(silenceTimer);
    silenceTimer = setTimeout(() => {
      if (!listening || speaking) return armSilence();
      silenceCount++;
      if (silenceCount <= 2) speak(L().silence, armSilence);
      else if (silenceCount === 3) speak(L().faint, showQuick);
    }, 6000);
  }

  function onNoise() {
    noisyCount++;
    if (noisyCount <= 2) speak(L().noisy); else showQuick();
  }

  function showQuick() {
    $('quickHint').textContent = L().noisy;
    $('quick').hidden = false;
  }

  function onResult(e) {
    let interim = '';
    for (let i = e.resultIndex; i < e.results.length; i++) {
      const res = e.results[i], text = res[0].transcript;
      if (!res.isFinal) { interim += text; continue; }
      if (res[0].confidence && res[0].confidence < 0.4 && text.trim().split(/\s+/).length < 3) { onNoise(); continue; }
      if (switchLanguage(text)) continue;
      transcript += ' ' + text; silenceCount = 0;
    }
    $('live').textContent = (transcript + ' ' + interim).trim();
    armSilence();
    if (transcript !== analyzedText) runCheck(transcript, false);
  }

  // "Tamil mein bolo" / "speak English"
  function switchLanguage(text) {
    const t = text.toLowerCase();
    if (!/(bolo|bol|speak|बोलो|बोल|பேசு|మాట్లాడ|বলো|बोला|language|भाषा)/.test(t)) return false;
    for (const [code, words] of Object.entries(window.LANG_WORDS)) {
      if (code !== lang && words.some((w) => t.includes(w))) { setLang(code); return true; }
    }
    return false;
  }

  function setLang(code) {
    lang = code; store.set('lang', code); renderLangs(); renderActions();
    if (rec) rec.lang = L().sr;
    if (level === 'idle' || level === 'listening') setCard('listening', L().listening);
  }

  // ---------- Check + verdict ----------
  async function analyzeOnServer(text) {
    const r = await fetch('/api/analyze', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ text }) });
    if (!r.ok) throw new Error('server');
    return r.json();
  }

  async function runCheck(text, manual) {
    analyzedText = text;
    if (!text.trim()) return;
    setStatus(L().thinking);
    let res;
    try { res = await analyzeOnServer(text); }
    catch { setStatus('Server not reachable. Check your connection.'); return; }
    setStatus(listening ? L().listening : '');
    if (res.llm === 'error') $('aiLine').textContent = 'AI check unavailable right now: using offline rules.';
    applyVerdict(res, text, manual);
  }

  function applyVerdict(res, text, manual) {
    const v = res.verdict;
    if (v === 'listening') { if (manual) setCard('unsure', L().noisy); return; }
    // Only escalate during a live call, so the card never flips from SCAM back to SAFE mid-call.
    if (!manual && RANK[v] < RANK[level]) return;
    const changed = v !== level;
    level = v;
    setCard(v, L()[v], res.signals);
    if (!changed && !manual) return;

    if (v === 'scam') {
      remember(v, text, res.signals);
      beepAndBuzz();
      speak(L().scam, () => askShared());
    } else if (v === 'unsure') {
      remember(v, text, res.signals);
      speak(L().unsure);
    } else if (manual) {
      remember(v, text, res.signals);
      speak(L().safe);
    }
  }

  // ---------- Follow-up: "did you share anything?" ----------
  function askShared() {
    if (spoken.ask) return; spoken.ask = true;
    $('followQ').textContent = L().askShared; $('follow').hidden = false;
    speak(L().askShared, listenYesNo);
  }

  function listenYesNo() {
    const r = makeRec(false);
    if (!r) return;
    const wasListening = listening;
    if (wasListening) { listening = false; pauseRec(); }
    let handled = false;
    r.onresult = (e) => {
      const t = ' ' + e.results[0][0].transcript.toLowerCase() + ' ';
      const yes = L().yes.some((w) => t.includes(w.toLowerCase())), no = L().no.some((w) => t.includes(w.toLowerCase()));
      handled = true;
      if (yes && !no) answerShared(true); else if (no && !yes) answerShared(false);
    };
    r.onend = () => { if (wasListening && !handled) { listening = true; resumeRec(); } };
    r.onerror = () => {};
    try { r.start(); } catch { /* buttons still work */ }
  }

  function answerShared(yes) {
    $('follow').hidden = true; spoken.ask = false;
    renderActions();
    speak(yes ? L().sharedYes : L().sharedNo, () => { if (store.get('family', null)) speak(L().askFamily); });
    $('call1930').classList.toggle('pulse', yes);
    $('waFamily').classList.add('pulse');
  }

  // ---------- Wiring ----------
  $('mic').onclick = () => (listening ? stopListening() : startListening());
  $('langs').onclick = (e) => { const l = e.target.dataset.l; if (l) setLang(l); };
  $('sharedYes').onclick = () => answerShared(true);
  $('sharedNo').onclick = () => answerShared(false);
  $('quick').onclick = (e) => {
    const hint = e.target.dataset.hint;
    if (hint) { $('quick').hidden = true; transcript += ' ' + hint; runCheck(transcript, false); }
  };
  $('check').onclick = () => {
    const text = $('manual').value.trim();
    if (text) { level = 'idle'; runCheck(text, true); }
  };
  $('saveFam').onclick = () => {
    store.set('family', { name: $('famName').value.trim(), number: $('famNum').value.trim() });
    renderActions(); setStatus('Saved ✓');
  };
  $('samples').innerHTML = SAMPLES.map(([n, t], i) => `<button data-i="${i}">${n}</button>`).join('');
  $('samples').onclick = (e) => {
    const i = e.target.dataset.i;
    if (i !== undefined) { $('manual').value = SAMPLES[i][1]; level = 'idle'; runCheck(SAMPLES[i][1], true); }
  };

  const fam = store.get('family', null);
  if (fam) { $('famName').value = fam.name || ''; $('famNum').value = fam.number || ''; }
  fetch('/api/config').then((r) => r.json()).then((c) => {
    $('aiLine').textContent = c.llm ? 'AI check: on' : 'AI key not set: using offline rules (works without internet AI).';
  }).catch(() => {});
  renderLangs(); renderHistory(); renderActions(); setCard('idle', L().idle);
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
})();
