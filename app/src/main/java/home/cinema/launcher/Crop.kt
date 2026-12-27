package home.cinema.launcher

/** The centred 16:9 part of a photo, and how far it can be shrunk while decoding. */
data class Crop(val x: Int, val y: Int, val width: Int, val height: Int) {
    companion object {
        fun to16x9(width: Int, height: Int): Crop =
            if (width * 9 > height * 16) {
                val w = height * 16 / 9
                Crop((width - w) / 2, 0, w, height)
            } else {
                val h = width * 9 / 16
                Crop(0, (height - h) / 2, width, h)
            }

        /** Largest power of two that still leaves at least 1920x1080 after cropping. */
        fun sampleSize(width: Int, height: Int): Int {
            val part = to16x9(width, height)
            var sample = 1
            while (part.width / (sample * 2) >= 1920 && part.height / (sample * 2) >= 1080) sample *= 2
            return sample
        }
    }
}
