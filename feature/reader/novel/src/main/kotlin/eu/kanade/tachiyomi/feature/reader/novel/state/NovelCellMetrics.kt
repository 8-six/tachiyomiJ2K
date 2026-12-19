package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelTableCell

/** The text sizes of table cells, in pixels, that a grid needs to place them. */
interface NovelCellMetrics {
    /** The widest word of [cell], which its column does not go below while the table fits. */
    fun minimumWidth(cell: NovelTableCell): Int

    /** The width of [cell] on one line. */
    fun preferredWidth(cell: NovelTableCell): Int

    /** The height of [cell] wrapped to [width]. */
    fun height(
        cell: NovelTableCell,
        width: Int,
    ): Int
}
