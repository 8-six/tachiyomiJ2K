package eu.kanade.tachiyomi.ui.manga

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverCropTest {
    @Test
    fun wideImageFilledToHeightShowsItsMiddle() {
        // 300x300 image in a 200x300 frame at scale 1, centered: x from 50 to 250
        val rect = CoverCropDialog.visibleRect(300, 300, 200f, 1f, -50f, 0f)
        assertEquals(CropRect(50, 0, 250, 300), rect)
    }

    @Test
    fun zoomedInShowsLessOfTheImage() {
        // Scale 2: the 200x300 frame covers 100x150 image pixels from the offset
        val rect = CoverCropDialog.visibleRect(1000, 1000, 200f, 2f, -400f, -200f)
        assertEquals(CropRect(200, 100, 300, 250), rect)
    }

    @Test
    fun staysInsideTheImage() {
        val rect = CoverCropDialog.visibleRect(100, 100, 200f, 1f, 50f, 50f)
        assertEquals(CropRect(0, 0, 100, 100), rect)
    }
}
