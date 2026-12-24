package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiGridCells

/** Columns from the J2K grid size preference, worked out from the width the grid gets. */
internal class LibraryGridCells(
    private val gridSize: Float,
    // The content padding beside the cells: the columns come from the grid's whole width, as J2K counts them.
    private val sidePadding: Dp = 0.dp,
) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(
        availableSize: Int,
        spacing: Int,
    ): List<Int> {
        val count = libraryGridColumns(widthDp = (availableSize.toDp() + sidePadding).value, gridSize = gridSize)

        return TachiGridCells(count).run { calculateCrossAxisCellSizes(availableSize, spacing) }
    }

    override fun equals(other: Any?): Boolean =
        other is LibraryGridCells && other.gridSize == gridSize && other.sidePadding == sidePadding

    override fun hashCode(): Int = 31 * gridSize.hashCode() + sidePadding.hashCode()
}
