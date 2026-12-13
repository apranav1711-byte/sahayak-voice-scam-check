package com.sahayak.scamguard

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.telephony.TelephonyManager
import android.view.*
import android.widget.*
import kotlin.math.abs

class BubbleService : Service() {
    companion object {
        private const val CHANNEL = "sahayak_call"
        private const val ID = 7
        fun show(c: Context, test: Boolean=false, voice: Boolean=false, caller: String?=null) =
            c.startForegroundService(Intent(c,BubbleService::class.java).putExtra("test",test).putExtra("voice",voice).putExtra("caller",caller))
        fun hide(c: Context) { c.stopService(Intent(c,BubbleService::class.java)) }
    }
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var ui: Design
    private var overlay: View? = null
    private var panel = false
    private var voice: VoiceSession? = null
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var tone: ToneGenerator? = null
    private var testPanel=false
    private var caller: String? = null
    private var question = ""
    private var continuous=false
    private var meter:ProgressBar?=null
    private var micNote:TextView?=null
    private var rolling=""
    private var highest: Result? = null
    private val expire = Runnable { if (!inCall() && !panel) stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ui = Design(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL,"Sahayak",NotificationManager.IMPORTANCE_LOW))
        tts = TextToSpeech(this) { status ->
            handler.post {
                ready = status == TextToSpeech.SUCCESS
                if (ready) pending?.let { speak(it) }
            }
        }
    }

    private fun foreground(mic: Boolean) {
        val n = Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_shield)
            .setOngoing(true).setContentTitle("Sahayak")
            .setContentText(if(mic) ui.pack.listening else ui.tr("talk")).build()
        when {
            Build.VERSION.SDK_INT>=34 -> startForeground(ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                (if(mic) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0))
            Build.VERSION.SDK_INT>=30 -> startForeground(ID,n,if(mic) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0)
            else -> startForeground(ID,n)
        }
    }

    override fun onStartCommand(intent: Intent?,flags: Int,startId: Int): Int {
        if (!Settings.canDrawOverlays(this) || runCatching { foreground(voice!=null) }.isFailure) {
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(expire)
        val test = intent?.getBooleanExtra("test",false)==true
        testPanel=test
        if (!test) {
            val next=intent?.getStringExtra("caller")
            if(next!=caller && !panel) reset()
            caller=next
        } else if (!inCall()) caller=null
        if (overlay==null || (test && highest==null)) {
            reset()
            ui = Design(this)
            if (intent?.getBooleanExtra("voice",false)==true) listen() else bubble()
        }
        if (test && !panel) handler.postDelayed(expire,60000)
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun inCall() = runCatching {
        getSystemService(TelephonyManager::class.java).callState != TelephonyManager.CALL_STATE_IDLE
    }.getOrDefault(false) || getSystemService(AudioManager::class.java).mode == AudioManager.MODE_IN_CALL

    private fun attach(view: View, lp: WindowManager.LayoutParams) {
        detach()
        try {
            wm.addView(view,lp)
            overlay=view
        } catch (_: Exception) { stopSelf() }
    }

    private fun detach() {
        overlay?.let { runCatching { wm.removeViewImmediate(it) } }
        overlay=null
    }

    private fun stopVoice() {
        continuous=false
        rolling=""
        meter=null;micNote=null
        if (voice==null) return
        voice?.close()
        voice=null
        runCatching { foreground(false) }
    }

    private fun reset() {
        stopVoice()
        pending=null
        tts?.stop()
        highest=null
        question=""
        detach()
        panel=false
    }

    override fun onDestroy() {
        reset()
        handler.removeCallbacksAndMessages(null)
        tone?.release()
        tts?.shutdown()
        tts=null
        super.onDestroy()
    }

    private fun closePanel() {
        reset()
        if(inCall()) bubble() else stopSelf()
    }

    private fun params(w: Int,h: Int) = WindowManager.LayoutParams(w,h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT)

    @Suppress("ClickableViewAccessibility")
    private fun bubble() = with(ui) {
        val size=dp(68)
        val lp=params(size,size).apply { gravity=Gravity.TOP or Gravity.START; x=dp(10);y=dp(168) }
        val risk=Reputation.status(this@BubbleService,caller)
        val b=icon(if (risk=="unrated") R.drawable.ic_logo else R.drawable.ic_alert,Color.WHITE).apply {
            background=shape(color(if(risk=="unrated") "006B54" else "A74800"),40,Color.WHITE)
            pad(13)
            action(tr("talk")) { showPanel(); speak(tr("ask")) }
        }
        var x0=0f; var y0=0f; var left=0; var top=0; var drag=false
        b.setOnTouchListener { v,e ->
            when(e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { x0=e.rawX;y0=e.rawY;left=lp.x;top=lp.y;drag=false }
                MotionEvent.ACTION_MOVE -> {
                    if(abs(e.rawX-x0)>dp(8) || abs(e.rawY-y0)>dp(8)) drag=true
                    if(drag) {
                        val screen=resources.displayMetrics
                        lp.x=(left+(e.rawX-x0).toInt()).coerceIn(0,maxOf(0,screen.widthPixels-size))
                        lp.y=(top+(e.rawY-y0).toInt()).coerceIn(0,maxOf(0,screen.heightPixels-size))
                        runCatching { wm.updateViewLayout(v,lp) }
                    }
                }
                MotionEvent.ACTION_UP -> if(!drag) v.performClick()
            }
            true
        }
        attach(b,lp)
    }

    private fun speak(text: String) {
        if(!ready) { pending=text;return }
        pending=null
        if ((tts?.setLanguage(ui.pack.locale) ?: -1)>=0)
            tts?.speak(text,TextToSpeech.QUEUE_FLUSH,null,"sahayak")
    }

    private fun preview() {
        continuous=true
        rolling=""
        listen()
    }

    private fun level(value:Int) {
        meter?.progress=(kotlin.math.sqrt(maxOf(0,value).toDouble())*3).toInt().coerceAtMost(100)
        if(value<0)micNote?.text=ui.tr("working")
    }

    private fun segment(text:String) {
        rolling=(rolling+" "+text).trim().takeLast(1200)
        val r=Analyzer.analyze(rolling,1)
        if(r.verdict==Verdict.SCAM || r.context.isNotEmpty())check(rolling)
        else micNote?.text=ui.pack.listening
    }

    private fun listen() {
        if(voice!=null) { stopVoice(); showPanel();return }
        pending=null
        tts?.stop()
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED ||
            runCatching { foreground(true) }.isFailure) {
            stopVoice()
            showPanel(ui.tr("mic")+" · "+ui.tr("settings"))
            return
        }
        voice=VoiceSession(this) { text ->
            val error=voice?.failure ?: "retry"
            val heard=text ?: rolling.takeIf { it.isNotBlank() }
            stopVoice()
            if(heard==null)showPanel(ui.tr(error)) else check(heard)
        }
        showPanel()
        voice?.start(ui.pack.tag,inCall(),continuous,::level,::segment)
    }

    private fun check(text: String) {
        stopVoice()
        // Treat a single spoken category the same as tapping its tile.
        val report = when(text.trim().lowercase()) {
            ui.tr("money").lowercase(), "money" -> "asking for money"
            ui.tr("threat").lowercase(), "threat", "threats" -> "threatening"
            ui.tr("link").lowercase(), "link", "app" -> "click this link install this app"
            else -> text
        }
        if (question.isNotEmpty()) {
            val answer=text.trim().lowercase().trimEnd('.', '!', '?', '।')
            val strong=Analyzer.analyze(text,1).verdict==Verdict.SCAM
            val purpose=question=="purpose"
            val options=if (question=="purpose") listOf("bank","login","delivery","ride","unknown") else emptyList()
            val match=options.firstOrNull { answer.contains(ui.tr(it).lowercase()) || answer.contains(it) }
            if (!strong && match!=null) { choose(match);return }
            if (!strong && purpose && listOf("बैंक","भुगतान","लॉगिन","payment","upi","account").any { answer.contains(it) }) {
                choose("bank");return
            }
            if(!purpose && (answer==ui.pack.yes.lowercase() || answer==ui.pack.no.lowercase())) {
                choose(if(answer==ui.pack.yes.lowercase()) "yes" else "no");return
            }
        }
        val r=Analyzer.analyze(report,1)
        // A previously reported caller makes an ambiguous code request higher risk.
        if (r.context.isNotEmpty() && Reputation.status(this,caller)!="unrated") {
            question=""
            highest=r.copy(verdict=Verdict.SCAM)
            showPanel()
            alert()
            speak(ui.tr("danger")+". "+ui.alertText(r)+" "+ui.pack.askShared)
            return
        }
        if(r.context.isNotEmpty()) {
            question=r.context
            showPanel()
            speak(ui.tr(question))
            return
        }
        if(r.verdict==Verdict.SCAM) {
            highest=r
            showPanel()
            alert()
            speak(ui.tr("danger")+". "+ui.alertText(r)+" "+ui.pack.askShared)
        } else {
            val msg=if (r.genuineWarning && r.score==0) ui.tr("verify") else ui.pack.unsure
            showPanel(msg)
            speak(msg)
        }
    }

    private fun choose(key:String) {
        stopVoice()
        question=""
        when(key) {
            "bank","login","no" -> check("bank otp")
            "delivery","ride" -> {
                question=if(key=="delivery") "parcelCheck" else "rideCheck"
                showPanel()
                speak(ui.tr(question))
            }
            else -> {
                val msg=ui.tr(if(key=="yes") "verify" else "otp")
                showPanel(msg)
                speak(msg)
            }
        }
    }

    private fun open(action: String,url: String) {
        runCatching { startActivity(Intent(action,Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onSuccess { closePanel() }
            .onFailure { Toast.makeText(this,ui.tr("retry"),Toast.LENGTH_SHORT).show() }
    }

    private fun showPanel(note: String?=null, reply: String?=null): Unit = with(ui) {
        panel=true
        val card=box().apply {
            pad(16,14)
            put(box(true).apply {
                put(brand(),0,WRAP,1f)
                put(icon(R.drawable.ic_x,ink).apply {
                    background=shape(tint,25);pad(12)
                    action(tr("close")) { closePanel() }
                },dp(48),dp(48))
            })
        }
        val risk = Reputation.status(ctx,caller)
        if (caller!=null || !testPanel) card.put(label(tr(risk),15,if(risk=="unrated") muted else brown,true).apply {
            background=shape(if(risk=="unrated") tint else amber,12); pad(10,7)
        },gap=6)
        val result=highest
        if (result==null) {
            card.put(label(tr(question.ifEmpty { "ask" }),22,ink,true),gap=10)
            if (note!=null) card.put(label(note,17,brown,true).apply { background=shape(amber);pad(10) },gap=8)
            val title=if(voice==null) tr("speak") else pack.listening+" · "+tr("stop")
            card.put(button(title,if(voice==null)primary else color("B51E31"),if(voice==null)base else Color.WHITE,R.drawable.ic_mic) { listen() },gap=13)
            if(voice!=null) {
                meter=ProgressBar(ctx,null,android.R.attr.progressBarStyleHorizontal).also {
                    it.max=100
                    card.put(it,FULL,dp(12),gap=8)
                }
                micNote=label(if(continuous)tr("listenDemo") else pack.listening,15,muted,center=true).also {
                    card.put(it,gap=4)
                }
            }
            if (question.isNotEmpty()) {
                val options=if (question=="purpose") listOf("bank","login","delivery","ride","unknown") else listOf("yes","no","unknown")
                for (pair in options.chunked(2)) card.put(box(true).apply {
                    for ((i,key) in pair.withIndex()) {
                        val name=when(key) { "yes" -> pack.yes; "no" -> pack.no; else -> tr(key) }
                        put(button(name,tint,ink) { choose(key) },0,WRAP,1f,i*8)
                    }
                },gap=9)
            } else {
                val choices=listOf(
                    Triple("OTP / PIN",R.drawable.ic_otp,"otp"),
                    Triple(tr("money"),R.drawable.ic_money,"asking for money"),
                    Triple(tr("threat"),R.drawable.ic_alert,"threatening"),
                    Triple(tr("link"),R.drawable.ic_link,"click this link install this app"))
                for (pair in choices.chunked(2)) {
                    card.put(box(true).apply {
                        for ((index,item) in pair.withIndex()) {
                            val (text,id,phrase)=item
                            put(box().apply {
                                gravity=Gravity.CENTER
                                minimumHeight=dp(83)
                                pad(4,9)
                                background=shape(if(id==R.drawable.ic_otp || id==R.drawable.ic_link) tint else amber,16)
                                put(icon(id,ink),dp(28),dp(28))
                                put(label(text,18,ink,true,true),gap=4)
                                action(text) { check(phrase) }
                            },0,WRAP,1f,if(index==0)0 else 10)
                        }
                    },gap=10)
                }
            }
            card.put(label(UiText.softly(pack.code),14,muted,center=true),gap=12)
            if (question.isEmpty() && voice==null) {
                val consent=CheckBox(ctx).apply {
                    text=tr("agree")
                    setTextColor(muted)
                    textSize=14f
                }
                card.put(consent,gap=6)
                card.put(button(tr("listenDemo"),paper,primary) {
                    if(consent.isChecked) preview() else {
                        consent.error=tr("agree")
                        consent.post { consent.requestRectangleOnScreen(android.graphics.Rect(0,0,consent.width,consent.height)) }
                    }
                },gap=6)
            }
        } else {
            card.put(box().apply {
                background=shape(color("B51E31"),16)
                pad(12)
                put(box(true).apply {
                    gravity=Gravity.CENTER
                    put(icon(R.drawable.ic_alert,Color.WHITE),dp(25),dp(25))
                    put(label(tr("danger"),19,Color.WHITE,true,true),WRAP,gap=7)
                })
                put(label(alertText(result),23,Color.WHITE,true,true),gap=6)
            },gap=12)
            card.put(label(reply ?: pack.askShared,18,ink,true),gap=15)
            if (reply==null) card.put(box(true).apply {
                for ((index,pair) in listOf(pack.yes to pack.sharedYes,pack.no to pack.sharedNo).withIndex()) {
                    put(button(pair.first,tint,ink) { showPanel(reply=pair.second);speak(pair.second) },0,WRAP,1f,index*10)
                }
            },gap=10)
            card.put(box(true).apply {
                put(button("1930",paper,red,R.drawable.ic_phone) { open(Intent.ACTION_DIAL,"tel:1930") },0,WRAP,1f)
                val num=familyNumber(Prefs.familyNumber(ctx))
                if(num!=null) put(button(tr("alert"),paper,primary,R.drawable.ic_family) {
                    open(Intent.ACTION_VIEW,"https://wa.me/$num?text="+Uri.encode(tr("wa")))
                },0,WRAP,1.35f,6)
            },gap=14)
        }
        caller?.let { key ->
            val marked=Reputation.prefs(ctx).getBoolean(key,false)
            card.put(button(tr(if(marked)"undo" else "flag"),tint,ink) {
                Reputation.prefs(ctx).edit().putBoolean(key,!marked).apply()
                showPanel(note,reply)
            },gap=10)
        }
        val scroll=ScrollView(ctx).apply {
            background=shape(base,24,line)
            addView(card)
        }
        val metrics=resources.displayMetrics
        val width=minOf(dp(420),metrics.widthPixels-dp(22))
        scroll.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((metrics.heightPixels*.66).toInt(),View.MeasureSpec.AT_MOST))
        attach(scroll,params(width,scroll.measuredHeight).apply {
            gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y=minOf(dp(120),metrics.heightPixels/6)
        })
    }

    @Suppress("DEPRECATION")
    private fun alert() {
        runCatching {
            getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0,240,140,380),-1))
        }
        runCatching {
            tone?.release()
            tone=ToneGenerator(AudioManager.STREAM_MUSIC,65).apply { startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,450) }
        }
    }
}
