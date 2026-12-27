package home.cinema.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.TextUtils
import java.io.File

/**
 * Each app's own banner, rounded and sized for a tile. Reading another app's resources
 * is slow on this stick, so the result is kept on disk until that app is updated.
 */
class TileArt(private val context: Context, private val catalog: AppCatalog) {
    private val folder = File(context.cacheDir, "tiles")
    private val inMemory = HashMap<String, Bitmap>()

    fun of(app: App, widthDp: Int): Bitmap {
        val width = context.dp(widthDp)
        val height = width * 9 / 16
        val stamp = runCatching { context.packageManager.getPackageInfo(app.id, 0).lastUpdateTime }.getOrDefault(0L)
        val name = "${app.id}-$stamp-$width.png"
        inMemory[name]?.let { return it }

        val file = File(folder, name)
        // HARDWARE bitmaps live in graphics memory only, not also in the app's own heap.
        val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.HARDWARE }
        val saved = if (file.exists()) BitmapFactory.decodeFile(file.path, options) else null
        val art = saved ?: render(catalog.banner(app), catalog.icon(app), app.label, width, height).let { drawn ->
            runCatching {
                folder.mkdirs()
                file.outputStream().use { drawn.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            drawn.copy(Bitmap.Config.HARDWARE, false).also { drawn.recycle() }
        }
        inMemory[name] = art
        return art
    }

    private fun render(banner: Drawable?, icon: Drawable?, label: String, width: Int, height: Int): Bitmap {
        val flat = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(flat)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        fill.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            Color.rgb(44, 50, 64), Color.rgb(20, 23, 31), Shader.TileMode.CLAMP,
        )
        canvas.drawPaint(fill)
        if (banner != null) {
            // Centre-crop so banners of any shape fill the tile without stretching.
            val w = banner.intrinsicWidth.takeIf { it > 0 } ?: width
            val h = banner.intrinsicHeight.takeIf { it > 0 } ?: height
            val scale = maxOf(width / w.toFloat(), height / h.toFloat())
            val dw = (w * scale).toInt()
            val dh = (h * scale).toInt()
            banner.setBounds((width - dw) / 2, (height - dh) / 2, (width + dw) / 2, (height + dh) / 2)
            banner.draw(canvas)
        } else {
            val size = height / 2
            val top = height / 8
            icon?.setBounds((width - size) / 2, top, (width + size) / 2, top + size)
            icon?.draw(canvas)
            val text = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = height * 0.15f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            val short = TextUtils.ellipsize(label, text, width * 0.9f, TextUtils.TruncateAt.END)
            canvas.drawText(short.toString(), width / 2f, height * 0.85f, text)
        }
        val rounded = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG)
        mask.shader = BitmapShader(flat, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val radius = height * 0.16f
        Canvas(rounded).drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, mask)
        flat.recycle()
        return rounded
    }
}
