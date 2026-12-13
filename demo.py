"""Run python demo.py then open http://localhost:3000/#live in Chrome."""
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import json, threading
import numpy as np
from faster_whisper import WhisperModel
import re

root = Path(__file__).resolve().parent
model_dir = root / 'tools/whisper/desktop'
lock = threading.Lock()
model = None

def clean(text):
    text = re.sub(r'([a-zA-Z])\1{5,}', '', text)
    text = re.sub(r'(?i)(?<!\w)([\w०-९\u0900-\u097F]+)(?:[,.! ?।]+\1){2,}(?!\w)', r'\1', text)
    letters = [c for c in text if c.isalpha()]
    if not letters:
        return ''
    return text.strip()

def decode(samples, lang):
    global model
    if len(samples)<6400 or np.max(np.abs(samples))<.012:
        return ''
    with lock:
        if model is None:
            model = WhisperModel('small', device='cpu', compute_type='int8',
                                 download_root=str(model_dir), cpu_threads=4)
        segments, _ = model.transcribe(samples,language=lang,beam_size=3,
            vad_filter=True,vad_parameters=dict(min_silence_duration_ms=450,min_speech_duration_ms=200),
            condition_on_previous_text=False,temperature=0.0,no_repeat_ngram_size=3,
            repetition_penalty=1.12,without_timestamps=True)
        return clean(' '.join(seg.text for seg in segments
            if seg.avg_logprob > -1.05 and seg.no_speech_prob < .65 and seg.compression_ratio < 2.3))

origins = ('http://localhost:3000','http://127.0.0.1:3000')
class Handler(BaseHTTPRequestHandler):
    def reply(self,data,typ='application/json'):
        self.send_response(200)
        origin=self.headers.get('Origin')
        if origin in origins:
            self.send_header('Access-Control-Allow-Origin',origin)
        self.send_header('Content-Type',typ+'; charset=utf-8')
        self.send_header('Cache-Control','no-store')
        self.send_header('Content-Length',str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def valid(self):
        return self.headers.get('Host') in ('localhost:8765','127.0.0.1:8765')

    def do_GET(self):
        if not self.valid(): return self.send_error(403)
        if self.path=='/ready': return self.reply(b'{"auto":true}')
        if self.path!='/': return self.send_error(404)
        self.reply((root/'live.html').read_bytes(),'text/html')

    def do_POST(self):
        if not self.valid() or self.headers.get('Origin') not in origins:
            return self.send_error(403)
        if self.path not in ('/auto','/hi','/en','/sample'): return self.send_error(404)
        try:
            if self.path=='/sample':
                samples=np.fromfile(root/'android/app/src/main/assets/sample.pcm',dtype='<i2').astype('float32')/32768
                lang='en'
            else:
                n=int(self.headers.get('Content-Length',0))
                if not 4000<=n<=640000 or n%4: return self.send_error(400)
                samples=np.frombuffer(self.rfile.read(n),dtype='<f4')
                if not np.isfinite(samples).all(): return self.send_error(400)
                lang=None if self.path=='/auto' else self.path[1:]
            text=decode(samples,lang)
        except Exception:
            return self.send_error(500)
        self.reply(json.dumps({'text':text}).encode())

if __name__=='__main__':
    ThreadingHTTPServer(('127.0.0.1',8765),Handler).serve_forever()
