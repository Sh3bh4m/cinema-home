package home.cinema.launcher

enum class DockSize(val label: String, val tileDp: Int) { SMALL("Small", 112), MEDIUM("Medium", 132), LARGE("Large", 140) }

/** Alpha of the tint over the blurred wallpaper, and of the blur itself. */
enum class DockStyle(val label: String, val tint: Int, val blur: Int) {
    CLEAR("Clear", 14, 120), FROSTED("Frosted", 34, 255), SOLID("Solid", 190, 255)
}

enum class DockPosition(val label: String, val bottomDp: Int) { BOTTOM("Bottom", 74), RAISED("Raised", 150) }

enum class Dimming(val label: String) {
    OFF("Off"), NIGHT("At night"), ALWAYS("Always");

    fun applies(hour: Int) = this == ALWAYS || (this == NIGHT && (hour >= 19 || hour < 6))
}

enum class ClockFormat(val label: String) { SYSTEM("Fire TV setting"), H12("12 hour"), H24("24 hour") }

/** The next value, wrapping round. Settings rows cycle through their choices with this. */
inline fun <reified T : Enum<T>> T.next(): T = enumValues<T>().let { it[(ordinal + 1) % it.size] }

data class Appearance(
    val size: DockSize = DockSize.MEDIUM,
    val style: DockStyle = DockStyle.FROSTED,
    val position: DockPosition = DockPosition.BOTTOM,
    val dimming: Dimming = Dimming.OFF,
    val clock: ClockFormat = ClockFormat.SYSTEM,
    val showClock: Boolean = true,
) {
    fun save(): Map<String, String> = mapOf(
        "dockSize" to size.name,
        "dockStyle" to style.name,
        "dockPosition" to position.name,
        "dimming" to dimming.name,
        "clockFormat" to clock.name,
        "showClock" to showClock.toString(),
    )

    companion object {
        fun load(read: (String) -> String?): Appearance {
            val d = Appearance()
            return Appearance(
                of(read("dockSize"), d.size),
                of(read("dockStyle"), d.style),
                of(read("dockPosition"), d.position),
                of(read("dimming"), d.dimming),
                of(read("clockFormat"), d.clock),
                read("showClock") != "false",
            )
        }

        private inline fun <reified T : Enum<T>> of(name: String?, fallback: T): T =
            enumValues<T>().firstOrNull { it.name == name } ?: fallback
    }
}
