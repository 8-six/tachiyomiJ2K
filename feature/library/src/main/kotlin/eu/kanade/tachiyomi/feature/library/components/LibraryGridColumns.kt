package eu.kanade.tachiyomi.feature.library.components

import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

private const val GRID_SIZE_BASE = 1.5f
private const val COLUMN_WIDTH_STEP = 25f
private const val PERCENT = 100f

/**
 * Number of grid columns for a width, with the J2K `grid_size_float` formula: each step of the
 * preference makes a column 1.5 times wider, rounded to a quarter of 100 dp.
 */
internal fun libraryGridColumns(
    widthDp: Float,
    gridSize: Float,
): Int {
    val size = GRID_SIZE_BASE.pow(gridSize)
    val columnWidth = COLUMN_WIDTH_STEP * (size * PERCENT / COLUMN_WIDTH_STEP).roundToInt() / PERCENT
    val width = (widthDp / PERCENT).roundToInt()

    if (columnWidth <= 0f) return 1

    return max(a = 1, b = (width / columnWidth).roundToInt())
}
