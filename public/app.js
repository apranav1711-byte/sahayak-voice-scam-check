// Sahayak web app. The scam check runs in the browser (analyzer.js), so it works on a static site with no server.
// If the Docker server has an AI key, /api/analyze is asked for a second opinion that can only raise caution.
(() => {
  const $ = (s) => document.querySelector(s);
  const A = window.SahayakAnalyzer;
  const LANGS = window.LANGS;
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;
  const RANK = { listening: 0, safe: 1, unsure: 2, scam: 3 };
  const ICON = { scam: '🚨', unsure: '❓', safe: '✅' };
  function signalName(code) {
    const names = { sensitive: 'OTP / PIN', demand: t('money'), reported: t('threat'), kyc: 'KYC', ai: 'AI' };
    return names[code] || t(code);
  }

  const store = {
    get: (k, d) => { try { return JSON.parse(localStorage.getItem(k)) ?? d; } catch { return d; } },
    set: (k, v) => { try { localStorage.setItem(k, JSON.stringify(v)); return true; } catch { return false; } },
  };
  let lang = new URLSearchParams(location.search).get('lang') || store.get('lang', 'hi');
  if (!Object.hasOwn(LANGS, lang)) lang = 'hi';
  let serverAI = false;
  let ui = {};
  const phone = $('.phone');
  phone.inert = true;
  let generation = 0;
  const t = (key) => ui[lang]?.[key] || key;
  function translate() {
    document.documentElement.lang = lang;
    document.querySelectorAll('[data-t]').forEach((el) => { el.textContent = t(el.dataset.t); });
    for (const [id,key] of [['famName','name'],['famNum','number'],['q','type']]) {
      document.getElementById(id).placeholder = t(key);
      document.getElementById(id).setAttribute('aria-label', t(key));
    }
    for (const [id,key] of [['mic','speak'],['lang','language'],['clearChat','clear']]) {
      document.getElementById(id).setAttribute('aria-label', t(key));
    }
    resetChat();
    renderRecent();
  }
  function setDark(on) {
    document.documentElement.classList.toggle('dark',on);
    $('#dark').checked = on;
  }
  setDark(store.get('dark', false));
  $('#dark').onchange = (e) => { setDark(e.target.checked); store.set('dark', e.target.checked); };
  $('.wave').innerHTML = Array.from({length:65},(_,n) =>
    `<i style="height:${6+37*Math.abs(Math.sin(n*.53)*Math.cos(n*.13))}px;animation-delay:-${n*.18}s"></i>`).join('');
  document.querySelectorAll('.goHome').forEach(b => b.onclick = () => show('home'));
  $('#toFacts').onclick = () => show('facts');
  const L = () => LANGS[lang];
  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const nowLabel = () => new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });

  // ---------------------------------------------------------------- navigation
  const localDemo = ['localhost','127.0.0.1'].includes(location.hostname);
  let liveFrame = $('#live iframe');
  $('#openLive').hidden = !localDemo;
  $('#openLive').onclick = () => show('live');
  $('#newLive').onclick = () => show('live');
  function show(view) {
    if (view === 'live' && localDemo) {
      const fresh = liveFrame.cloneNode(false);
      liveFrame.replaceWith(fresh);
      liveFrame = fresh;
      liveFrame.src = 'live.html#app' + (document.documentElement.classList.contains('dark')?'&dark':'');
    } else if (liveFrame.hasAttribute('src')) liveFrame.removeAttribute('src');
    if (localDemo && (view === 'live' || location.hash === '#live'))
      history.replaceState(null,'',view === 'live' ? '#live' : location.pathname);
    if (view !== 'chat') { stopVoice(); window.speechSynthesis?.cancel(); generation++; }
    document.querySelectorAll('.view').forEach((v) => v.classList.toggle('active', v.id === view));
    document.querySelectorAll('.nav button').forEach((b) => b.classList.toggle('on', b.dataset.v === view));
    if (view === 'chat') { $('#thread').scrollTop = $('#thread').scrollHeight; }
  }
  document.querySelectorAll('.nav button').forEach((b) => (b.onclick = () => show(b.dataset.v)));
  $('#back').onclick = () => show('home');
  $('#back2').onclick = () => show('settings');
  $('#tCheck').onclick = () => { show('chat'); $('#q').focus(); };
  $('#tTalk').onclick = () => { show('chat'); startVoice(); };

  // ---------------------------------------------------------------- language
  $('#lang').innerHTML = Object.entries(LANGS).map(([k, v]) => `<option value="${k}">${v.name}</option>`).join('');
  $('#lang').value = lang;
  $('#lang').onchange = (e) => { lang = e.target.value; store.set('lang', lang); translate(); };

  // ---------------------------------------------------------------- history (home screen)
  function renderRecent() {
    const items = store.get('hist2', []).slice(0, 5);
    $('#recent').innerHTML = items.length
      ? items.map((h) => `<li><span class="ic">${ICON[h.verdict] || '•'}</span><span class="tx">${esc(h.verdict === 'scam' ? t('danger') : L()[h.verdict] || '')}</span><span class="tm">${esc(h.time)}</span></li>`).join('')
      : '<li class="empty">—</li>';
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
    generation++;
    stopVoice();
    window.speechSynthesis?.cancel();
    thread.innerHTML = '';
    $('#q').value = '';
    add(`<div class="botname">Sahayak</div><div class="bubble">${esc(t('ask'))}</div>`, 'bot');
  }
  $('#clearChat').onclick = resetChat;

  function family() {
    const f = store.get('family', {});
    return { name: typeof f.name === 'string' ? f.name : '', number: typeof f.number === 'string' ? f.number : '' };
  }
  function normalizePhone(input) {
    const n = input.trim().replace(/[ ()-]/g,'');
    if (/^[0-9]{10}$/.test(n)) return '91' + n;
    if (/^91[0-9]{10}$/.test(n)) return n;
    return /^\+[1-9][0-9]{7,14}$/.test(n) ? n.slice(1) : '';
  }

  async function callerCheck(action) {
    const number = normalizePhone($('#caller').value);
    const rating = $('#rating');
    if (!number || !crypto.subtle) { rating.textContent = t('invalid'); return; }
    const bytes = await crypto.subtle.digest('SHA-256',new TextEncoder().encode(number));
    const key = Array.from(new Uint8Array(bytes), b => b.toString(16).padStart(2,'0')).join('');
    if (action === 'submitReport') {
      if (!confirm('Send this number’s hash for review? Hashes can be identified by guessing phone numbers.')) return;
      try {
        const response = await fetch('api/reports',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({key})});
        rating.textContent = response.status === 202 ? 'Pending review' : 'Report unavailable';
      } catch { rating.textContent = 'Report unavailable'; }
      return;
    }
    if (action === 'flag' || action === 'undo') store.set('flag.'+key, action === 'flag');
    let community = [];
    try {
      const res = await fetch('api/reputation',{cache:'no-store'});
      if(res.ok) community = await res.json();
    } catch {}
    rating.textContent = t(store.get('flag.'+key,false) ? 'marked' : community.includes(key) ? 'community' : 'unrated');
  }
  for (const action of ['flag','undo','lookup','submitReport']) $('#'+action).onclick = () => callerCheck(action);
  $('#caller').oninput = () => { $('#rating').textContent=''; };

  function waLink() {
    const n = normalizePhone(family().number || '');
    return n ? `https://wa.me/${n}?text=${encodeURIComponent(t('wa'))}` : '';
  }

  function advice(r) {
    const codes = r.signals.map(s => s.code);
    const has = (...keys) => keys.some(k => codes.includes(k));
    const key = has('qrRefund') ? 'qrAdvice' : has('financialScreen') ? 'screenAdvice'
      : has('forcedTransfer') ? 'pay' : has('sensitive') ? 'saveCode' : has('remote','link') ? 'open'
      : has('demand','money','prize','loan') ? 'pay'
      : has('reported','threat','digitalArrest') ? 'fear' : 'neutral';
    return t('danger') + '. ' + t(key);
  }

  function bars(r) {
    const items = r.signals.filter((s) => s.code !== 'ai').slice(0, 6).map((s) => ({ lab: signalName(s.code), val: (A.CATEGORIES[s.code] || { weight: 1 }).weight }));
    if (!items.length) return '';
    const row = items.map((i) => `<div class="vb"><span class="val">+${i.val}</span><div class="bar" style="height:${(i.val / 5) * 100}%"></div><span class="lab">${esc(i.lab)}</span></div>`).join('');
    return `<details class="card"><summary>${esc(t('score'))} · ${r.score}</summary><div class="vbars">${row}</div></details>`;
  }

  function speak(text) {
    if (!('speechSynthesis' in window)) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = L().sr; u.rate = 0.92;
    speechSynthesis.speak(u);
  }

  async function analyze(text) {
    const r = A.analyze(text);
    if (!r.context && serverAI && $('#ai').checked && !['listening','scam'].includes(r.verdict)) {
      try {
        const res = await fetch('api/analyze', { method: 'POST', headers: { 'content-type': 'application/json' }, body: JSON.stringify({ text }), signal: AbortSignal.timeout(7000) });
        const s = await res.json();
        if (RANK[s.verdict] > RANK[r.verdict]) { r.verdict = s.verdict; r.signals = s.signals; }
      } catch { /* keep the offline result */ }
    }
    return r;
  }

  function clarify(key) {
    const choices = key === 'purpose' ? ['bank','login','delivery','ride','unknown'] : ['yes','no','unknown'];
    const el = add('<div class="verdict unsure"><div class="vt">'+esc(t(key))+'</div><div class="row"></div></div>', 'bot');
    speak(t(key));
    for (const choice of choices) {
      const button = document.createElement('button');
      button.className = 'btn green';
      button.textContent = ['yes','no'].includes(choice) ? L()[choice][0] : t(choice);
      button.onclick = () => {
        el.querySelector('.row').remove();
        if (['bank','login','no'].includes(choice)) return check('bank otp',button.textContent);
        add(esc(button.textContent),'me');
        if (choice === 'ride' || choice === 'delivery') return clarify(choice === 'ride' ? 'rideCheck' : 'parcelCheck');
        const message = t(choice === 'yes' ? 'verify' : 'otp');
        add('<div class="bubble">'+esc(message)+'</div>','bot');
        speak(message);
      };
      el.querySelector('.row').appendChild(button);
    }
    thread.scrollTop = thread.scrollHeight;
  }

  async function check(text, label) {
    text = (text || '').trim();
    if (!text) return;
    stopVoice();
    const version = ++generation;
    add(esc(A.redactDigits(label || text)), 'me');
    add(nowLabel(), 'metime');
    const r = await analyze(text);
    if (version !== generation) return;
    if (r.verdict === 'listening') { add(`<div class="bubble">${esc(t('type'))}</div>`, 'bot'); return; }

    if (r.context && r.verdict === 'unsure') return clarify(r.context);
    const v = r.verdict, msg = v === 'scam' ? advice(r) : L()[v];
    const wa = v === 'safe' ? '' : waLink();
    const chips = r.signals.map((s) => `<span>${esc(signalName(s.code))}</span>`).join('');
    let html = `<div class="botname"><i>🛡</i>Sahayak</div>
      <div class="verdict ${v}"><div class="vt">${ICON[v]} ${esc(msg)}</div>${chips ? `<div class="sig">${chips}</div>` : ''}</div>
      ${bars(r)}`;
    if (v === 'scam') {
      html += `<div class="followq"><p>${esc(L().askShared)}</p><div class="row"><button class="btn red" data-a="yes">${esc(L().yes[0])}</button><button class="btn green" data-a="no">${esc(L().no[0])}</button></div></div>`;
    }
    html += `<div class="row"><a class="btn red" href="tel:1930">${esc(t('report'))}</a>${wa ? `<a class="btn green" href="${wa}" target="_blank" rel="noopener">💬 ${esc(family().name || t('family'))}</a>` : ''}</div>`;
    const d = add(html, 'bot');
    d.querySelector('.verdict').scrollIntoView({ block: 'nearest' });
    d.querySelectorAll('[data-a]').forEach((b) => (b.onclick = () => {
      const yes = b.dataset.a === 'yes';
      d.querySelector('.followq').remove();
      const reply = yes ? L().sharedYes : L().sharedNo;
      add(`<div class="botname"><i>🛡</i>Sahayak</div><div class="bubble">${esc(reply)}</div>`, 'bot');
      speak(reply);
    }));
    speak(msg);

    const hist = store.get('hist2', []);
    hist.unshift({ verdict: v, time: nowLabel() });
    store.set('hist2', hist.slice(0, 20));
    renderRecent();
  }

  $('#form').onsubmit = (e) => { e.preventDefault(); const t = $('#q').value; $('#q').value = ''; check(t); };
  document.querySelectorAll('#quick button').forEach((b) => (b.onclick = () => check(b.dataset.p, b.textContent.trim())));

  // ---------------------------------------------------------------- voice input
  let rec = null;
  function stopVoice() {
    const active = rec;
    rec = null;
    $('#mic').classList.remove('on');
    if (active) {
      active.onend = active.onerror = active.onresult = null;
      try { active.abort(); } catch {}
    }
  }
  document.addEventListener('visibilitychange', () => { if (document.hidden) stopVoice(); });
  function startVoice() {
    window.speechSynthesis?.cancel();
    if (!SR) { add(`<div class="bubble">${esc(t('retry'))}</div>`, 'bot'); return; }
    if (rec) { stopVoice(); return; }
    try { rec = new SR(); } catch { add(`<div class="bubble">${esc(t('retry'))}</div>`, 'bot'); return; }
    rec.lang = L().sr; rec.interimResults = true; rec.maxAlternatives = 1;
    $('#mic').classList.add('on');
    rec.onresult = (e) => {
      const t = Array.from(e.results).map((x) => x[0].transcript).join(' ');
      $('#q').value = t;
      if (e.results[e.results.length - 1].isFinal) { $('#q').value = ''; check(t); }
    };
    rec.onerror = () => { stopVoice(); add(`<div class="bubble">${esc(t('retry'))}</div>`, 'bot'); };
    rec.onend = () => { $('#mic').classList.remove('on'); rec = null; };
    try { rec.start(); } catch { rec.onerror(); }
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
  $('#saveFam').onclick = () => {
    const number = $('#famNum').value.trim();
    if (number && !normalizePhone(number)) { $('#saved').textContent = t('invalid'); return; }
    const saved = store.set('family', { name: $('#famName').value.trim(), number });
    $('#saved').textContent = saved ? t('saved') : 'Storage unavailable';
    if (saved) resetChat();
  };

  // Discard legacy raw message history, retaining only time and verdict.
  const old = store.get('hist2', []);
  store.set('hist2', Array.isArray(old) ? old.filter(h => h && Object.hasOwn(ICON, h.verdict))
    .slice(0,20).map(({ verdict,time }) => ({ verdict,time })) : []);
  fetch('api/config').then(r => r.ok ? r.json() : {}).then(c => {
    $('#submitReport').hidden = !Object.hasOwn(c,'llm');
    serverAI = Boolean(c.llm);
    $('#aiOpt').hidden = !serverAI;
  }).catch(() => {});
  fetch('locales/ui.json').then(r => r.json()).then(data => {
    ui = data;
    translate();
    phone.inert = false;
    show(localDemo && location.hash === '#live' ? 'live' : 'home');
  }).catch(() => {
    phone.inert = false;
    phone.innerHTML = '<div class="card">Language data could not be loaded. <button>Retry</button></div>';
    phone.querySelector('button').onclick = () => location.reload();
  });
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
})();
