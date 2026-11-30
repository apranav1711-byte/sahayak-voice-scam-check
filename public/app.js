// Sahayak web app. The scam check runs in the browser (analyzer.js), so it works on a static site with no server.
// If the Docker server has an AI key, /api/analyze is asked for a second opinion that can only raise caution.
(() => {
  const $ = (s) => document.querySelector(s);
  const A = window.SahayakAnalyzer;
  const LANGS = window.LANGS;
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const RANK = { listening: 0, safe: 1, unsure: 2, scam: 3 };
  const ICON = { scam: '🚨', unsure: '❓', safe: '✅' };
  const SHORT = { sensitive: 'OTP / PIN', remote: 'Remote app', prize: 'Prize', digitalArrest: 'Digital arrest', money: 'Money', demand: 'Money ask',
    reported: 'Threat', kyc: 'KYC', threat: 'Threat', loan: 'Loan app', link: 'Link', impersonation: 'Fake officer', urgency: 'Urgency', ai: 'AI check' };

  const store = {
    get: (k, d) => { try { return JSON.parse(localStorage.getItem(k)) ?? d; } catch { return d; } },
    set: (k, v) => localStorage.setItem(k, JSON.stringify(v)),
  };
  let lang = store.get('lang', 'hi');
  let serverAI = false;
  const L = () => LANGS[lang];
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const nowLabel = () => new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  // ---------------------------------------------------------------- navigation
  function show(view) {
    document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === view));
    document.querySelectorAll('.nav button').forEach((b) => b.classList.toggle('on', b.dataset.v === view));
    if (view === 'chat') { $('#thread').scrollTop = $('#thread').scrollHeight; }
  }
  document.querySelectorAll('.nav button').forEach((b) => (b.onclick = () => show(b.dataset.v)));
  $('#back').onclick = () => show('home');
  $('#back2').onclick = () => show('home');
  $('#tCheck').onclick = () => { show('chat'); $('#q').focus(); };
  $('#tTalk').onclick = () => { show('chat'); startVoice(); };

  // ---------------------------------------------------------------- language
  $('#lang').innerHTML = Object.entries(LANGS).map(([k, v]) => `<option value="${k}">${v.name}</option>`).join('');
  $('#lang').value = lang;
  $('#lang').onchange = (e) => { lang = e.target.value; store.set('lang', lang); };

  // ---------------------------------------------------------------- history (home screen)
  function renderRecent() {
    const items = store.get('hist2', []).slice(0, 5);
    $('#recent').innerHTML = items.length
      ? items.map((h) => `<li><span class="ic">${ICON[h.verdict] || '•'}</span><span class="tx">${esc(h.text)}</span><span class="tm">${esc(h.time)}</span></li>`).join('')
      : '<li class="empty">No checks yet. Tap “Talk to Sahayak”.</li>';
  }
  $('#clearHist').onclick = () => { store.set('hist2', []); renderRecent(); };

  // ---------------------------------------------------------------- chat
  const thread = $('#thread');
  function add(html, cls) {
    const d = document.createElement('div');
    d.className = cls; d.innerHTML = html;
    thread.appendChild(d); thread.scrollTop = thread.scrollHeight;
    return d;
  }
  function resetChat() {
    thread.innerHTML = '<div class="chip">Today</div>';
    add(`<div class="botname"><i>🛡</i>Sahayak</div><div class="bubble">Tell me what the caller said, or tap what they asked for. I will answer in ${esc(L().name)}.</div>`, 'bot');
  }
  $('#clearChat').onclick = resetChat;

  const family = () => store.get('family', { name: '', number: '' });
  function waLink(signals) {
    let n = (family().number || '').replace(/\D/g, '');
    if (n.length === 10) n = '91' + n;
    if (!n) return '';
    const msg = '⚠️ ' + L().wa + (signals.length ? ' [' + signals.join(', ') + ']' : '');
    return `https://wa.me/${n}?text=${encodeURIComponent(msg)}`;
  }

  function bars(r) {
    const items = r.signals.filter((s) => s.code !== 'ai').slice(0, 6).map((s) => ({ lab: SHORT[s.code] || s.code, val: (A.CATEGORIES[s.code] || { weight: 1 }).weight }));
    if (!items.length) return '';
    const row = items.map((i) => `<div class="vb"><span class="val">+${i.val}</span><div class="bar" style="height:${(i.val / 5) * 100}%"></div><span class="lab">${esc(i.lab)}</span></div>`).join('');
    return `<div class="card"><div class="cap">Scam score <i>(5 or more = scam)</i></div><div class="scorebig">${r.score}</div><div class="vbars">${row}</div></div>`;
  }

  function speak(text) {
    if (!('speechSynthesis' in window)) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = L().sr; u.rate = 0.92;
    speechSynthesis.speak(u);
  }

  async function analyze(text) {
    const r = A.analyze(text, 1);
    if (serverAI && r.verdict !== 'listening') {
      try {
        const res = await fetch('api/analyze', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ text }) });
        const s = await res.json();
        if (RANK[s.verdict] > RANK[r.verdict]) { r.verdict = s.verdict; r.signals = s.signals; }
      } catch { /* keep the offline result */ }
    }
    return r;
  }

  async function check(text, label) {
    text = (text || '').trim();
    if (!text) return;
    add(esc(label || text), 'me');
    add(nowLabel(), 'metime');
    const r = await analyze(text);
    if (r.verdict === 'listening') { add('<div class="botname"><i>🛡</i>Sahayak</div><div class="bubble">Tell me a little more.</div>', 'bot'); return; }

    const v = r.verdict, msg = L()[v];
    const wa = waLink(r.signals.map((s) => s.label));
    const chips = r.signals.map((s) => `<span>${esc(s.label)}</span>`).join('');
    let html = `<div class="botname"><i>🛡</i>Sahayak</div>
      <div class="verdict ${v}"><div class="vt">${ICON[v]} ${esc(msg)}</div>${chips ? `<div class="sig">${chips}</div>` : ''}</div>
      ${bars(r)}`;
    if (v === 'scam') {
      html += `<div class="followq"><p>${esc(L().askShared)}</p><div class="row"><button class="btn red" data-a="yes">${esc(L().yes[0])}</button><button class="btn green" data-a="no">${esc(L().no[0])}</button></div></div>`;
    }
    html += `<div class="row"><a class="btn red" href="tel:1930">📞 Report on 1930</a>${wa ? `<a class="btn green" href="${wa}" target="_blank" rel="noopener">💬 ${esc(family().name || 'Family')}</a>` : ''}</div>`;
    const d = add(html, 'bot');
    d.querySelectorAll('[data-a]').forEach((b) => (b.onclick = () => {
      const yes = b.dataset.a === 'yes';
      d.querySelector('.followq').remove();
      const reply = yes ? L().sharedYes : L().sharedNo;
      add(`<div class="botname"><i>🛡</i>Sahayak</div><div class="bubble">${esc(reply)}</div>`, 'bot');
      speak(reply);
    }));
    speak(msg);

    const hist = store.get('hist2', []);
    hist.unshift({ verdict: v, text, time: nowLabel() });
    store.set('hist2', hist.slice(0, 20));
    renderRecent();
  }

  $('#form').onsubmit = (e) => { e.preventDefault(); const t = $('#q').value; $('#q').value = ''; check(t); };
  document.querySelectorAll('#quick button').forEach((b) => (b.onclick = () => check(b.dataset.p, b.textContent.trim())));

  // ---------------------------------------------------------------- voice input
  let rec = null;
  function startVoice() {
    if (!SR) { add('<div class="bubble">Voice input needs Chrome or Edge. You can type or tap a button instead.</div>', 'bot'); return; }
    if (rec) { rec.stop(); return; }
    rec = new SR();
    rec.lang = L().sr; rec.interimResults = true; rec.maxAlternatives = 1;
    $('#mic').classList.add('on');
    rec.onresult = (e) => {
      const t = Array.from(e.results).map((x) => x[0].transcript).join(' ');
      $('#q').value = t;
      if (e.results[e.results.length - 1].isFinal) { $('#q').value = ''; check(t); }
    };
    rec.onerror = (e) => {
      if (e.error === 'not-allowed') add('<div class="bubble">Allow the microphone in your browser, or type instead.</div>', 'bot');
    };
    rec.onend = () => { $('#mic').classList.remove('on'); rec = null; };
    try { rec.start(); } catch { rec = null; }
  }
  $('#mic').onclick = startVoice;

  // ---------------------------------------------------------------- facts: charts + family contact
  function vbars(el, items) {
    const max = Math.max(...items.map((i) => i.val));
    el.innerHTML = items.map((i) =>
      `<div class="vb"><span class="val">${i.val.toLocaleString('en-IN')}</span><div class="bar" style="height:${Math.max(8, (i.val / max) * 100)}%"></div><span class="lab">${esc(i.lab)}</span></div>`).join('');
  }
  // MHA / I4C figures for 2024 (see README for sources). Amounts in ₹ crore.
  vbars($('#typeBars'), [{ lab: 'Stock trading', val: 4636 }, { lab: 'Investment', val: 3216 }, { lab: 'Digital arrest', val: 1935 }]);
  vbars($('#yearBars'), [{ lab: '2023', val: 7465 }, { lab: '2024', val: 22845 }]);

  const f = family();
  $('#famName').value = f.name || ''; $('#famNum').value = f.number || '';
  $('#saveFam').onclick = () => { store.set('family', { name: $('#famName').value.trim(), number: $('#famNum').value.trim() }); $('#saveFam').textContent = 'Saved ✓'; setTimeout(() => ($('#saveFam').textContent = 'Save'), 1500); };

  // ---------------------------------------------------------------- start
  fetch('api/config').then((r) => (r.ok ? r.json() : {})).then((c) => { serverAI = Boolean(c.llm); }).catch(() => {});
  renderRecent(); resetChat();
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
})();
