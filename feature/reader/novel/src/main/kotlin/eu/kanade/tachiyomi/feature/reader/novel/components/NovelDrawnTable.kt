package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTableCell
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTableGeometry
import eu.kanade.tachiyomi.feature.reader.novel.state.cellAt

/** A table laid out for drawing: its grid, each cell's text layout and the padding inside the cells, in pixels. */
@Immutable
internal class NovelDrawnTable(
    val table: NovelTableBlock,
    val geometry: NovelTableGeometry,
    val layouts: Map<NovelTableCell, TextLayoutResult>,
    val spacing: Int,
) {
    /** The chapter offset under [position], or null between cells. */
    fun offsetAt(position: Offset): Int? {
        val box = geometry.cellAt(x = position.x, y = position.y)
        val layout = box?.let { found -> layouts[found.cell] }

        return if (box == null || layout == null) {
            null
        } else {
            val inside = Offset(x = position.x - box.x - spacing / 2f, y = position.y - box.y - spacing / 2f)

            table.start + box.cell.block.start + layout.getOffsetForPosition(inside)
        }
    }

    /** The rows whose vertical band overlaps [top]..[bottom]. */
    fun rowsIn(
        top: Float,
        bottom: Float,
    ): List<Int> {
        val tops = geometry.rowTops

        return if (tops.size == table.rows.size + 1) {
            table.rows.indices.filter { index -> tops[index + 1] > top && tops[index] < bottom }
        } else {
            table.rows.indices.toList()
        }
    }

    /** The text of the rows whose vertical band overlaps [top]..[bottom]. */
    fun textIn(
        top: Float,
        bottom: Float,
    ): String {
        val rows = rowsIn(top = top, bottom = bottom)
        val cells = rows.flatMap { index -> table.rows[index] }
        val start = cells.minOfOrNull { cell -> cell.block.start }
        val end = cells.maxOfOrNull { cell -> cell.block.start + cell.block.length }

        return when {
            rows.isEmpty() || rows.size == table.rows.size -> {
                table.text
            }

            start == null || end == null -> {
                table.text
            }

            else -> {
                table.text.substring(
                    startIndex = start.coerceIn(minimumValue = 0, maximumValue = table.text.length),
                    endIndex = end.coerceIn(minimumValue = 0, maximumValue = table.text.length),
                )
            }
        }
    }
}
