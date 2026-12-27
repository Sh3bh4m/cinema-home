package home.cinema.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** A wallpaper: one of the built-in pictures, or the user's own photo in the app's folder. */
class Backdrop(val key: String, val name: String, private val picture: Int, private val blur: Int, val file: File?) {

    private fun decode(context: Context, resource: Int, options: BitmapFactory.Options): Bitmap? =
        if (file != null) BitmapFactory.decodeFile(file.path, options)
        else BitmapFactory.decodeResource(context.resources, resource, options)

    private fun options(sample: Int, hardware: Boolean) = BitmapFactory.Options().apply {
        inScaled = false
        inSampleSize = sample
        if (hardware) inPreferredConfig = Bitmap.Config.HARDWARE
    }

    /** Full-screen picture, held in graphics memory only. */
    fun full(context: Context): Bitmap? = decode(context, picture, options(1, true))

    /** A small copy for the picker. */
    fun thumbnail(context: Context): Bitmap? = decode(context, picture, options(8, true))

    /** The blurred copy behind the glass: pre-rendered for built-ins, computed once for photos. */
    fun blurred(context: Context): Bitmap? {
        if (file == null) return BitmapFactory.decodeResource(context.resources, blur, options(1, false))
        val cached = File(context.cacheDir, "blur-${file.name}-${file.lastModified()}.png")
        if (cached.exists()) return BitmapFactory.decodeFile(cached.path)
        val decoded = decode(context, picture, options(8, false)) ?: return null
        val small = Bitmap.createScaledBitmap(decoded, 240, 135, true)
        val pixels = IntArray(240 * 135)
        small.getPixels(pixels, 0, 240, 0, 0, 240, 135)
        repeat(3) { Blur.box(pixels, 240, 135, 4) }
        val result = Bitmap.createBitmap(pixels, 240, 135, Bitmap.Config.ARGB_8888)
        runCatching { cached.outputStream().use { result.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        return result
    }

    companion object {
        /** Opacity of the black laid over the picture when night dimming applies. */
        const val DIM = 96

        fun folder(context: Context): File? = context.getExternalFilesDir("wallpapers")

        private val builtIn = listOf(
            Backdrop(Scenes.BLUE_HOUR, "Blue Hour Mountains", R.drawable.wall_bluehour, R.drawable.blur_bluehour, null),
            Backdrop(Scenes.SUNRISE, "Sunrise Coast", R.drawable.wall_sunrise, R.drawable.blur_sunrise, null),
            Backdrop(Scenes.DESERT, "Midnight Desert", R.drawable.wall_desert, R.drawable.blur_desert, null),
        )

        fun all(context: Context): List<Backdrop> {
            val own = folder(context)?.listFiles()
                ?.filter { it.extension.lowercase() in PhotoImport.EXTENSIONS }
                ?.sorted()
                ?.map { Backdrop("file:${it.name}", it.nameWithoutExtension, 0, 0, it) }
                ?: emptyList()
            return builtIn + own
        }

        /** The built-ins alone, for showing the first frame without listing any folder. */
        fun builtIn(key: String): Backdrop? = builtIn.firstOrNull { it.key == key }
    }
}
