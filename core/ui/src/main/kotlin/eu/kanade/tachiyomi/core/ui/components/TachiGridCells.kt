package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density

/**
 * [count] columns of one width. `GridCells.Fixed` gives the pixels that do not divide to the first columns, whose
 * covers then stand taller and push their titles under the line of the others; here they stay beside the last column.
 */
data class TachiGridCells(
    private val count: Int,
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): List<Int> = List(count) { ((availableSize - spacing * (count - 1)) / count).coerceAtLeast(0) }
}
