package home.cinema.launcher

/** Separable box blur on ARGB pixels. Used once per wallpaper to fake frosted glass. */
object Blur {
    fun box(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val line = IntArray(maxOf(width, height))
        for (y in 0 until height) pass(pixels, line, y * width, 1, width, radius)
        for (x in 0 until width) pass(pixels, line, x, width, height, radius)
    }

    private fun pass(px: IntArray, line: IntArray, start: Int, stride: Int, n: Int, radius: Int) {
        for (i in 0 until n) line[i] = px[start + i * stride]
        val window = radius * 2 + 1
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val c = line[i.coerceIn(0, n - 1)]
            r += c shr 16 and 0xFF
            g += c shr 8 and 0xFF
            b += c and 0xFF
        }
        for (i in 0 until n) {
            px[start + i * stride] =
                (0xFF shl 24) or (r / window shl 16) or (g / window shl 8) or (b / window)
            val add = line[(i + radius + 1).coerceAtMost(n - 1)]
            val drop = line[(i - radius).coerceAtLeast(0)]
            r += (add shr 16 and 0xFF) - (drop shr 16 and 0xFF)
            g += (add shr 8 and 0xFF) - (drop shr 8 and 0xFF)
            b += (add and 0xFF) - (drop and 0xFF)
        }
    }
}
