package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Columns from the J2K grid size preference, worked out from the width the grid gets. */
internal class LibraryStaggeredCells(
    private val gridSize: Float,
    // The content padding beside the cells: the columns come from the grid's whole width, as J2K counts them.
    private val sidePadding: Dp = 0.dp,
) : StaggeredGridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): IntArray {
        val count = libraryGridColumns(widthDp = (availableSize.toDp() + sidePadding).value, gridSize = gridSize)

        return StaggeredGridCells.Fixed(count).run { calculateCrossAxisCellSizes(availableSize, spacing) }
    }

    override fun equals(other: Any?): Boolean =
        other is LibraryStaggeredCells && other.gridSize == gridSize && other.sidePadding == sidePadding

    override fun hashCode(): Int = 31 * gridSize.hashCode() + sidePadding.hashCode()
}
