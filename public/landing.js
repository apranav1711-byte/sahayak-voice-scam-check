(() => {
  const $ = (id) => document.getElementById(id);
  const btn = $('player'),
    sound = new Audio(),
    warning = new Audio();
  sound.preload = warning.preload = 'none';
  sound.src = 'sample.mp3';
  warning.src = 'warning-hi.mp3';
  const lines = [
    'I am calling from your bank.',
    'Your account will be blocked immediately.',
    'Please tell me your password right now.',
  ];
  let current = sound,
    context,
    meter,
    bins,
    animation,
    lastBar = -1;
  function captions() {
    const index = current.currentTime < 2.4 ? 0 : current.currentTime < 5.2 ? 1 : 2;
    const message =
      current === sound ? '“' + lines[index] + '”' : 'Hang up. Keep your OTP and PIN private.';
    if ($('subtitles').textContent !== message) $('subtitles').textContent = message;
    if ($('subtitles').hidden) $('subtitles').hidden = false;
  }
  const bars = Array.from({ length: 39 }, (_, i) => {
    const bar = document.createElement('i');
    bar.style.height = 3 + Math.round(15 * Math.abs(Math.sin(i * 0.85) * Math.cos(i * 0.26))) + 'px';
    $('wave').append(bar);
    return bar;
  });
  function describe(label) {
    $('playerText').textContent = label;
    btn.classList.toggle('playing', !current.paused);
  }
  function tick() {
    if (current.paused) return;
    const duration = Number.isFinite(current.duration) ? current.duration : current === sound ? 8.04 : 9.14;
    const f = current.currentTime / duration;
    captions();
    const bar = Math.ceil(bars.length * f);
    if (bar !== lastBar) {
      bars.forEach((b, i) => b.classList.toggle('played', i < bar));
      lastBar = bar;
    }
    const remaining =
      '0:' + String(Math.max(0, Math.round(duration - current.currentTime))).padStart(2, '0');
    if ($('clock').textContent !== remaining) $('clock').textContent = remaining;
    if (meter) {
      meter.getByteFrequencyData(bins);
      window.orbSound.power = Math.min(1, bins.reduce((a, b) => a + b, 0) / bins.length / 75);
    }
    animation = requestAnimationFrame(tick);
  }
  function start() {
    describe(current === sound ? 'Pause sample' : 'Pause warning');
    cancelAnimationFrame(animation);
    tick();
  }
  function fail() {
    describe('Try audio again');
    $('callResult').textContent = 'Audio unavailable. Try the text check below.';
  }
  for (const audio of [sound, warning]) {
    audio.onplaying = start;
    audio.onerror = fail;
    audio.onpause = () => {
      window.orbSound.power = 0;
      if (!audio.ended) describe(audio === sound ? 'Resume sample' : 'Resume warning');
    };
  }
  sound.onended = () => {
    const r = SahayakAnalyzer.analyze(lines.join(' '));
    if (r.verdict === 'scam') {
      $('callResult').textContent = 'Likely scam. Never share a password.';
      current = warning;
      window.orbSound.warning = true;
      window.orbRefresh();
      current.play().catch(() => describe('Hear Hindi alert'));
    }
  };
  warning.onended = () => {
    $('subtitles').hidden = true;
    lastBar = -1;
    current = sound;
    sound.currentTime = 0;
    warning.currentTime = 0;
    describe('Replay sample');
    $('clock').textContent = '0:08';
    bars.forEach((b) => b.classList.remove('played'));
    window.orbSound.warning = false;
    window.orbRefresh();
  };
  btn.onclick = () => {
    if (!current.paused) {
      current.pause();
      return;
    }
    if (current === sound) $('callResult').textContent = '';
    if (!context && window.AudioContext) {
      context = new AudioContext();
      meter = context.createAnalyser();
      meter.fftSize = 128;
      bins = new Uint8Array(meter.frequencyBinCount);
      for (const audio of [sound, warning]) context.createMediaElementSource(audio).connect(meter);
      meter.connect(context.destination);
    }
    context?.resume().catch(() => {});
    current.play().catch(fail);
  };
  window.addEventListener('pagehide', () => current.pause());
  const samples = [
    'Tell me your bank OTP right now.',
    'Can you share your delivery OTP?',
    'Never share your OTP with anyone.',
    'Refund lene ke liye QR code scan karo.',
    'Do not hang up. Move your savings to a safe account.',
    'Please share your screen to check your bank account.',
  ];
  const examples = [
    [
      'Your bank account will be blocked. Tell me your OTP now.',
      'A threat can make you rush. Hang up and use the number in your banking app to check the claim.',
    ],
    [
      'Install AnyDesk and share your screen.',
      'Remote access can expose private information. Decline the request and contact support yourself.',
    ],
    [
      'You won a prize. Send money for the processing fee.',
      'An upfront fee is a warning sign. Stop before paying and verify the offer independently.',
    ],
  ];
  const situations = Array.from(document.querySelectorAll('#cases button'));
  function choose(index) {
    situations.forEach((button, i) => button.setAttribute('aria-pressed', String(i === index)));
    const [words, advice] = examples[index];
    $('callerLine').textContent = '“' + words + '”';
    $('advice').textContent = advice;
    $('testCase').onclick = () => {
      phrase.value = words;
      $('checker').requestSubmit();
    };
  }
  situations.forEach((button, i) => (button.onclick = () => choose(i)));
  choose(0);
  const phrase = $('phrase'),
    output = $('result');
  phrase.oninput = () => output.replaceChildren();
  $('checker').onsubmit = (e) => {
    e.preventDefault();
    if (!phrase.value.trim()) {
      phrase.focus();
      return;
    }
    const r = SahayakAnalyzer.analyze(phrase.value);
    const high = r.verdict === 'scam',
      title = document.createElement('strong');
    output.className = high ? 'risk' : '';
    title.textContent = high
      ? 'Likely scam'
      : r.verdict === 'unsure'
        ? 'Check the context'
        : r.verdict === 'listening'
          ? 'Tell us a little more'
          : 'No clear warning signs';
    const tip =
      r.verdict === 'listening'
        ? 'What did the caller ask you to do? Leave out personal details.'
        : high
          ? SahayakAnalyzer.nextStep(r)
          : r.signals.some(s => s.code === 'screenCheck')
            ? 'Who can see your screen? Keep banking and private information out of view.'
          : r.context === 'parcelCheck'
            ? 'Is the parcel in front of you? Check the purpose in the delivery app. Never share a bank code.'
            : r.context === 'purpose'
              ? 'What is the code for? Keep bank and login codes private.'
              : r.genuineWarning
                ? 'This looks like advice to keep your code private. Verify the sender independently.'
                : 'Verify the caller independently before taking action.';
    output.replaceChildren(title, document.createTextNode(tip));
  };
  document.querySelectorAll('#examples button').forEach(
    (b, i) =>
      (b.onclick = () => {
        phrase.value = samples[i];
        $('checker').requestSubmit();
      }),
  );
  if (['localhost', '127.0.0.1'].includes(location.hostname)) {
    $('desktop').href = 'app.html#live';
    $('desktop').textContent = 'Open live Meet check';
  }
})();
