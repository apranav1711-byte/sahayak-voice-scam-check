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
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Set-up screen: grant the 4 permissions once, pick a language, save a family contact. */
class MainActivity : Activity() {

    private lateinit var checklist: LinearLayout
    private lateinit var langRow: LinearLayout
    private lateinit var result: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun has(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    private fun text(t: String, size: Float, bold: Boolean = false, color: Int = 0xFF1B1B1B.toInt()) =
        TextView(this).apply {
            text = t; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun button(t: String, color: Int, onClick: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 16f; setTextColor(Color.WHITE)
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(color) }
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply { topMargin = dp(8) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(24), dp(18), dp(24)) }

        root.addView(text("🛡 Sahayak", 30f, true, 0xFF0B5D3B.toInt()))
        root.addView(text("When an unknown call comes, a green circle appears. Tap it if the caller sounds like a scam. " +
            "Sahayak listens and warns you out loud, in your language.", 16f))

        root.addView(text("1. Allow these (one time)", 18f, true))
        checklist = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(checklist)

        root.addView(text("2. Your language", 18f, true))
        langRow = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(langRow)

        root.addView(text("3. Family member to alert (optional)", 18f, true))
        val name = EditText(this).apply { hint = "Name (e.g. Beta)"; setText(Prefs.familyName(this@MainActivity)) }
        val number = EditText(this).apply {
            hint = "Phone with country code, e.g. 919876543210"; inputType = InputType.TYPE_CLASS_PHONE
            setText(Prefs.familyNumber(this@MainActivity))
        }
        root.addView(name); root.addView(number)
        root.addView(button("Save family contact", 0xFF455A64.toInt()) {
            Prefs.setFamily(this, name.text.toString().trim(), number.text.toString().trim()); result.text = "Saved ✓"
        })

        root.addView(text("4. Try it now", 18f, true))
        root.addView(button("Show the green circle now", 0xFF0B5D3B.toInt()) {
            if (Settings.canDrawOverlays(this)) { BubbleService.show(this); moveTaskToBack(true) }
            else result.text = "Allow \"Display over other apps\" first."
        })
        val sample = EditText(this).apply {
            hint = "Type or paste an SMS / what the caller said"
            setText("Main bank se bol raha hoon, aapka KYC pending hai, account block ho jayega, abhi OTP batao")
        }
        root.addView(sample)
        root.addView(button("Check this text", 0xFF1565C0.toInt()) {
            val r = Analyzer.analyze(sample.text.toString())
            val pack = Prefs.lang(this)
            result.text = when (r.verdict) {
                Verdict.SCAM -> "🚨 " + pack.scam
                Verdict.UNSURE -> "❓ " + pack.unsure
                Verdict.SAFE -> "✅ " + pack.safe
                Verdict.LISTENING -> "…"
            } + "\n" + r.signals.joinToString("\n") { "• " + it.label }
        })
        result = text("", 17f).also { it.setPadding(0, dp(10), 0, dp(10)) }
        root.addView(result)
        root.addView(text("Audio is never saved. Everything stays on this phone. Sahayak is a helper, not a guarantee: " +
            "never share OTP, PIN or money on a call.", 13f, false, 0xFF666666.toInt()))

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refreshChecklist(); refreshLangs()
    }

    private fun refreshChecklist() {
        checklist.removeAllViews()
        val items = ArrayList<Triple<String, Boolean, () -> Unit>>()
        items += Triple("Microphone", has(Manifest.permission.RECORD_AUDIO)) { requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1) }
        items += Triple("Know when a call comes", has(Manifest.permission.READ_PHONE_STATE)) { requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), 2) }
        if (Build.VERSION.SDK_INT >= 33)
            items += Triple("Notifications", has(Manifest.permission.POST_NOTIFICATIONS)) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3) }
        items += Triple("Display over other apps (the circle)", Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        for ((label, ok, action) in items) {
            checklist.addView(
                if (ok) text("✅  $label", 16f, false, 0xFF2E7D32.toInt())
                else button("Allow: $label", 0xFFC62828.toInt(), action),
            )
        }
    }

    private fun refreshLangs() {
        langRow.removeAllViews()
        val current = Prefs.lang(this).code
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.START }
        val rows = Messages.all.chunked(3)
        for (chunk in rows) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (p in chunk) {
                r.addView(Button(this).apply {
                    text = p.name; isAllCaps = false; textSize = 16f
                    setTextColor(if (p.code == current) Color.WHITE else 0xFF0B5D3B.toInt())
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(if (p.code == current) 0xFF0B5D3B.toInt() else Color.WHITE)
                        setStroke(dp(2), 0xFF0B5D3B.toInt())
                    }
                    layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
                    setOnClickListener { Prefs.setLang(this@MainActivity, p.code); refreshLangs() }
                })
            }
            langRow.addView(r)
        }
        row.visibility = View.GONE
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshChecklist()
    }
}
