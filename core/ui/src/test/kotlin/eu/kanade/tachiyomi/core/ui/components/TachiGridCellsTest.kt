package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Test

class TachiGridCellsTest {
    @Test
    fun `columns are of one width when the pixels do not divide`() {
        val sizes =
            with(TachiGridCells(3)) { Density(1f).calculateCrossAxisCellSizes(availableSize = 704, spacing = 1) }

        assertEquals(listOf(234, 234, 234), sizes)
    }
}
