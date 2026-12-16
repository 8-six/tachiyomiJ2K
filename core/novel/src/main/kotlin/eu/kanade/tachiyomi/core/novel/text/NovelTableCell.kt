package eu.kanade.tachiyomi.core.novel.text

/** A table cell: its text as a paragraph whose start is the offset in the table's text. */
data class NovelTableCell(
    val block: NovelTextBlock,
    val isHeader: Boolean = false,
    val row: Int = 0,
    val column: Int = 0,
    val rowSpan: Int = 1,
    val columnSpan: Int = 1,
)
