package home.cinema.launcher

/** Which wallpaper to show. */
object Scenes {
    const val BLUE_HOUR = "bluehour"
    const val SUNRISE = "sunrise"
    const val DESERT = "desert"

    private val fromVersionOne = mapOf("dusk" to BLUE_HOUR, "dawn" to SUNRISE, "night" to DESERT)

    fun byTime(hour: Int) = when (hour) {
        in 5..10 -> SUNRISE
        in 11..18 -> BLUE_HOUR
        else -> DESERT
    }

    fun choose(stored: String?, available: List<String>, auto: Boolean, hour: Int): String {
        val wanted = if (auto) byTime(hour) else fromVersionOne[stored] ?: stored
        return if (wanted != null && wanted in available) wanted else BLUE_HOUR
    }
}
