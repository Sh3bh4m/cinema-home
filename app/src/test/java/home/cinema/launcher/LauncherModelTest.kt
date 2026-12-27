package home.cinema.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherModelTest {
    private val installed = listOf("vlc", "netflix", "youtube", "shop")
    private val preferred = listOf("youtube", "netflix", "hotstar")

    @Test fun firstRunPinsPreferredInstalledAppsInOrder() {
        assertEquals(listOf("youtube", "netflix"), LauncherModel.firstRun(preferred).dock(installed))
    }

    @Test fun hiddenAppsLeaveDockAndAllApps() {
        val m = LauncherModel.firstRun(preferred).hide("netflix")
        assertEquals(listOf("youtube"), m.dock(installed))
        assertEquals(listOf("vlc", "youtube", "shop"), m.visible(installed))
        assertEquals(listOf("youtube", "netflix"), m.unhide("netflix").dock(installed))
    }

    @Test fun uninstalledAppKeepsItsSlotForReinstall() {
        val m = LauncherModel.firstRun(preferred)
        assertEquals(listOf("netflix"), m.dock(listOf("netflix")))
        assertEquals(listOf("youtube", "netflix", "hotstar"), m.dock(listOf("netflix", "hotstar", "youtube")))
    }

    @Test fun pinAppendsOnceAndUnpinRemoves() {
        val m = LauncherModel.firstRun(preferred).pin("vlc").pin("vlc")
        assertEquals(listOf("youtube", "netflix", "vlc"), m.dock(installed))
        assertEquals(listOf("netflix", "vlc"), m.unpin("youtube").dock(installed))
    }

    @Test fun moveSwapsWithVisibleNeighbourAndStopsAtEdges() {
        val m = LauncherModel.firstRun(preferred).pin("vlc") // hotstar not installed sits between
        assertEquals(listOf("youtube", "vlc", "netflix"), m.move("vlc", -1, installed).dock(installed))
        assertEquals(m.dock(installed), m.move("youtube", -1, installed).dock(installed))
        assertEquals(m.dock(installed), m.move("vlc", 1, installed).dock(installed))
    }

    @Test fun frequentRanksUnpinnedVisibleAppsByLaunches() {
        var m = LauncherModel.firstRun(preferred)
        repeat(3) { m = m.launched("shop") }
        m = m.launched("vlc").launched("youtube")
        assertEquals(listOf("shop", "vlc"), m.frequent(installed, 5))
        assertEquals(listOf("shop"), m.frequent(installed, 1))
        assertEquals(listOf("vlc"), m.hide("shop").frequent(installed, 5))
    }

    @Test fun survivesSaveAndLoad() {
        val m = LauncherModel.firstRun(preferred).hide("shop").launched("vlc").launched("vlc")
        assertEquals(m, LauncherModel.decode(m.encode()))
    }

    @Test fun emptyModelSurvivesSaveAndLoad() {
        val m = LauncherModel(emptyList(), emptySet(), emptyMap())
        assertEquals(m, LauncherModel.decode(m.encode()))
    }

    @Test fun firstRunHidesClutterUntilTheUserShowsIt() {
        val m = LauncherModel.firstRun(preferred, setOf("shop"))
        assertEquals(listOf("vlc", "netflix", "youtube"), m.visible(installed))
        assertEquals(installed, m.unhide("shop").visible(installed))
    }
}
