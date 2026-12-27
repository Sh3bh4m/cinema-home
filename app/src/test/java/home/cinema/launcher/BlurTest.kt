package home.cinema.launcher

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurTest {
    private fun grey(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    @Test fun flatImageIsUnchanged() {
        val px = IntArray(20) { grey(90) }
        Blur.box(px, 5, 4, 2)
        assertArrayEquals(IntArray(20) { grey(90) }, px)
    }

    @Test fun brightPixelSpreadsToNeighbours() {
        val px = IntArray(25) { grey(0) }
        px[12] = grey(225)
        Blur.box(px, 5, 5, 1)
        assertEquals(grey(25), px[12])
        assertEquals(grey(25), px[6])
        assertTrue(px[0] == grey(0))
    }
}
