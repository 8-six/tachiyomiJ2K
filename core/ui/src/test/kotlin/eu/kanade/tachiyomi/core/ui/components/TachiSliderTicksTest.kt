package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TachiSliderTicksTest {
    @Test
    fun `a short chapter shows a tick for each page`() {
        assertTrue(hasRoomForTicks(length = 240.dp, steps = 22))
    }

    @Test
    fun `ticks that would paint the whole track are left out`() {
        assertFalse(hasRoomForTicks(length = 240.dp, steps = 67))
    }
}
