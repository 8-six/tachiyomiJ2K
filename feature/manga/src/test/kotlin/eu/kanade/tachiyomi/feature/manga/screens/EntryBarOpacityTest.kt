package eu.kanade.tachiyomi.feature.manga.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class EntryBarOpacityTest {
    @Test
    fun `the bar follows the first pixels of scroll and is solid past the header`() {
        assertEquals(0f, barOpacity(index = 0, offset = 0, distance = BAR), 0f)
        assertEquals(0.5f, barOpacity(index = 0, offset = BAR / 2, distance = BAR), 0f)
        assertEquals(1f, barOpacity(index = 0, offset = BAR * 3, distance = BAR), 0f)
        assertEquals(1f, barOpacity(index = 4, offset = 0, distance = BAR), 0f)
    }

    private companion object {
        const val BAR = 200
    }
}
