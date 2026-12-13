package com.sahayak.scamguard

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import kotlin.math.*

const val FULL = -1
const val WRAP = -2
fun color(hex: String) = Color.parseColor("#$hex")

class Design(val ctx: Context) {
    val pack = Prefs.lang(ctx)
    private val strings = ctx.assets.open("ui.json").bufferedReader().use { JSONObject(it.readText()).getJSONObject(pack.code) }
    fun tr(key: String) = strings.getString(key)
    val dark = Prefs.dark(ctx)
    fun shade(light: String, night: String) = color(if (dark) night else light)
    val base = shade("F9FCFA","10132F")
    val ink = shade("103A34","FAF9FF")
    val muted = shade("45675F","C1C3E0")
    val primary = shade("006B54","B4ADFF")
    val tint = shade("DEF4E8","292E59")
    val paper = shade("FFFFFF","1C2044")
    val line = shade("D6E6DF","393D61")
    val red = shade("B41D32","FFB8BD")
    val amber = shade("FFF1D4","352C42")
    val brown = shade("734713","FFDA9B")

    fun dp(n: Int) = (n * ctx.resources.displayMetrics.density).roundToInt()
    fun shape(fill: Int, radius: Int = 18, border: Int? = null) = GradientDrawable().apply {
        cornerRadius = dp(radius).toFloat()
        setColor(fill)
        if (border != null) setStroke(dp(1), border)
    }
    fun box(horizontal: Boolean = false) = LinearLayout(ctx).apply {
        orientation = if (horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        gravity = Gravity.CENTER_VERTICAL
    }
    fun View.pad(x: Int, y: Int = x) = setPadding(dp(x), dp(y), dp(x), dp(y))
    fun LinearLayout.put(v: View, w: Int = FULL, h: Int = WRAP, weight: Float = 0f, gap: Int = 0) {
        addView(v, LinearLayout.LayoutParams(w,h,weight).apply {
            if (orientation == LinearLayout.HORIZONTAL) marginStart = dp(gap) else topMargin = dp(gap)
        })
    }
    fun label(s: String, size: Int = 17, fg: Int = ink, bold: Boolean = false, center: Boolean = false) = TextView(ctx).apply {
        text = s
        textSize = size.toFloat()
        setTextColor(fg)
        typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        gravity = if (center) Gravity.CENTER else Gravity.CENTER_VERTICAL
    }
    fun icon(id: Int, fg: Int = primary, size: Int = 24) = ImageView(ctx).apply {
        setImageResource(id)
        setColorFilter(fg)
        minimumHeight = dp(size)
        minimumWidth = dp(size)
        scaleType = ImageView.ScaleType.FIT_CENTER
    }
    fun View.action(title: String, run: () -> Unit) {
        contentDescription = title
        isFocusable = true
        setOnClickListener { run() }
        val a = ctx.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
        foreground = a.getDrawable(0)
        a.recycle()
    }
    fun button(title: String, bg: Int = primary, fg: Int = base, res: Int = 0, run: () -> Unit) = box(true).apply {
        gravity = Gravity.CENTER
        background = shape(bg,16)
        pad(10,9)
        minimumHeight = dp(52)
        if (res != 0) put(icon(res,fg),dp(23),dp(23))
        put(label(title,17,fg,true,true),WRAP,gap=if(res==0) 0 else 8)
        action(title, run)
    }
    fun brand() = box(true).apply {
        put(icon(R.drawable.ic_logo),dp(33),dp(33))
        put(label(if (pack.code=="hi" || pack.code=="mr") "सहायक" else "Sahayak",23,ink,true),WRAP,gap=6)
    }
    fun signalName(signal: Signal) = when(signal.code) {
        "sensitive" -> "OTP / PIN"
        "kyc" -> "KYC"
        "reported" -> tr("threat")
        "demand" -> tr("money")
        else -> tr(signal.code)
    }

    fun alertText(result: Result): String {
        val codes = result.signals.map { it.code }
        val advice = when {
            "qrRefund" in codes -> "qrAdvice"
            "financialScreen" in codes -> "screenAdvice"
            "forcedTransfer" in codes -> "pay"
            "sensitive" in codes -> "saveCode"
            "remote" in codes || "link" in codes -> "open"
            "demand" in codes || "money" in codes || "prize" in codes || "loan" in codes -> "pay"
            "reported" in codes || "threat" in codes || "digitalArrest" in codes -> "fear"
            else -> "neutral"
        }
        return tr(advice)
    }
}

/** Draw the idle voice button without sampling the microphone. */
class VoiceButton(context: Context, private val design: Design) : View(context) {
    constructor(context: Context) : this(context, Design(context))
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mic = context.getDrawable(R.drawable.ic_mic)!!.mutate().apply { setTint(design.base) }
    private val wave = Path()
    override fun onDraw(canvas: Canvas) {
        val r = min(height * .49f, width * .34f)
        val x = width / 2f
        val y = height / 2f
        val phase = android.os.SystemClock.uptimeMillis() / 900f
        paint.style = Paint.Style.FILL
        paint.color = design.primary
        for (k in 0..2) {
            paint.alpha = 14 + k * 13
            canvas.drawCircle(x,y,r*(1f-.15f*k),paint)
        }
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        if (design.dark) {
            paint.strokeWidth = r*.008f
            for (j in 0..22) {
                wave.rewind()
                paint.alpha = 95+j*5
                for (n in 0..120) {
                    val u = n/120f
                    val v = y+r*(.42f*sin(u*8+phase+j*.08f)+.18f*cos(u*13-phase+j*.05f)+(j-11)*.021f)
                    if (n==0) wave.moveTo(0f,v) else wave.lineTo(width*u,v)
                }
                canvas.drawPath(wave,paint)
            }
        } else {
            paint.strokeWidth = r*.024f
            for (j in 0..66) {
                val u = j/66f
                val h = r*(.016f+.16f*abs(sin(j*.52f+phase)*cos(j*.12f-phase)))
                paint.alpha = (44+170*sin(u*3.14f)).toInt()
                canvas.drawLine(width*u,y-h,width*u,y+h,paint)
            }
        }
        paint.style = Paint.Style.FILL
        paint.alpha = 255
        canvas.drawCircle(x,y,r*.54f,paint)
        val d = (r*.23f).toInt()
        mic.setBounds(x.toInt()-d,y.toInt()-d,x.toInt()+d,y.toInt()+d)
        mic.draw(canvas)
        if (isShown && android.animation.ValueAnimator.areAnimatorsEnabled()) postInvalidateDelayed(48)
    }
}
