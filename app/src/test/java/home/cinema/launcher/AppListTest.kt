package home.cinema.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListTest {
    private val apps = listOf(
        App("com.netflix.ninja", "Netflix", "com.netflix.ninja.MainActivity"),
        App("odd.app", "Name\twith a tab\nand a newline", "odd.app.Main"),
    )

    @Test fun savedListLoadsBackInOrder() {
        val loaded = AppList.decode(AppList.encode(apps))
        assertEquals(apps.map { it.id to it.activity }, loaded.map { it.id to it.activity })
        assertEquals("Netflix", loaded[0].label)
        assertEquals("Name with a tab and a newline", loaded[1].label)
    }

    @Test fun nothingOrGarbageSavedMeansEmpty() {
        assertEquals(emptyList<App>(), AppList.decode(""))
        assertEquals(emptyList<App>(), AppList.decode("not a saved list"))
    }
}
