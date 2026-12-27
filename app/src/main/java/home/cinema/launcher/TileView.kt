package home.cinema.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageView

/**
 * One app tile: shadow and glow, artwork, and focus ring as separate layers. Focus changes
 * animate only scale and opacity, which the render thread does without redrawing anything.
 */
class TileView(context: Context, tileWidthDp: Int) : FrameLayout(context) {
    private val tileW = dp(tileWidthDp)
    private val tileH = tileW * 9 / 16
    private val pad = dp(10)
    private val radius = tileH * 0.16f
    private val glow = still().apply { alpha = 0f }
    private val art = still()
    private val ring = object : View(context) {
        override fun hasOverlappingRendering() = false
    }.apply { alpha = 0f }

    init {
        isFocusable = true
        isClickable = true
        defaultFocusHighlightEnabled = false
        clipChildren = false
        clipToPadding = false
        addView(glow, LayoutParams(tileW + pad * 2, tileH + pad * 2))
        addView(art, LayoutParams(tileW, tileH).apply { setMargins(pad, pad, 0, 0) })
        val line = dp(2)
        ring.background = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(line, Color.argb(235, 255, 255, 255))
            cornerRadius = radius + line
        }
        addView(ring, LayoutParams(tileW + line * 2, tileH + line * 2).apply { setMargins(pad - line, pad - line, 0, 0) })
    }

    private fun still() = object : ImageView(context) {
        override fun hasOverlappingRendering() = false
    }

    fun setArt(bitmap: Bitmap, label: String) {
        art.setImageBitmap(bitmap)
        contentDescription = label
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) = super.onMeasure(
        MeasureSpec.makeMeasureSpec(tileW + pad * 2, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(tileH + pad * 2, MeasureSpec.EXACTLY),
    )

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previous: android.graphics.Rect?) {
        super.onFocusChanged(gainFocus, direction, previous)
        if (gainFocus) glow.setImageBitmap(glowBitmap())
        val scale = if (gainFocus) 1.13f else 1f
        val shown = if (gainFocus) 1f else 0f
        animate().scaleX(scale).scaleY(scale).setDuration(170).setInterpolator(EASE).start()
        glow.animate().alpha(shown).setDuration(170).start()
        ring.animate().alpha(shown).setDuration(170).start()
    }

    /** A dropped shadow below and a soft halo around. Drawn once per tile size, when first needed. */
    private fun glowBitmap(): Bitmap = glowCache.getOrPut(tileW) {
        val bitmap = Bitmap.createBitmap(tileW + pad * 2, tileH + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val soft = Paint(Paint.ANTI_ALIAS_FLAG)
        val tile = RectF(pad.toFloat(), pad.toFloat(), (pad + tileW).toFloat(), (pad + tileH).toFloat())
        soft.maskFilter = BlurMaskFilter(pad * 0.55f, BlurMaskFilter.Blur.NORMAL)
        soft.color = Color.argb(150, 0, 0, 0)
        canvas.drawRoundRect(RectF(tile).apply { offset(0f, pad * 0.45f) }, radius, radius, soft)
        soft.maskFilter = BlurMaskFilter(pad * 0.65f, BlurMaskFilter.Blur.NORMAL)
        soft.color = Color.argb(120, 220, 235, 255)
        canvas.drawRoundRect(tile, radius, radius, soft)
        bitmap.copy(Bitmap.Config.HARDWARE, false).also { bitmap.recycle() }
    }

    private companion object {
        val glowCache = HashMap<Int, Bitmap>()
        val EASE = PathInterpolator(0.2f, 0f, 0f, 1f)
    }
}
