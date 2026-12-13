// The surface is a sphere deformed by three travelling waves in object space.
(() => {
  const canvas = document.querySelector('#sphere'),
    button = document.querySelector('#motion');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let paused = reduced.matches,
    visible = true,
    phase = 0.9,
    pitch = 0.16,
    yaw = 0.25,
    tx = 0,
    ty = 0,
    drag = null,
    last = 0,
    frame = 0;
  let strength = 0,
    alarm = 0;
  window.orbSound = { power: 0, warning: false };
  const gl =
    !reduced.matches &&
    canvas.getContext('webgl', { alpha: true, antialias: true, premultipliedAlpha: false });
  let draw;
  function setup() {
    if (!gl) throw Error('WebGL unavailable');
    const program = gl.createProgram();
    function shader(type, src) {
      const sh = gl.createShader(type);
      gl.shaderSource(sh, src);
      gl.compileShader(sh);
      if (!gl.getShaderParameter(sh, gl.COMPILE_STATUS)) throw Error(gl.getShaderInfoLog(sh));
      gl.attachShader(program, sh);
    }
    shader(
      gl.VERTEX_SHADER,
      `
  attribute vec3 pt;
  uniform vec2 aspect;
  uniform vec4 motion;
  varying vec3 pos;
  varying float fold;
  varying vec3 normal;
  mat2 rot(float a){float c=cos(a),s=sin(a);return mat2(c,s,-s,c);}
  float ripple(vec3 p){
   float t=motion.x;
   float k=p.y*3.3+p.x*1.3+sin(p.x*3.6+t)*.85+sin(2.6*p.z-t*.74);
   return .58*sin(2.8*k+t)+.32*sin(k*4.4-p.z*2.4-t*.48)+.22*cos(p.x*3.9+p.z*3.4+t);
  }
  vec3 surface(vec3 p){
    float t=motion.x;
    return p*(1.+(.082+motion.w*.055)*ripple(p)+.047*cos(p.x*3.6+p.y*3.7+t)+.04*motion.w);
  }
  vec3 spin(vec3 p){
    p.xz*=rot(motion.y);
    p.yz*=rot(motion.z);
    p.xy*=rot(-.46);
    return p;
  }
  void main(){
    vec3 p=normalize(pt);
    vec3 axis=normalize(cross(p,abs(p.y)<.98?vec3(0.,1.,0.):vec3(1.,0.,0.)));
    vec3 up=cross(p,axis);
    vec3 v=surface(p);
    normal=spin(normalize(cross(surface(normalize(p+.004*axis))-v,surface(normalize(p+.004*up))-v)));
    pos=spin(v);
    fold=p.y+.16*sin(3.1*p.x+motion.x)+.18*sin(3.*p.z-motion.x*.8)+.1*ripple(p);
    gl_Position=vec4(pos.xy*aspect*.709, -pos.z*.3, 1.-pos.z*.145);
  }`,
    );
    shader(
      gl.FRAGMENT_SHADER,
      `
  precision highp float;
  varying vec3 pos,normal;
  varying float fold;
  uniform float alert;
  void main(){
   vec3 n=normalize(normal);
   vec3 eye=normalize(vec3(0.,0.,6.)-pos);
   vec3 r=reflect(-eye,n);
   float rim=pow(1.-max(0.,dot(n,eye)),2.);
   float a=clamp(.46+.34*r.y-.17*r.x+.16*sin(fold*8.)+.13*pos.y,.0,1.);
   vec3 deep=mix(vec3(.004,.107,.124),vec3(.22,.018,.06),alert);
   vec3 mid=mix(vec3(.0,.565,.435),vec3(.92,.177,.18),alert);
   vec3 pearl=mix(vec3(.62,1.,.82),vec3(1.,.78,.54),alert);
   vec3 color=mix(deep,mid,smoothstep(.0,.75,a));
   color=mix(color,pearl,smoothstep(.56,1.,a));
   float silk=pow(.5+.5*cos(285.*fold),4.);
   color+=silk*(.035+.12*a)*pearl;
   float light=pow(max(dot(r,normalize(vec3(-.48,.77,.35))),0.),22.);
   color+=vec3(.79,1.,.91)*light*.7;
   color+=pearl*(.32*rim+.27*pow(max(0.,r.x),12.));
   color+=.065*pow(.5+.5*cos(fold*48.),12.);
   gl_FragColor=vec4(color,1.);
  }`,
    );
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw Error('link');
    gl.useProgram(program);
    const verts = [],
      indices = [],
      cols = 176,
      rows = 116;
    for (let j = 0; j <= rows; j++) {
      const p = (Math.PI * j) / rows;
      for (let i = 0; i <= cols; i++) {
        const t = (2 * Math.PI * i) / cols;
        verts.push(Math.sin(p) * Math.cos(t), Math.cos(p), Math.sin(p) * Math.sin(t));
        let k = j * (cols + 1) + i;
        if (i < cols && j < rows) indices.push(k, k + 1, k + cols + 1, k + 1, k + cols + 2, k + cols + 1);
      }
    }
    for (const [target, array] of [
      [gl.ARRAY_BUFFER, new Float32Array(verts)],
      [gl.ELEMENT_ARRAY_BUFFER, new Uint16Array(indices)],
    ]) {
      gl.bindBuffer(target, gl.createBuffer());
      gl.bufferData(target, array, gl.STATIC_DRAW);
    }
    const slot = gl.getAttribLocation(program, 'pt');
    gl.enableVertexAttribArray(slot);
    gl.vertexAttribPointer(slot, 3, gl.FLOAT, false, 0, 0);
    gl.enable(gl.DEPTH_TEST);
    const loc = (k) => gl.getUniformLocation(program, k),
      shape = loc('aspect'),
      motion = loc('motion'),
      alarmColor = loc('alert');
    draw = (x, y) => {
      const w = canvas.width,
        h = canvas.height,
        d = Math.min(w, h);
      gl.viewport(0, 0, w, h);
      gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
      gl.uniform2f(shape, d / w, d / h);
      gl.uniform4f(motion, phase, x, y, strength);
      gl.uniform1f(alarmColor, alarm);
      gl.drawElements(gl.TRIANGLES, indices.length, gl.UNSIGNED_SHORT, 0);
    };
  }
  try {
    setup();
  } catch {
    canvas.style.background = 'url(orb.webp) center / contain no-repeat';
    draw = (x, y) => {
      canvas.style.transform =
        'rotate(' + (x * 0.25 + y * 0.2) + 'rad) scale(' + (1 + strength * 0.08) + ')';
      canvas.style.filter = 'hue-rotate(' + -162 * alarm + 'deg)';
    };
  }
  const satellites = canvas.parentElement.querySelectorAll('.sat');
  function render(ms) {
    frame = 0;
    if (!visible || document.hidden) return;
    if (!paused && ms - last < 32) {
      schedule();
      return;
    }
    const dt = Math.min(55, ms - last);
    last = ms;
    if (!paused) phase += dt * 0.00035;
    strength = paused ? 0 : strength * 0.76 + window.orbSound.power * 0.24;
    alarm += (Number(window.orbSound.warning) - alarm) * (paused ? 1 : 0.13);
    draw(yaw + tx + Math.sin(phase * 0.63) * 0.3, pitch + ty);
    satellites.forEach((el, i) => {
      el.style.setProperty('--dx', Math.sin(yaw + phase + i) * 12 + tx * 45 + 'px');
      el.style.setProperty('--dy', Math.cos(pitch + phase + i) * 14 + ty * 40 + 'px');
    });
    if (!paused) schedule();
  }
  function schedule() {
    if (!frame) frame = requestAnimationFrame(render);
  }
  function update() {
    button.textContent = paused ? '▷' : 'Ⅱ';
    button.title = paused ? 'Animate orb' : 'Pause orb animation';
    button.setAttribute('aria-label', button.title);
    schedule();
  }
  button.onclick = () => {
    paused = !paused;
    update();
  };
  reduced.onchange = (e) => {
    paused = e.matches;
    update();
  };
  canvas.onpointerdown = (e) => {
    canvas.setPointerCapture(e.pointerId);
    drag = [e.clientX, e.clientY, yaw, pitch];
  };
  canvas.onpointermove = (e) => {
    if (drag) {
      yaw = drag[2] + (e.clientX - drag[0]) * 0.012;
      pitch = drag[3] + (e.clientY - drag[1]) * 0.012;
    } else if (!paused) {
      tx = (e.offsetX / canvas.clientWidth - 0.5) * 0.48;
      ty = (e.offsetY / canvas.clientHeight - 0.5) * 0.38;
    }
    schedule();
  };
  canvas.onlostpointercapture = () => {
    drag = null;
  };
  canvas.onkeydown = (e) => {
    if (e.code === 'Space') {
      e.preventDefault();
      document.querySelector('#player').click();
    }
    if (e.key.startsWith('Arrow')) {
      e.preventDefault();
      yaw += e.key === 'ArrowLeft' ? -0.25 : e.key === 'ArrowRight' ? 0.25 : 0;
      pitch += e.key === 'ArrowUp' ? -0.25 : e.key === 'ArrowDown' ? 0.25 : 0;
      schedule();
    }
  };
  new ResizeObserver(() => {
    let scale = Math.min(devicePixelRatio, 1.5, 870 / Math.max(1, canvas.clientWidth));
    canvas.width = canvas.clientWidth * scale;
    canvas.height = canvas.clientHeight * scale;
    schedule();
  }).observe(canvas);
  new IntersectionObserver(([e]) => {
    visible = e.isIntersecting;
    schedule();
  }).observe(canvas);
  document.addEventListener('visibilitychange', schedule);
  window.orbRefresh = schedule;
  update();
})();
