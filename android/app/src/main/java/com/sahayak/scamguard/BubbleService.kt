package com.sahayak.scamguard

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioFormat
import android.media.AudioManager
import android.os.ParcelFileDescriptor
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * The floating green circle that appears on top of an incoming call.
 * Tap it: Sahayak asks for speaker, listens through the mic, checks what the caller says,
 * and warns out loud in the user's language.
 */
class BubbleService : Service(), TextToSpeech.OnInitListener {

    companion object {
        private const val CHANNEL = "sahayak_call"
        private const val NOTIF_ID = 7
        fun show(c: Context, test: Boolean = false) =
            c.startForegroundService(Intent(c, BubbleService::class.java).putExtra("test", test))
        fun hide(c: Context) { c.stopService(Intent(c, BubbleService::class.java)) }
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private lateinit var pack: Pack

    private var bubble: View? = null
    private var panelRoot: View? = null
    private lateinit var card: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var liveView: TextView
    private lateinit var chipsView: TextView
    private lateinit var levelView: TextView
    private val pump by lazy { AudioPump(java.io.File(filesDir, "call.pcm")) }
    private var sessionActive = false   // one recognizer session at a time
    private var pipeRead: ParcelFileDescriptor? = null
    private lateinit var hintRow: LinearLayout
    private lateinit var followRow: LinearLayout
    private lateinit var followText: TextView
    private lateinit var btn1930: Button

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingDone: (() -> Unit)? = null
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var speaking = false
    private var prevSpeaker = false

    private var transcript = ""
    private var level = Verdict.LISTENING
    private var noisyCount = 0
    private var silenceCount = 0
    private var audioErrors = 0
    private var askedShared = false
    private var lastSignals = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------------------------------------------------------------- lifecycle

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        pack = Prefs.lang(this)
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Call protection", NotificationManager.IMPORTANCE_LOW))
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTIF_ID, notification("Sahayak is ready", "Tap the green circle if the caller sounds like a scam"), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(NOTIF_ID, notification("Sahayak is ready", "Tap the green circle if the caller sounds like a scam"))
        if (bubble == null && panelRoot == null) addBubble()
        // A test circle (from the app's button) is not tied to a call, so it removes itself.
        if (intent?.getBooleanExtra("test", false) == true) {
            handler.postDelayed({ if (!isCallActive() && panelRoot == null) stopSelf() }, 60_000)
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun isCallActive(): Boolean = try {
        getSystemService(android.telephony.TelephonyManager::class.java).callState != android.telephony.TelephonyManager.CALL_STATE_IDLE
    } catch (_: Exception) { false }

    private fun notification(title: String, text: String) = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_shield).setContentTitle(title).setContentText(text).setOngoing(true).build()

    // Android only lets an app use the mic while it counts as "in the foreground". After the user taps the circle,
    // upgrade the service to a microphone service so the call-time listening is not silenced.
    private fun upgradeToMicrophone() {
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(
                NOTIF_ID, notification("Sahayak is listening", "Checking the call for scams"),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } catch (e: Exception) {
            android.util.Log.w("Sahayak", "Could not start microphone service: $e")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        android.util.Log.i("Sahayak", "service destroyed")
        stopListening()
        removeView(bubble); removeView(panelRoot)
        tts?.stop(); tts?.shutdown()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        tts?.setLanguage(pack.locale)
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { handler.post { speechFinished() } }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { handler.post { speechFinished() } }
        })
        ttsReady = true
    }

    private fun removeView(v: View?) { try { if (v != null) wm.removeView(v) } catch (_: Exception) {} }

    // ---------------------------------------------------------------- floating circle

