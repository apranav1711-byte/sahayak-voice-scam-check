package com.sahayak.scamguard

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Set-up screen: grant the permissions once, pick a language, save a family contact, try it. */
class MainActivity : Activity() {

    private val green = 0xFF0B5D3B.toInt()
    private val ink = 0xFF1B1B1B.toInt()
    private val grey = 0xFF5F6B66.toInt()

    private lateinit var setupBody: LinearLayout
    private lateinit var setupTitle: TextView
    private lateinit var langBody: LinearLayout
    private lateinit var resultCard: LinearLayout
    private lateinit var resultText: TextView
    private lateinit var resultWhy: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun rounded(color: Int, radius: Int = 20, stroke: Int? = null) = GradientDrawable().apply {
        cornerRadius = dp(radius).toFloat(); setColor(color); if (stroke != null) setStroke(dp(2), stroke)
    }

    private fun text(t: String, size: Float, bold: Boolean = false, color: Int = ink) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD)
    }

    /** A white rounded card with a heading. */
    private fun card(heading: String, parent: LinearLayout): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = rounded(Color.WHITE); elevation = dp(2).toFloat()
            setPadding(dp(18), dp(16), dp(18), dp(16))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) }
        }
        c.addView(text(heading, 18f, true).apply { setPadding(0, 0, 0, dp(8)) })
        parent.addView(c)
        return c
    }

    private fun bigButton(label: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; textSize = 17f; setTextColor(Color.WHITE); setTypeface(null, Typeface.BOLD)
        background = rounded(color, 14); stateListAnimator = null
        layoutParams = LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    private fun input(hint: String, value: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
        this.hint = hint; setText(value); inputType = type; textSize = 17f; setSingleLine()
        background = rounded(0xFFF1F6F3.toInt(), 12); setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(20), dp(16), dp(28)) }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = rounded(green, 24); setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        header.addView(text("🛡  Sahayak", 30f, true, Color.WHITE))
        header.addView(text("Scam-call protection in your language", 16f, false, 0xFFD7EBDF.toInt()).apply { setPadding(0, dp(4), 0, 0) })
        root.addView(header)

        // How it works
        val how = card("How it works", root)
        how.addView(text("1.  A stranger calls: a green circle appears\n2.  Tap it, then say or tap what they ask for\n3.  Sahayak warns you out loud: hang up", 16f, false, grey)
            .apply { setLineSpacing(0f, 1.25f) })

        // Setup
        val setup = card("Set up", root)
        setupTitle = text("", 14f, false, grey)
        setup.addView(setupTitle)
        setupBody = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        setup.addView(setupBody)

        // Language
        val lang = card("Your language", root)
        langBody = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lang.addView(langBody)

        // Family
        val fam = card("Family member to alert (optional)", root)
        val name = input("Name, e.g. Beta", Prefs.familyName(this))
        val number = input("Phone number", Prefs.familyNumber(this), InputType.TYPE_CLASS_PHONE)
        fam.addView(name); fam.addView(number)
        fam.addView(bigButton("Save", 0xFF455A64.toInt()) {
            Prefs.setFamily(this, name.text.toString().trim(), number.text.toString().trim())
            resultText.text = "Saved ✓"
        })

        // Try it
        val tryIt = card("Try it", root)
        tryIt.addView(bigButton("Show the green circle", green) {
            if (Settings.canDrawOverlays(this)) { BubbleService.show(this, test = true); moveTaskToBack(true) }
            else resultText.text = "Allow \"Display over other apps\" first."
        })
        val sample = input("Type or paste what the caller said", "Main bank se bol raha hoon, aapka KYC pending hai, account block ho jayega, abhi OTP batao")
            .apply { setSingleLine(false); minLines = 2 }
        tryIt.addView(sample)
        tryIt.addView(bigButton("Check this text", 0xFF1565C0.toInt()) { checkText(sample.text.toString()) })
        resultCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(14), dp(12), dp(14), dp(12)); visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) }
        }
        resultText = text("", 17f, true)
        resultWhy = text("", 14f, false, grey)
        resultCard.addView(resultText); resultCard.addView(resultWhy)
        tryIt.addView(resultCard)

        root.addView(text("Audio is never saved. Everything stays on this phone. Sahayak is a helper, not a guarantee: " +
            "never share an OTP, PIN or money on a call.", 13f, false, grey).apply { setPadding(dp(4), dp(16), dp(4), 0) })

        setContentView(ScrollView(this).apply { setBackgroundColor(0xFFF1F6F3.toInt()); addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refreshSetup(); refreshLangs()
    }

    private fun checkText(t: String) {
        val r = Analyzer.analyze(t)
        val pack = Prefs.lang(this)
        val (msg, bg, border) = when (r.verdict) {
            Verdict.SCAM -> Triple("🚨 " + pack.scam, 0xFFFFEBEE.toInt(), 0xFFC62828.toInt())
            Verdict.UNSURE -> Triple("❓ " + pack.unsure, 0xFFFFF8E1.toInt(), 0xFFB26A00.toInt())
            Verdict.SAFE -> Triple("✅ " + pack.safe, 0xFFE8F5E9.toInt(), 0xFF2E7D32.toInt())
            Verdict.LISTENING -> Triple("Type a little more, please.", Color.WHITE, 0xFFB0BEC5.toInt())
        }
        resultCard.background = rounded(bg, 14, border)
        resultText.text = msg
        resultWhy.text = r.signals.joinToString("\n") { "•  " + it.label }
        resultCard.visibility = View.VISIBLE
    }

    private fun a11yEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.contains("$packageName/")
    }

    private data class Step(val label: String, val ok: Boolean, val action: () -> Unit)

    private fun refreshSetup() {
        val steps = ArrayList<Step>()
        steps += Step("Microphone", has(Manifest.permission.RECORD_AUDIO)) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
        steps += Step("Know when a call comes", has(Manifest.permission.READ_PHONE_STATE)) { requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), 2) }
        if (Build.VERSION.SDK_INT >= 33)
            steps += Step("Notifications", has(Manifest.permission.POST_NOTIFICATIONS)) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3) }
        steps += Step("Know who calls (skips saved contacts)",
            has(Manifest.permission.READ_CALL_LOG) && has(Manifest.permission.READ_CONTACTS)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS), 4)
        }
        steps += Step("Show the circle over calls", Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        steps += Step("Keep the mic open during calls\n(Accessibility → Sahayak → On)", a11yEnabled()) {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        val done = steps.count { it.ok }
        setupTitle.text = if (done == steps.size) "All set ✓  You are protected." else "$done of ${steps.size} done. Tap a red item."
        setupBody.removeAllViews()
        for (s in steps) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = rounded(if (s.ok) 0xFFE8F5E9.toInt() else 0xFFFFEBEE.toInt(), 14)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
                if (!s.ok) setOnClickListener { s.action() }
            }
            row.addView(text(if (s.ok) "✅" else "⭕", 20f))
            row.addView(text(s.label, 16f, false, ink).apply {
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) }
            })
            if (!s.ok) row.addView(text("Allow", 15f, true, 0xFFC62828.toInt()))
            setupBody.addView(row)
        }
    }

    private fun refreshLangs() {
        langBody.removeAllViews()
        val current = Prefs.lang(this).code
        for (chunk in Messages.all.chunked(3)) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (p in chunk) {
                val on = p.code == current
                r.addView(Button(this).apply {
                    text = p.name; isAllCaps = false; textSize = 16f; stateListAnimator = null
                    setTextColor(if (on) Color.WHITE else green)
                    background = rounded(if (on) green else Color.WHITE, 14, green)
                    layoutParams = LinearLayout.LayoutParams(0, dp(50), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                    setOnClickListener { Prefs.setLang(this@MainActivity, p.code); refreshLangs() }
                })
            }
            langBody.addView(r)
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshSetup()
    }
}
