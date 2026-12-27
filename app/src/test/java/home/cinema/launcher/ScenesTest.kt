package home.cinema.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ScenesTest {
    private val available = listOf("bluehour", "sunrise", "desert", "file:dog.jpg")

    @Test fun blueHourIsTheDefault() = assertEquals("bluehour", Scenes.choose(null, available, auto = false, hour = 8))

    @Test fun versionOneChoicesCarryOver() {
        assertEquals("bluehour", Scenes.choose("dusk", available, false, 8))
        assertEquals("sunrise", Scenes.choose("dawn", available, false, 8))
        assertEquals("desert", Scenes.choose("night", available, false, 8))
    }

    @Test fun ownPhotoIsKeptAndADeletedOneFallsBack() {
        assertEquals("file:dog.jpg", Scenes.choose("file:dog.jpg", available, false, 8))
        assertEquals("bluehour", Scenes.choose("file:gone.jpg", available, false, 8))
    }

    @Test fun automaticFollowsTheClockAndIgnoresTheManualChoice() {
        val at = { hour: Int -> Scenes.choose("file:dog.jpg", available, true, hour) }
        assertEquals(listOf("desert", "sunrise", "sunrise", "bluehour", "bluehour", "desert", "desert"),
            listOf(4, 5, 10, 11, 18, 19, 0).map(at))
    }
}