    private fun addBubble() {
        val b = TextView(this).apply {
            text = "🛡"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL; setColor(0xFF0B5D3B.toInt()); setStroke(dp(3), Color.WHITE)
            }
            elevation = dp(8).toFloat()
        }
        val lp = WindowManager.LayoutParams(
            dp(68), dp(68), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; x = dp(8); y = dp(180) }

        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var dragging = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startX = lp.x; startY = lp.y; dragging = false }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(e.rawX - downX) > dp(8) || abs(e.rawY - downY) > dp(8)) dragging = true
                    if (dragging) {
                        lp.x = startX + (e.rawX - downX).toInt(); lp.y = startY + (e.rawY - downY).toInt()
                        try { wm.updateViewLayout(b, lp) } catch (_: Exception) {}
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragging) openPanel()
            }
            true
        }
        ObjectAnimator.ofPropertyValuesHolder(
            b, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.15f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.15f),
        ).apply { duration = 700; repeatCount = ObjectAnimator.INFINITE; repeatMode = ObjectAnimator.REVERSE; start() }
        wm.addView(b, lp)
        bubble = b
    }

    // ---------------------------------------------------------------- panel

    private fun button(label: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = label; setTextColor(Color.WHITE); isAllCaps = false; textSize = 16f
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(color) }
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), dp(4), dp(3), dp(4)) }
    }

    private fun openPanel() {
        removeView(bubble); bubble = null
        upgradeToMicrophone()
        pack = Prefs.lang(this)
        tts?.setLanguage(pack.locale)

        titleView = TextView(this).apply { textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(0xFF1B1B1B.toInt()) }
        liveView = TextView(this).apply { textSize = 14f; setTextColor(0xFF555555.toInt()); maxLines = 3 }
        chipsView = TextView(this).apply { textSize = 12f; setTextColor(0xFF8A1C1C.toInt()) }
        levelView = TextView(this).apply { textSize = 12f; setTextColor(0xFF555555.toInt()) }

        // "What is the caller asking for?" Four big buttons (the voice option does the same thing).
        val c = pack.code
        fun tile(label: String, phrase: String, color: Int) = button(label, color) { addHint(phrase) }.apply {
            setTextColor(0xFF1D1B24.toInt()); textSize = 19f; layoutParams = LinearLayout.LayoutParams(0, dp(64), 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
        }
        hintRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        hintRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(tile("🔢  OTP", "otp maang raha hai", 0xFFD9D1FB.toInt()))
            addView(tile("💸  " + UiText.money(c), "paisa maang raha hai send money", 0xFFFFE7A6.toInt()))
        })
        hintRow.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(tile("⚠️  " + UiText.threat(c), "dhamki arrest block turant legal action", 0xFFFFE7A6.toInt()))
            addView(tile("🔗  " + UiText.link(c), "click this link install anydesk apk", 0xFFD9D1FB.toInt()))
        })

        followText = TextView(this).apply { textSize = 18f; setTextColor(0xFF1B1B1B.toInt()) }
        followRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        val yn = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        yn.addView(button(pack.yes, 0xFFC62828.toInt()) { answerShared(true) })
        yn.addView(button(pack.no, 0xFF2E7D32.toInt()) { answerShared(false) })
        followRow.addView(followText); followRow.addView(yn)

        btn1930 = button("📞 1930", 0xFFC62828.toInt()) { openUri(Intent.ACTION_DIAL, "tel:1930") }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(btn1930)
        var num = Prefs.familyNumber(this).filter { it.isDigit() }
        if (num.length == 10) num = "91$num"   // Indian mobile without country code
        if (num.isNotEmpty()) {
            actions.addView(button("💬 " + Prefs.familyName(this).ifBlank { "WhatsApp" }, 0xFF1FA855.toInt()) {
                val msg = "⚠️ " + pack.wa + if (lastSignals.isNotEmpty()) " [$lastSignals]" else ""
                openUri(Intent.ACTION_VIEW, "https://wa.me/$num?text=" + Uri.encode(msg))
            })
        }
        actions.addView(button("✕", 0xFF757575.toInt()) { closePanel() })

        card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(14), dp(16), dp(10))
            addView(titleView); addView(liveView); addView(chipsView); addView(levelView); addView(hintRow); addView(followRow); addView(actions)
        }
        val root = FrameLayout(this).apply { setPadding(dp(10), 0, dp(10), 0); addView(card) }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = dp(56) }
        wm.addView(root, lp)
        panelRoot = root

        render(Verdict.LISTENING)
        liveView.text = "🎤 " + UiText.softly(pack.code)
        transcript = ""; level = Verdict.LISTENING; noisyCount = 0; silenceCount = 0; audioErrors = 0; askedShared = false
        listening = true
        speak(UiText.ask(pack.code)) { startRecognizer() }
    }

    private fun closePanel() {
        android.util.Log.i("Sahayak", "panel closed by user")
        stopListening()
        tts?.stop(); speaking = false
        removeView(panelRoot); panelRoot = null
        // Still on the call: keep the circle for later. No call: remove everything.
        if (isCallActive()) addBubble() else stopSelf()
    }

    private fun render(v: Verdict) {
        val (icon, text, border, bg) = when (v) {
            Verdict.SCAM -> Quad("🚨 ", pack.scam, 0xFFC62828.toInt(), 0xFFFFEBEE.toInt())
            Verdict.UNSURE -> Quad("❓ ", pack.unsure, 0xFFB26A00.toInt(), 0xFFFFF8E1.toInt())
            Verdict.SAFE -> Quad("✅ ", pack.safe, 0xFF2E7D32.toInt(), 0xFFE8F5E9.toInt())
            Verdict.LISTENING -> Quad("🎙 ", UiText.ask(pack.code), 0xFF1565C0.toInt(), Color.WHITE)
        }
        titleView.text = icon + text
        card.background = GradientDrawable().apply { cornerRadius = dp(28).toFloat(); setColor(bg); setStroke(dp(3), border) }
    }

    private data class Quad(val a: String, val b: String, val c: Int, val d: Int)

    private fun openUri(action: String, uri: String) {
        try { startActivity(Intent(action, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- speaker + voice out

    @Suppress("DEPRECATION")
    private fun speakerOn() {
        val am = getSystemService(AudioManager::class.java)
        prevSpeaker = am.isSpeakerphoneOn
        try { am.isSpeakerphoneOn = true } catch (_: Exception) { /* user turns speaker on by hand; we say so out loud */ }
    }

    @Suppress("DEPRECATION")
    private fun restoreSpeaker() {
        try { getSystemService(AudioManager::class.java).isSpeakerphoneOn = prevSpeaker } catch (_: Exception) {}
    }

    // The mic is paused while we talk, so the app never hears (and flags) its own "OTP mat batao".
    private fun speak(text: String, tries: Int = 0, done: (() -> Unit)? = null) {
        if (!ttsReady && tries < 10) { handler.postDelayed({ speak(text, tries + 1, done) }, 300); return }
        if (!ttsReady) { done?.invoke(); return }
        pauseRecognizer()
        speaking = true
        pendingDone = done
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, System.nanoTime().toString())
    }

    private fun speechFinished() {
        speaking = false
        val d = pendingDone; pendingDone = null
        d?.invoke()
        if (listening && recognizer != null) listenSoon()
    }

    private fun alertPhone() {
        try {
            val v = getSystemService(Vibrator::class.java)
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300, 150, 600), -1))
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 100)
            tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 700)
            handler.postDelayed({ tg.release() }, 1000)
        } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- voice in

    private fun startRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            liveView.text = "Speech recognition is not available on this phone. Install/update the Google app."
            hintRow.visibility = View.VISIBLE
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply { setRecognitionListener(listener) }
        if (Build.VERSION.SDK_INT >= 33) pump.start()
        listenSoon(0)
    }

    private fun listenSoon(delay: Long = 300) {
        handler.postDelayed({
            if (!listening || speaking || sessionActive) return@postDelayed
            sessionActive = true
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, pack.tag)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            // Android 13+: give the recognizer our own audio, so it does not need the (call-blocked) mic itself.
            if (Build.VERSION.SDK_INT >= 33) {
                try {
                    val pipe = ParcelFileDescriptor.createPipe()
                    closePipe(); pipeRead = pipe[0]
                    pump.attach(ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]))
                    i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, pipe[0])
                    i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    i.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000)
                } catch (e: Exception) { android.util.Log.w("Sahayak", "audio pipe failed: $e") }
            }
            android.util.Log.i("Sahayak", "startListening lang=${pack.tag} ownAudio=${Build.VERSION.SDK_INT >= 33}")
            try { recognizer?.startListening(i) } catch (_: Exception) { recreateRecognizer() }
        }, delay)
    }

    private fun closePipe() {
        try { pipeRead?.close() } catch (_: Exception) {}
        pipeRead = null
    }

    private fun recreateRecognizer() {
        recognizer?.destroy(); recognizer = null
        handler.postDelayed({ if (listening) startRecognizer() }, 800)
    }

    private fun pauseRecognizer() { sessionActive = false; try { recognizer?.cancel() } catch (_: Exception) {} }

    private fun stopListening() {
        listening = false
        pump.stop(); closePipe()
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(p: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rms: Float) {}
        override fun onBufferReceived(b: ByteArray?) {}
        // Close our audio pipe: the recognizer waits for the stream to end before it returns the words.
        override fun onEndOfSpeech() { pump.attach(null) }
        override fun onEvent(t: Int, p: Bundle?) {}

        override fun onPartialResults(b: Bundle?) {
            val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
            liveView.text = (transcript + " " + t).trim()
            levelView.text = "🎤 hearing…"
            check((transcript + " " + t).trim())   // warn on the partial words, no need to wait for the final result
        }

        override fun onResults(b: Bundle?) {
            val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            sessionActive = false
            android.util.Log.i("Sahayak", "onResults '$t'")
            levelView.text = "🎤 heard: " + t.take(50)
            audioErrors = 0
            if (t.isBlank()) { listenSoon(); return }
            silenceCount = 0
            transcript = (transcript + " " + t).trim()
            liveView.text = transcript
            check()
            if (!speaking) listenSoon()
        }

        override fun onError(error: Int) {
            sessionActive = false
            android.util.Log.i("Sahayak", "onError $error")
            levelView.text = if (error == 7 || error == 6 || error == 5) "" else "Mic problem. Tap a button below."
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> listenSoon()
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> listenSoon()
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    liveView.text = "Allow the Microphone for Sahayak in the app, then try again."; stopListening()
                }
                SpeechRecognizer.ERROR_AUDIO -> {
                    // Some phones keep the mic for the call itself. Offer the three big buttons instead.
                    if (++audioErrors >= 3) liveView.text = "Mic is busy. Tap what the caller is asking for."
                    recreateRecognizer()
                }
                else -> recreateRecognizer()
            }
        }
    }

    private fun onNoise() { noisyCount++ }

    private fun addHint(phrase: String) {
        transcript = "$transcript $phrase".trim()
        liveView.text = transcript
        check()
    }

    // ---------------------------------------------------------------- verdict

    private fun check(text: String = transcript) {
        val r = Analyzer.analyze(text, minWords = 1)
        // Live call: only warn. "Nothing found" is never shown (the user only reports what they hear), and never go SCAM -> lower.
        if (r.verdict == Verdict.LISTENING || r.verdict == Verdict.SAFE || r.verdict.ordinal < level.ordinal) return
        val changed = r.verdict != level
        level = r.verdict
        render(r.verdict)
        chipsView.text = r.signals.joinToString("  •  ") { it.label }
        lastSignals = r.signals.joinToString(", ") { it.label }
        if (!changed) return
        when (r.verdict) {
            Verdict.SCAM -> {
                alertPhone()
                speak(pack.scam) { if (!askedShared) askShared() }
            }
            Verdict.UNSURE -> speak(pack.unsure)
            else -> {}
        }
    }

    private fun askShared() {
        askedShared = true
        followText.text = pack.askShared
        followRow.visibility = View.VISIBLE
        speak(pack.askShared)
    }

    private fun answerShared(yes: Boolean) {
        followRow.visibility = View.GONE
        speak(if (yes) pack.sharedYes else pack.sharedNo)
        if (yes) ObjectAnimator.ofFloat(btn1930, "alpha", 1f, 0.4f).apply { duration = 500; repeatCount = 6; repeatMode = ObjectAnimator.REVERSE; start() }
    }
}
