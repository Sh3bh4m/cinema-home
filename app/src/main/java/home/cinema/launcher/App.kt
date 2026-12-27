package home.cinema.launcher

data class App(val id: String, val label: String, val activity: String)

/**
 * The installed-app list as saved text. Asking the system takes about a second on this
 * stick, so the launcher draws from the saved copy and checks for changes afterwards.
 */
object AppList {
    fun encode(apps: List<App>): String = apps.joinToString("\n") {
        "${it.id}\t${it.activity}\t${it.label.replace('\t', ' ').replace('\n', ' ')}"
    }

    fun decode(text: String): List<App> = text.split("\n").mapNotNull {
        val parts = it.split("\t")
        if (parts.size == 3) App(parts[0], parts[2], parts[1]) else null
    }
}
