package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.ComputedStyle

/**
 * A table. Its text is the cells' text, cells separated by a tab and rows by a line break; each cell's
 * [NovelTableCell.block] starts at its offset in [text].
 */
data class NovelTableBlock(
    override val start: Int,
    val text: String,
    val rows: List<List<NovelTableCell>>,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelTextualBlock {
    override val length: Int get() = text.length
    val columnCount: Int get() = rows.maxOfOrNull { it.size } ?: 0
}
