package com.sahayak.scamguard

import android.content.Context
import android.content.Intent

import android.os.*
import android.speech.*

/** One explicit tap, one bounded session. Ignore stale callbacks after the panel closes. */
class VoiceSession(private val context: Context, private val result: (String?) -> Unit) : RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var pump: AudioPump? = null
    var failure="retry"
        private set
    @Volatile private var closed = false
    private var partial = ""
    private var systemLevel:(Int)->Unit={}

    fun start(language: String, inCall: Boolean, continuous:Boolean=false, level:(Int)->Unit={}, segment:(String)->Unit={}) {
        if (inCall || continuous || context.getSharedPreferences("sahayak",0).getBoolean("offline",false)) {
            var pending=0
            var ended=false
            pump=AudioPump(continuous,{ n -> handler.post { if(!closed)level(n) } },{ data ->
                handler.post {
                    if(closed) return@post
                    pending++
                    if(!continuous)level(-1)
                    Whisper.recognize(context.applicationContext,language.take(2),data,{closed}) { text ->
                        handler.post answer@{
                            if(closed)return@answer
                            pending--
                            if(!continuous)finish(text)
                            else {
                                if(text.isNotBlank())segment(text)
                                if(ended && pending==0)finish("")
                            }
                        }
                    }
                }
            },{ reason ->
                handler.post {
                    if(!closed) {
                        failure=reason
                        ended=true
                        if(pending==0)finish("") else level(-1)
                    }
                }
            })
            pump?.start()
            handler.postDelayed({ finish("") },if(continuous)45000L else 24000L)
            return
        }
        try {
            systemLevel=level
            check(SpeechRecognizer.isRecognitionAvailable(context))
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,language)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(this)
            sr.startListening(request)
            handler.postDelayed({ finish(partial) },12000)
        } catch (_: Exception) { finish("") }
    }

    fun close() {
        closed = true
        handler.removeCallbacksAndMessages(null)
        pump?.stop()

        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun finish(value: String) {
        if (closed) return
        close()
        result(value.takeIf { it.isNotBlank() })
    }

    private fun first(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
    override fun onPartialResults(b: Bundle?) {
        partial = first(b)
        // Wait for the full utterance so a later qualification can change its meaning.
    }
    override fun onResults(b: Bundle?) = finish(first(b).ifBlank { partial })
    override fun onError(error: Int) = finish(partial)
    override fun onEndOfSpeech() { pump?.stop() }
    override fun onReadyForSpeech(p: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rms: Float) { if(!closed) systemLevel((rms.coerceIn(0f,15f)*75).toInt()) }
    override fun onBufferReceived(b: ByteArray?) {}
    override fun onEvent(t: Int,p: Bundle?) {}
}
