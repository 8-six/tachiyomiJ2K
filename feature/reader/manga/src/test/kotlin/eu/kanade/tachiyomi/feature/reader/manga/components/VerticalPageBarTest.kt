package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VerticalPageBarTest {
    @Test
    fun `the bar takes its share of the free height, never under j2k's minimum`() {
        assertEquals(325.dp, verticalBarHeight(space = 500.dp, percent = 65))
        assertEquals(500.dp, verticalBarHeight(space = 500.dp, percent = 100))
        assertEquals(VERTICAL_BAR_MIN_HEIGHT, verticalBarHeight(space = 250.dp, percent = 60))
    }
}
