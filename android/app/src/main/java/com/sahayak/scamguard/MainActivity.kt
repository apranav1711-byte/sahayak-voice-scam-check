package com.sahayak.scamguard

import android.Manifest.permission.*
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    private lateinit var ui: Design
    private var recordingOutput: TextView?=null
    private var page = "home"
    private var setupList: LinearLayout? = null
    private var status: LinearLayout? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        show(savedInstanceState?.getString("page") ?: "home")
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putString("page",page)
        super.onSaveInstanceState(state)
    }

    override fun onResume() {
        super.onResume()
        refreshPermissions()
    }

    @Deprecated("Legacy back navigation")
    override fun onBackPressed() {
        if (page != "home") show("home") else finish()
    }

    private fun dial() {
        runCatching { startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:1930"))) }
            .onFailure { Toast.makeText(this,"1930",Toast.LENGTH_LONG).show() }
    }

    private fun startPanel(test: Boolean) {
        if (!Settings.canDrawOverlays(this)) {
            show("settings")
            Toast.makeText(this,ui.tr("overlay"),Toast.LENGTH_LONG).show()
            return
        }
        if (!test && !has(RECORD_AUDIO)) {
            requestPermissions(arrayOf(RECORD_AUDIO), MIC)
            return
        }
        runCatching { BubbleService.show(this, test = true, voice = !test) }
            .onFailure { Toast.makeText(this,ui.tr("retry"),Toast.LENGTH_LONG).show() }
    }

    @Suppress("DEPRECATION")
    private fun show(target: String) {
        currentFocus?.let { getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken,0) }
        page = target
        ui = Design(this)
        status = null
        setupList = null
        with(ui) {
            window.statusBarColor = base
            window.navigationBarColor = base
            window.decorView.systemUiVisibility = if (dark) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            val root = box().apply { setBackgroundColor(base) }
            val scroll = ScrollView(ctx).apply { isFillViewport = true }
            val body = box().apply { gravity = Gravity.TOP; pad(18,10) }
            scroll.addView(body)
            root.put(scroll,FULL,0,1f)
            body.put(box(true).apply {
                put(brand(),0,WRAP,1f)
                put(box(true).apply {
                    background = shape(paper,25,line)
                    pad(12,7)
                    minimumHeight = dp(48)
                    put(icon(R.drawable.ic_globe,ink),dp(18),dp(18))
                    put(label(pack.name,15,ink,true),WRAP,gap=7)
                    put(icon(R.drawable.ic_down,ink),dp(15),dp(15),gap=6)
                    action(tr("language")) { languagePicker() }
                },WRAP)
            })
            if (page != "home") body.put(label(tr(page),26,ink,true),gap=18)
            when(page) {
                "home" -> home(body)
                "family" -> family(body)
                "screen" -> callerChecks(body)
                "check" -> checker(body,scroll)
                "settings" -> settings(body)
            }
            root.put(View(ctx).apply { setBackgroundColor(line) },FULL,dp(1))
            root.put(box(true).apply {
                for ((key,id) in listOf("home" to R.drawable.ic_home,"family" to R.drawable.ic_family,"settings" to R.drawable.ic_setup)) {
                    val fg = if (key == page) primary else muted
                    put(box().apply {
                        pad(2,9)
                        gravity = Gravity.CENTER
                        put(icon(id,fg),dp(25),dp(25))
                        put(label(tr(key),14,fg,key==page,true),gap=3)
                        action(tr(key)) { if(page!=key) show(key) }
                    },0,WRAP,1f)
                }
            })
            setContentView(root)
            refreshPermissions()
        }
    }

    private fun home(body: LinearLayout) = with(ui) {
        status = box(true).also { body.put(it,gap=13) }
        val hero = box().apply {
            gravity = Gravity.CENTER
            pad(0,14)
            put(VoiceButton(ctx,ui),FULL,dp((resources.configuration.screenHeightDp-535).coerceIn(172,246)))
            put(label(tr("talk"),28,ink,true,true),gap=6)
            put(label(tr("hint"),16,muted,center=true).apply { pad(10,0) },gap=4)
            action(tr("talk")) { startPanel(false) }
        }
        body.put(hero,FULL,WRAP,1f)
        fun option(key: String,id: Int,fg: Int,bg: Int,run: () -> Unit) {
            body.put(box(true).apply {
                pad(0,11)
                minimumHeight = dp(68)
                put(icon(id,fg).apply { background=shape(bg,15); pad(10) },dp(44),dp(44))
                put(label(tr(key),18,ink,true),0,WRAP,1f,12)
                put(icon(R.drawable.ic_next,muted),dp(19),dp(19))
                action(tr(key),run)
            })
        }
        body.put(button(tr("quickOtp"), tint, ink, R.drawable.ic_logo) { codeQuestion("purpose") })
        option("check",R.drawable.ic_chat,primary,tint) { show("check") }
        body.put(View(ctx).apply { setBackgroundColor(line) },FULL,dp(1))
        option("report",R.drawable.ic_phone,red,shade("FFEAE6","402441")) { dial() }
    }

    // A manual check must work even when Android denies all call permissions.
    private fun codeQuestion(question: String) {
        val choices = if (question == "purpose") listOf("bank", "login", "delivery", "ride", "unknown")
                      else listOf("yes", "no", "unknown")
        val labels = choices.map {
            when (it) {
                "yes" -> ui.pack.yes
                "no" -> ui.pack.no
                else -> ui.tr(it)
            }
        }
        AlertDialog.Builder(this).setTitle(ui.tr(question))
            .setItems(labels.toTypedArray()) { _, index ->
                when (val choice = choices[index]) {
                    "delivery" -> codeQuestion("parcelCheck")
                    "ride" -> codeQuestion("rideCheck")
                    else -> AlertDialog.Builder(this)
                        .setTitle(ui.tr(if (choice == "yes") question else "otp"))
                        .setMessage(ui.tr("verify"))
                        .setPositiveButton(android.R.string.ok, null).show()
                }
            }.setNegativeButton(android.R.string.cancel, null).show()
    }

    private fun languagePicker() {
        val packs = Messages.all
        AlertDialog.Builder(this,if(ui.dark) android.R.style.Theme_Material_Dialog_Alert else android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(ui.tr("language"))
            .setSingleChoiceItems(packs.map { it.name }.toTypedArray(),packs.indexOf(ui.pack)) { dialog,i ->
                Prefs.setLang(this,packs[i].code)
                dialog.dismiss()
                show(page)
            }.show()
    }

    private fun input(key: String, value: String = "") = with(ui) {
        EditText(ctx).apply {
            id = key.hashCode() and 0x00ffffff
            hint = tr(key)
            setText(value)
            setTextColor(ink)
            setHintTextColor(muted)
            textSize = 17f
            background = shape(paper,15,line)
            minimumHeight = dp(55)
            pad(14)
            setSingleLine()
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        }
    }

    private fun family(body: LinearLayout) = with(ui) {
        val name = input("name",Prefs.familyName(ctx))
        val num = input("number",Prefs.familyNumber(ctx)).apply { inputType = InputType.TYPE_CLASS_PHONE }
        body.put(label("WhatsApp · "+tr("alert"),17,muted),gap=14)
        body.put(label(tr("wa"),17,ink).apply { background=shape(tint);pad(16) },gap=12)
        body.put(name,gap=22)
        body.put(num,gap=12)
        body.put(button(tr("save")) {
            val raw = num.text.toString().trim()
            if (raw.isNotEmpty() && familyNumber(raw)==null) num.error=tr("invalid")
            else {
                Prefs.setFamily(ctx,name.text.toString().trim(),raw)
                Toast.makeText(ctx,tr("saved"),Toast.LENGTH_SHORT).show()
                show("home")
            }
        },gap=16)
    }

    private fun checker(body: LinearLayout, scroll: ScrollView) = with(ui) {
        val text = input("type").apply {
            setSingleLine(false)
            minLines = 4
            maxLines = 8
            gravity = Gravity.TOP
            isSaveEnabled = false
        }
        val result = label("",19,ink,true).apply { pad(16); visibility=View.GONE; accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE }
        body.put(text,gap=18)
        text.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { result.visibility = View.GONE }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
        body.put(button(tr("check"),res=R.drawable.ic_chat) {
            val r = Analyzer.analyze(text.text.toString())
            val (msg,bg,fg) = when(r.verdict) {
                Verdict.SCAM -> Triple(tr("danger")+"\n"+alertText(r),color("B51E31"),Color.WHITE)
                Verdict.UNSURE -> Triple(if(r.context.isEmpty()) pack.unsure else tr(r.context)+"\n"+tr("verify"),amber,brown)
                Verdict.SAFE -> Triple(pack.safe,tint,ink)
                Verdict.LISTENING -> Triple(tr("type"),paper,ink)
            }
            result.background=shape(bg)
            result.setTextColor(fg)
            val details = r.signals.map(::signalName).distinct().joinToString(" · ")
            result.text = if (r.score > 0) "$msg\n\n${tr("score")}  ${r.score}\n$details" else msg
            result.visibility=View.VISIBLE
            getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(text.windowToken,0)
            scroll.post { scroll.smoothScrollTo(0,result.top) }
        },gap=14)
        body.put(result,gap=16)
        body.put(button(tr("report"),tint,ink,R.drawable.ic_phone) { dial() },gap=14)
    }

    private fun settings(body: LinearLayout) = with(ui) {
        body.put(Switch(ctx).apply {
            text=tr("dark"); setTextColor(ink); textSize=18f; minimumHeight=dp(56)
            isChecked=dark
            setOnCheckedChangeListener { _,v -> Prefs.setDark(ctx,v);show("settings") }
        },gap=8)
        body.put(button(tr("screen"),tint,ink,R.drawable.ic_logo) { show("screen") },gap=6)
        setupList=box().also { body.put(it) }
        body.put(button(tr("try"),res=R.drawable.ic_logo) { startPanel(true) },gap=16)
        body.put(label(tr("privacy"),15,muted),gap=15)
    }

    private fun callerChecks(body:LinearLayout) = with(ui) {
        val prefs=Reputation.prefs(ctx)
        val voice=getSharedPreferences("sahayak",0)
        body.put(Switch(ctx).apply {
            text=tr("offline")
            textSize=17f
            setTextColor(ink)
            minimumHeight=dp(60)
            isChecked=voice.getBoolean("offline",false)
            setOnCheckedChangeListener { _,value -> voice.edit().putBoolean("offline",value).apply() }
        })
        body.put(button(tr("import"),tint,ink) {
            AlertDialog.Builder(ctx).setMessage(tr("import")+"\n"+tr("agree"))
                .setNegativeButton(pack.no,null)
                .setPositiveButton(pack.yes) { _,_ ->
                    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        type="audio/*"; addCategory(Intent.CATEGORY_OPENABLE)
                    },43)
                }.show()
        },gap=8)
        val sample=label("",16,muted)
        recordingOutput=sample
        body.put(button(tr("sample")+" · English") {
            sample.text=tr("working")
            Whisper.sample(applicationContext) { transcript ->
                runOnUiThread {
                    if (sample.isAttachedToWindow) {
                        val r=Analyzer.analyze(transcript)
                        sample.text=when {
                            transcript.isBlank() -> tr("retry")
                            r.verdict==Verdict.SCAM -> tr("danger")+"\n"+alertText(r)+"\n"+transcript
                            else -> pack.unsure+"\n"+transcript
                        }
                    }
                }
            }
        })
        body.put(sample,gap=6)
        if (Build.VERSION.SDK_INT>=29) {
            val roles=getSystemService(android.app.role.RoleManager::class.java)
            val role=android.app.role.RoleManager.ROLE_CALL_SCREENING
            if (roles.isRoleAvailable(role)) body.put(button(tr("screen")+" · Android"+if(roles.isRoleHeld(role)) " ✓" else "",tint,ink) {
                if(!roles.isRoleHeld(role)) startActivityForResult(roles.createRequestRoleIntent(role),42)
                else startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            },gap=10)
        }
        val number=input("number").apply { inputType=InputType.TYPE_CLASS_PHONE;isSaveEnabled=false }
        val output=label("",17,ink,true)
        body.put(number,gap=16)
        fun update() {
            val key=Reputation.key(number.text.toString())
            output.text=if(key==null) tr("invalid") else tr(Reputation.status(ctx,key))
        }
        body.put(output,gap=5)
        body.put(box(true).apply {
            for ((index,k) in listOf("screen","flag","undo").withIndex()) {
                put(button(tr(k),tint,ink) {
                    Reputation.key(number.text.toString())?.let { key ->
                        if(k=="flag") prefs.edit().putBoolean(key,true).apply()
                        if(k=="undo") prefs.edit().remove(key).apply()
                    }
                    update()
                },0,WRAP,1f,if(index==0)0 else 5)
            }
        },gap=8)
        body.put(label(tr("community"),19,ink,true),gap=24)
        val url=input("community",prefs.getString("server","").orEmpty()).apply { hint="https://…" }
        body.put(url,gap=8)
        val notice=label("",16,muted)
        fun send(key:String?) {
            val address=url.text.toString().trim()
            notice.text="…"
            Thread {
                val outcome=runCatching { Community.sync(applicationContext,address,key) }
                runOnUiThread {
                    notice.text=if(outcome.isSuccess) {
                        if(key==null) "✓  "+prefs.getStringSet("approved",emptySet())!!.size else "✓"
                    } else "✕  HTTPS · "+outcome.exceptionOrNull()?.javaClass?.simpleName
                }
            }.start()
        }
        body.put(button("↓ "+tr("community")) { send(null) },gap=10)
        body.put(button("↑ "+tr("sendReport")+" · SHA-256",tint,ink) {
            val key=Reputation.key(number.text.toString())
            if(key==null) update() else AlertDialog.Builder(ctx)
                .setMessage("Send this number’s hash to "+url.text+" for manual review? Phone hashes can be identified by guessing numbers.")
                .setPositiveButton(pack.yes) { _,_ -> send(key) }.setNegativeButton(pack.no,null).show()
        },gap=8)
        body.put(notice,gap=8)
    }

    @Deprecated("Platform activity results")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==42) { show("screen");return }
        if(requestCode!=43 || resultCode!=RESULT_OK) return
        val uri=data?.data ?: return
        val output=recordingOutput ?: return
        output.text=ui.tr("working")
        Whisper.importAudio(applicationContext,uri,ui.pack.code) { text ->
            runOnUiThread {
                if (!output.isAttachedToWindow) return@runOnUiThread
                val r=Analyzer.analyze(text)
                val msg=when {
                    text.isBlank() -> ui.tr("retry")
                    r.verdict==Verdict.SCAM -> ui.tr("danger")+" · "+ui.alertText(r)
                    r.context.isNotEmpty() -> ui.tr(r.context)+" "+ui.tr("verify")
                    else -> ui.pack.unsure
                }
                val redacted=text.replace(Regex("[0-9]{3,}"),"•••")
                output.text = listOf(msg, redacted).joinToString("\n")
            }
        }
    }

    private fun has(p: String) = checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED
    private fun refreshPermissions() = with(ui) {
        if (status==null && setupList==null) return@with
        val steps = mutableListOf<Triple<String,Boolean,()->Unit>>()
        fun permission(key: String,vararg ps: String) {
            steps.add(Triple(key,ps.all { has(it) }) {
                if (ps.any { !has(it) && prefsAsked(it) && !shouldShowRequestPermissionRationale(it) }) {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))
                } else {
                    ps.forEach { getPreferences(MODE_PRIVATE).edit().putBoolean(it,true).apply() }
                    requestPermissions(ps,1)
                }
            })
        }
        permission("mic",RECORD_AUDIO)
        permission("calls",READ_PHONE_STATE)
        if (Build.VERSION.SDK_INT>=33) permission("notify",POST_NOTIFICATIONS)
        permission("contacts",READ_CALL_LOG,READ_CONTACTS)
        steps.add(Triple("overlay",Settings.canDrawOverlays(ctx)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
        })
        val enabled = Settings.Secure.getString(contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        steps.add(Triple("access",enabled.split(':').any { it.startsWith("$packageName/") }) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        val count = steps.count { it.second }
        status?.apply {
            removeAllViews()
            val ok = count==steps.size
            val fg = if (ok) primary else brown
            val title = tr(if(ok) "ready" else "setup")
            background=shape(if(ok) tint else amber,14)
            pad(12,10); minimumHeight=dp(48)
            put(icon(if(ok) R.drawable.ic_logo else R.drawable.ic_info,fg),dp(22),dp(22))
            put(label(title,15,fg,true),0,WRAP,1f,9)
            put(label("$count / ${steps.size}",15,fg,true),WRAP,gap=6)
            put(icon(R.drawable.ic_next,fg),dp(17),dp(17),gap=4)
            action("$title $count / ${steps.size}") { show("settings") }
        }
        setupList?.apply {
            removeAllViews()
            for ((key,ok,run) in steps) put(box(true).apply {
                background=shape(if(ok)tint else amber,14)
                pad(12,12);minimumHeight=dp(54)
                val fg=if(ok) primary else brown
                put(label(if(ok)"✓" else "!",20,fg,true,true),dp(25))
                put(label(tr(key),16,fg,true),0,WRAP,1f,8)
                if(!ok) {
                    put(icon(R.drawable.ic_next,fg),dp(20),dp(20))
                    action(tr(key),run)
                }
            },gap=7)
        }
    }

    private fun prefsAsked(permission: String) = getPreferences(MODE_PRIVATE).getBoolean(permission,false)
    @Deprecated("Platform permissions")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==MIC && has(RECORD_AUDIO)) startPanel(false) else refreshPermissions()
    }

    companion object { private const val MIC = 10 }
}
