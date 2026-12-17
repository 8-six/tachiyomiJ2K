package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density

/** Columns from the J2K grid size preference, worked out from the width the grid gets. */
internal class LibraryGridCells(
    private val gridSize: Float,
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): List<Int> {
        val count = libraryGridColumns(widthDp = availableSize.toDp().value, gridSize = gridSize)

        return GridCells.Fixed(count).run { calculateCrossAxisCellSizes(availableSize, spacing) }
    }

    override fun equals(other: Any?): Boolean = other is LibraryGridCells && other.gridSize == gridSize

    override fun hashCode(): Int = gridSize.hashCode()
}
