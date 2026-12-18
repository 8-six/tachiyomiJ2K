package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelTableCell

/**
 * A cell of a table drawn as a grid, in pixels from the table's top left corner. The box holds the cell's padding,
 * so its text starts half the table's spacing inside it.
 */
data class NovelTableCellBox(
    val cell: NovelTableCell,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
)
