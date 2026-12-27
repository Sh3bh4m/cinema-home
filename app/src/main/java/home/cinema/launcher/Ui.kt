package home.cinema.launcher

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView

fun View.dp(value: Int): Int = context.dp(value)
fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.text(content: CharSequence, size: Float, alpha: Int = 255): TextView = TextView(this).apply {
    text = content
    textSize = size
    setTextColor(Color.argb(alpha, 255, 255, 255))
    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), Color.argb(110, 0, 0, 0))
    includeFontPadding = false
}

fun rounded(fill: Int, radius: Float) = GradientDrawable().apply {
    setColor(fill)
    cornerRadius = radius
}

/** A focusable pill that turns solid white when selected. Used in menus and settings. */
fun Context.row(label: String, onClick: () -> Unit): TextView = text(label, 16f).apply {
    isFocusable = true
    isClickable = true
    defaultFocusHighlightEnabled = false
    setPadding(dp(18), dp(11), dp(18), dp(11))
    val corner = dp(10).toFloat()
    background = rounded(Color.TRANSPARENT, corner)
    setOnFocusChangeListener { view, focused ->
        view.background = rounded(if (focused) Color.WHITE else Color.TRANSPARENT, corner)
        setTextColor(if (focused) Color.rgb(16, 22, 34) else Color.WHITE)
        if (focused) setShadowLayer(0f, 0f, 0f, 0) else setShadowLayer(dp(3).toFloat(), 0f, dp(1).toFloat(), Color.argb(110, 0, 0, 0))
    }
    setOnClickListener { onClick() }
}
