package home.cinema.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Shader
import android.widget.FrameLayout

/**
 * Frosted panel: draws the part of the pre-blurred wallpaper that lies behind it,
 * then a light tint and a hairline edge.
 */
class Glass(context: Context) : FrameLayout(context) {
    var backdrop: Bitmap? = null
        set(value) {
            field = value
            shader = value?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
            invalidate()
        }
    private var shader: BitmapShader? = null

    var style: DockStyle = DockStyle.FROSTED
        set(value) {
            field = value
            tint.color = if (value == DockStyle.SOLID) Color.argb(value.tint, 18, 24, 38) else Color.argb(value.tint, 205, 222, 255)
            blur.alpha = value.blur
            invalidate()
        }

    /** Darkens the backdrop to match a dimmed wallpaper. */
    var dimmed = false
        set(value) {
            field = value
            blur.colorFilter = if (value) PorterDuffColorFilter(Color.argb(Backdrop.DIM, 0, 0, 0), PorterDuff.Mode.SRC_ATOP) else null
            invalidate()
        }
    private val matrix = Matrix()
    private val rect = RectF()
    private val at = IntArray(2)
    private val blur = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(34, 205, 222, 255) }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1).toFloat()
        color = Color.argb(48, 255, 255, 255)
    }

    init {
        setWillNotDraw(false)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val corner = dp(30).toFloat()
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        val source = backdrop
        val s = shader
        if (source != null && s != null) {
            getLocationInWindow(at)
            matrix.setScale(
                rootView.width / source.width.toFloat(),
                rootView.height / source.height.toFloat(),
            )
            matrix.postTranslate(-at[0].toFloat(), -at[1].toFloat())
            s.setLocalMatrix(matrix)
            blur.shader = s
            canvas.drawRoundRect(rect, corner, corner, blur)
        }
        canvas.drawRoundRect(rect, corner, corner, tint)
        rect.inset(edge.strokeWidth / 2, edge.strokeWidth / 2)
        canvas.drawRoundRect(rect, corner, corner, edge)
    }
}
