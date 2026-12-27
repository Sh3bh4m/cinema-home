package home.cinema.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class CropTest {
    @Test fun widePhotoLosesItsSides() = assertEquals(Crop(280, 0, 1920, 1080), Crop.to16x9(2480, 1080))

    @Test fun tallPhotoLosesTopAndBottom() = assertEquals(Crop(0, 656, 3000, 1687), Crop.to16x9(3000, 3000))

    @Test fun exactShapeIsUntouched() = assertEquals(Crop(0, 0, 1920, 1080), Crop.to16x9(1920, 1080))

    @Test fun bigPhotosAreDecodedSmallerButNeverBelowTheScreen() {
        assertEquals(1, Crop.sampleSize(1920, 1080))
        assertEquals(1, Crop.sampleSize(3000, 2000))
        assertEquals(2, Crop.sampleSize(4000, 3000))
        assertEquals(4, Crop.sampleSize(8000, 6000))
    }
}
