package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTableCell
import eu.kanade.tachiyomi.core.novel.text.NovelTableColumns

/**
 * A table placed as a grid: each cell's box, and the size of the whole table in pixels. Columns follow
 * [NovelTableColumns], so the table is never wider than the space it was placed in.
 */
@Immutable
data class NovelTableGeometry(
    val boxes: List<NovelTableCellBox>,
    val width: Int,
    val height: Int,
    val rowTops: List<Int> = emptyList(),
)

/** The cell under [x], [y] of the table, or null between cells and outside it. */
fun NovelTableGeometry.cellAt(
    x: Float,
    y: Float,
): NovelTableCellBox? =
    boxes.firstOrNull { box -> x >= box.x && x < box.x + box.width && y >= box.y && y < box.y + box.height }

/**
 * Places [table]'s cells in [available] pixels. Each column owns [spacing] pixels of padding. A cell spanning
 * columns widens them evenly when they are narrower than it, and a cell spanning rows makes its last row taller
 * when they are shorter. Rows the parser dropped as empty leave no gap.
 */
fun placedTable(
    table: NovelTableBlock,
    metrics: NovelCellMetrics,
    available: Int,
    spacing: Int,
): NovelTableGeometry {
    val cells = table.rows.flatten()
    val columnCount = cells.maxOfOrNull { cell -> cell.column + cell.columnSpan } ?: 0
    val minimum = columnSizes(cells, columnCount) { cell -> metrics.minimumWidth(cell) }
    val preferred = columnSizes(cells, columnCount) { cell -> metrics.preferredWidth(cell) }
    val widths =
        NovelTableColumns
            .widths(minimum = minimum, preferred = preferred, available = available, spacing = spacing)
    val starts = NovelTableColumns.cellStarts(widths = widths, spacing = spacing)
    // Parser row numbers count the rows it dropped, so each cell's grid rows come from the kept rows.
    val rowNumbers = table.rows.map { row -> row.first().row }
    val spans = cells.associateWith { cell -> rowsOf(cell, rowNumbers) }
    val boxWidths = cells.associateWith { cell -> spannedWidth(widths, cell, spacing) }
    val heights = IntArray(rowNumbers.size)

    for ((cell, rows) in spans.entries.sortedBy { (_, rows) -> rows.last - rows.first }) {
        val needed = metrics.height(cell, boxWidths.getValue(cell) - spacing) + spacing
        val shortfall = needed - rows.sumOf { row -> heights[row] }

        if (shortfall > 0) heights[rows.last] += shortfall
    }

    val tops = heights.runningFold(0) { top, height -> top + height }
    val boxes =
        cells.map { cell ->
            val rows = spans.getValue(cell)

            NovelTableCellBox(
                cell = cell,
                x = starts[cell.column] - spacing / 2,
                y = tops[rows.first],
                width = boxWidths.getValue(cell),
                height = tops[rows.last + 1] - tops[rows.first],
            )
        }

    return NovelTableGeometry(
        boxes = boxes,
        width = widths.sum() + spacing * columnCount,
        height = tops.last(),
        rowTops = tops,
    )
}

private fun columnSizes(
    cells: List<NovelTableCell>,
    columnCount: Int,
    size: (NovelTableCell) -> Int,
): IntArray {
    val sizes = IntArray(columnCount)

    // Single columns first, so a spanning cell only adds what its columns still lack.
    for (cell in cells.sortedBy { cell -> cell.columnSpan }) {
        val columns = cell.column until cell.column + cell.columnSpan
        val shortfall = size(cell) - columns.sumOf { column -> sizes[column] }

        if (shortfall > 0) {
            columns.forEachIndexed { index, column ->
                sizes[column] += shortfall / cell.columnSpan + if (index < shortfall % cell.columnSpan) 1 else 0
            }
        }
    }

    return sizes
}

private fun rowsOf(
    cell: NovelTableCell,
    rowNumbers: List<Int>,
): IntRange {
    val first = rowNumbers.indexOf(cell.row)
    val last = rowNumbers.indexOfLast { row -> row < cell.row + cell.rowSpan }

    return first..maxOf(a = first, b = last)
}

private fun spannedWidth(
    widths: IntArray,
    cell: NovelTableCell,
    spacing: Int,
): Int = (cell.column until cell.column + cell.columnSpan).sumOf { column -> widths[column] + spacing }
