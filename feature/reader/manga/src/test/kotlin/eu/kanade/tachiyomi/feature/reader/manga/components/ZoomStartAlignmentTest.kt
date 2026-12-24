package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

private val Screen = IntSize(width = 1000, height = 2000)

class ZoomStartAlignmentTest {
    @Test
    fun `a page narrower than the screen is centred whatever the zoom start`() {
        val tall = IntSize(width = 100, height = 2000)

        listOf(-1, 0, 1).forEach { bias ->
            assertEquals("bias $bias", IntOffset(x = 450, y = 0), place(bias = bias, page = tall))
        }
    }

    @Test
    fun `a page wider than the screen starts on the zoom start's side`() {
        val wide = IntSize(width = 1500, height = 2000)

        assertEquals(IntOffset(x = 0, y = 0), place(bias = -1, page = wide))
        assertEquals(IntOffset(x = -250, y = 0), place(bias = 0, page = wide))
        assertEquals(IntOffset(x = -500, y = 0), place(bias = 1, page = wide))
    }

    private fun place(
        bias: Int,
        page: IntSize,
    ) = zoomStartAlignment(bias).align(size = page, space = Screen, layoutDirection = LayoutDirection.Ltr)
}
