package home.cinema.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceTest {
    @Test fun nothingStoredLooksLikeVersionOne() {
        val a = Appearance.load { null }
        assertEquals(DockSize.MEDIUM, a.size)
        assertEquals(DockStyle.FROSTED, a.style)
        assertEquals(DockPosition.BOTTOM, a.position)
        assertEquals(Dimming.OFF, a.dimming)
        assertEquals(ClockFormat.SYSTEM, a.clock)
        assertEquals(true, a.showClock)
    }

    @Test fun savedValuesLoadBack() {
        val a = Appearance(DockSize.LARGE, DockStyle.CLEAR, DockPosition.RAISED, Dimming.NIGHT, ClockFormat.H24, false)
        val stored = a.save()
        assertEquals(a, Appearance.load { stored[it] })
    }

    @Test fun unknownStoredValueFallsBackToDefault() {
        assertEquals(DockSize.MEDIUM, Appearance.load { "HUGE" }.size)
    }

    @Test fun choicesCycleBackToTheStart() {
        assertEquals(DockSize.LARGE, DockSize.MEDIUM.next())
        assertEquals(DockSize.SMALL, DockSize.LARGE.next())
        assertEquals(Dimming.OFF, Dimming.ALWAYS.next())
    }

    @Test fun nightDimmingOnlyAtNight() {
        assertEquals(false, Dimming.NIGHT.applies(18))
        assertEquals(true, Dimming.NIGHT.applies(19))
        assertEquals(true, Dimming.NIGHT.applies(5))
        assertEquals(false, Dimming.NIGHT.applies(6))
        assertEquals(true, Dimming.ALWAYS.applies(12))
        assertEquals(false, Dimming.OFF.applies(23))
    }
}
