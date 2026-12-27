package home.cinema.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Environment
import java.io.File

/** Copies a photo from shared storage into the wallpaper folder, cropped and sized for the screen. */
object PhotoImport {
    val EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

    fun candidates(): List<File> =
        listOf(Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DOWNLOADS, Environment.DIRECTORY_DCIM)
            .flatMap { name ->
                Environment.getExternalStoragePublicDirectory(name).walkTopDown().maxDepth(2)
                    .filter { it.isFile && it.extension.lowercase() in EXTENSIONS }.toList()
            }
            .sortedByDescending { it.lastModified() }
            .take(30)

    /** Returns the new file, or null if the photo could not be read. */
    fun copy(context: Context, source: File): File? {
        val folder = Backdrop.folder(context) ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0) return null
        val options = BitmapFactory.Options().apply { inSampleSize = Crop.sampleSize(bounds.outWidth, bounds.outHeight) }
        val decoded = BitmapFactory.decodeFile(source.path, options) ?: return null

        // Phones store portraits sideways and note the turn in the file.
        val turn = runCatching {
            when (ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)
        val upright = if (turn == 0f) decoded else
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, Matrix().apply { postRotate(turn) }, true)

        val part = Crop.to16x9(upright.width, upright.height)
        val cut = Bitmap.createBitmap(upright, part.x, part.y, part.width, part.height)
        val sized = Bitmap.createScaledBitmap(cut, 1920, 1080, true)
        val target = File(folder, "${source.nameWithoutExtension}.jpg")
        return runCatching {
            target.outputStream().use { sized.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            target
        }.getOrNull()
    }
}
