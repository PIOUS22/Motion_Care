package com.motioncare.app.platform

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

data class OverlayModel(
    val title: String,
    val message: String,
    val detail: String,
    val leaveLabel: String,
    val continueLabel: String?,
    val graceSec: Int,
    val showStrict: Boolean,
)

/**
 * Full-screen warning/blocking layer. Uses TYPE_ACCESSIBILITY_OVERLAY, which an enabled
 * AccessibilityService may add WITHOUT the SYSTEM_ALERT_WINDOW permission.
 * Only one instance can exist at a time.
 */
class WarningOverlay(private val ctx: Context) {
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var root: View? = null
    private var timer: CountDownTimer? = null

    val isShowing: Boolean get() = root != null

    fun show(m: OverlayModel, onLeave: () -> Unit, onContinue: () -> Unit, onStrict: () -> Unit) {
        dismiss()
        val density = ctx.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        fun text(t: String, sp: Float, color: Int, bold: Boolean = false) = TextView(ctx).apply {
            text = t
            textSize = sp
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }

        fun button(label: String, fill: Int, fg: Int, click: () -> Unit) = Button(ctx).apply {
            text = label
            setTextColor(fg)
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(fill) }
            setOnClickListener { click() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
                .apply { topMargin = dp(12) }
        }

        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(48), dp(24), dp(32))
        }
        col.addView(text(m.title, 30f, 0xFFEF4444.toInt(), bold = true))
        col.addView(text(m.message, 20f, 0xFFFFFFFF.toInt()))
        col.addView(text(m.detail, 14f, 0xFF9AA7BF.toInt()))
        col.addView(button(m.leaveLabel, 0xFF3B82F6.toInt(), 0xFFFFFFFF.toInt(), onLeave))

        if (m.continueLabel != null) {
            val b = button(m.continueLabel, 0xFF1B2540.toInt(), 0xFFFFFFFF.toInt(), onContinue)
            if (m.graceSec > 0) {
                b.isEnabled = false
                b.alpha = 0.5f
                timer = object : CountDownTimer(m.graceSec * 1000L, 1000) {
                    override fun onTick(msLeft: Long) { b.text = "${m.continueLabel} (${msLeft / 1000 + 1})" }
                    override fun onFinish() { b.text = m.continueLabel; b.isEnabled = true; b.alpha = 1f }
                }.start()
            }
            col.addView(b)
        }
        if (m.showStrict) {
            col.addView(button("ENABLE STRICT MODE", 0xFF1B2540.toInt(), 0xFFEF4444.toInt(), onStrict))
        }

        val scroll = ScrollView(ctx).apply {
            setBackgroundColor(0xF20B1220.toInt())
            isFillViewport = true
            addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        )
        wm.addView(scroll, lp)
        root = scroll
    }

    fun dismiss() {
        timer?.cancel()
        timer = null
        root?.let { runCatching { wm.removeView(it) } }
        root = null
    }
}
