package home.cinema.launcher

/**
 * What the user has chosen: dock order, hidden apps and launch counts.
 * Apps are identified by package name. Immutable; every change returns a copy.
 */
data class LauncherModel(
    val pinned: List<String>,
    val hidden: Set<String>,
    val launches: Map<String, Int>,
) {
    fun dock(installed: List<String>): List<String> =
        pinned.filter { it in installed && it !in hidden }

    fun visible(installed: List<String>): List<String> = installed.filter { it !in hidden }

    fun frequent(installed: List<String>, limit: Int): List<String> =
        visible(installed)
            .filter { it !in pinned && (launches[it] ?: 0) > 0 }
            .sortedByDescending { launches[it] }
            .take(limit)

    fun pin(id: String) = if (id in pinned) this else copy(pinned = pinned + id)
    fun unpin(id: String) = copy(pinned = pinned - id)
    fun hide(id: String) = copy(hidden = hidden + id)
    fun unhide(id: String) = copy(hidden = hidden - id)
    fun launched(id: String) = copy(launches = launches + (id to (launches[id] ?: 0) + 1))

    /** Swaps [id] with its neighbour on the dock; [step] is -1 (left) or 1 (right). */
    fun move(id: String, step: Int, installed: List<String>): LauncherModel {
        val shown = dock(installed)
        val at = shown.indexOf(id)
        val other = shown.getOrNull(at + step)
        if (at < 0 || other == null) return this
        return copy(pinned = pinned.map { if (it == id) other else if (it == other) id else it })
    }

    // Package names cannot contain ',', '=' or newlines, so plain text is enough.
    fun encode(): String = listOf(
        pinned.joinToString(","),
        hidden.joinToString(","),
        launches.entries.joinToString(",") { "${it.key}=${it.value}" },
    ).joinToString("\n")

    companion object {
        fun firstRun(preferred: List<String>, hidden: Set<String> = emptySet()) =
            LauncherModel(preferred, hidden, emptyMap())

        fun decode(text: String): LauncherModel {
            val lines = text.split("\n")
            fun items(i: Int) = lines.getOrElse(i) { "" }.split(",").filter { it.isNotEmpty() }
            val counts = items(2).mapNotNull {
                val count = it.substringAfter('=', "").toIntOrNull() ?: return@mapNotNull null
                it.substringBefore('=') to count
            }.toMap()
            return LauncherModel(items(0), items(1).toSet(), counts)
        }
    }
}
