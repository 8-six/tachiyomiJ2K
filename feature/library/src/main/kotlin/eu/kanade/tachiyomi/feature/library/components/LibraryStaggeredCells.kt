package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.ui.unit.Density

/** Columns from the J2K grid size preference, worked out from the width the grid gets. */
internal class LibraryStaggeredCells(
    private val gridSize: Float,
) : StaggeredGridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): IntArray {
        val count = libraryGridColumns(widthDp = availableSize.toDp().value, gridSize = gridSize)

        return StaggeredGridCells.Fixed(count).run { calculateCrossAxisCellSizes(availableSize, spacing) }
    }

    override fun equals(other: Any?): Boolean = other is LibraryStaggeredCells && other.gridSize == gridSize

    override fun hashCode(): Int = gridSize.hashCode()
}
