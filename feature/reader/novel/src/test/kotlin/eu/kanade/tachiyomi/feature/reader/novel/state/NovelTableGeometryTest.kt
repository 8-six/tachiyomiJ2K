package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.core.novel.text.NovelTableBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTableCell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelTableGeometryTest {
    // Ten pixels a letter on one line, twenty a line, and the widest word as the minimum.
    private val metrics =
        object : NovelCellMetrics {
            override fun minimumWidth(cell: NovelTableCell): Int =
                cell.block.text
                    .split(' ')
                    .maxOf { word -> word.length } * LETTER

            override fun preferredWidth(cell: NovelTableCell): Int = cell.block.text.length * LETTER

            override fun height(
                cell: NovelTableCell,
                width: Int,
            ): Int = LINE * maxOf(a = 1, b = (cell.block.text.length * LETTER + width - 1) / width)
        }

    private fun table(html: String): NovelTableBlock =
        NovelChapterParser
            .parse(html)
            .blocks
            .filterIsInstance<NovelTableBlock>()
            .single()

    private fun NovelTableGeometry.box(text: String): NovelTableCellBox =
        boxes.single { box -> box.cell.block.text == text }

    @Test
    fun `cells are placed in rows and columns that fit their text`() {
        val geometry =
            placedTable(
                table = table("<table><tr><th>Name</th><th>Age</th></tr><tr><td>Ana</td><td>30</td></tr></table>"),
                metrics = metrics,
                available = 1_000,
                spacing = SPACING,
            )

        assertEquals(
            NovelTableCellBox(cell = geometry.box("Name").cell, x = 0, y = 0, width = 50, height = 30),
            geometry.box("Name"),
        )
        assertEquals(50 to 0, geometry.box("Age").x to geometry.box("Age").y)
        assertEquals(0 to 30, geometry.box("Ana").x to geometry.box("Ana").y)
        assertEquals(90 to 60, geometry.width to geometry.height)
        assertEquals(
            "30",
            geometry.cellAt(x = 60f, y = 40f)?.run { cell.block.text },
        )
        assertNull(geometry.cellAt(x = 95f, y = 10f))
    }

    @Test
    fun `a narrow table wraps its longest cells instead of growing past the space`() {
        val geometry =
            placedTable(
                table = table("<table><tr><td>a b c d e f g h</td><td>xy</td></tr></table>"),
                metrics = metrics,
                available = 100,
                spacing = SPACING,
            )

        assertEquals(100, geometry.width)
        assertEquals(20, geometry.box("xy").width - SPACING)
        assertEquals(SPACING + LINE * 3, geometry.height)
    }

    @Test
    fun `spanning cells cover their columns and rows, and empty rows leave no gap`() {
        val geometry =
            placedTable(
                table =
                    table(
                        "<table><tr><td rowspan='2'>Tall cell here</td><td>b</td><td>c</td></tr>" +
                            "<tr><td></td><td></td></tr>" +
                            "<tr><td colspan='3'>A very wide caption row</td></tr></table>",
                    ),
                metrics = metrics,
                available = 1_000,
                spacing = SPACING,
            )

        val wide = geometry.box("A very wide caption row")
        val tall = geometry.box("Tall cell here")

        assertEquals(0 to geometry.width, wide.x to wide.width)
        assertEquals(tall.height, wide.y)
        assertEquals(geometry.height, wide.y + wide.height)
    }

    private companion object {
        const val LETTER = 10
        const val LINE = 20
        const val SPACING = 10
    }
}
