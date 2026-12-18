package eu.kanade.tachiyomi.data.shortcut

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CoverCropTest {
    @Test
    fun `a portrait cover keeps its width and a square a quarter of the way down the spare height`() {
        assertEquals(CoverCrop(x = 0, y = 25, side = 200), CoverCrop.square(width = 200, height = 400))
    }

    @Test
    fun `a landscape cover keeps its height and the centre across`() {
        assertEquals(CoverCrop(x = 50, y = 0, side = 100), CoverCrop.square(width = 200, height = 100))
    }

    @Test
    fun `a square cover is kept whole`() {
        assertEquals(CoverCrop(x = 0, y = 0, side = 120), CoverCrop.square(width = 120, height = 120))
    }
}
