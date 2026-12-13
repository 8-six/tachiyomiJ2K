package eu.kanade.tachiyomi.novel.text

// 8SIX -->

/**
 * A novel chapter as the reader shows it: blocks in reading order over one plain text. Each block covers
 * [NovelBlock.start] until [NovelBlock.end] of [text]; blocks are separated by one '\n' that belongs to none of them.
 * Reading positions are offsets into [text], so they survive another font, width or device.
 */
data class NovelChapterContent(
    val text: String,
    val blocks: List<NovelBlock>,
    /** The chapter asks for vertical writing (CSS `writing-mode: vertical-rl`). */
    val vertical: Boolean = false,
) {
    val length: Int get() = text.length

    /** Index of the block that holds [offset], or the last block before it (an offset on a separator). */
    fun blockIndexAt(offset: Int): Int {
        if (blocks.isEmpty()) return -1
        var low = 0
        var high = blocks.lastIndex
        while (low < high) {
            val mid = (low + high + 1) ushr 1
            if (blocks[mid].start <= offset) low = mid else high = mid - 1
        }
        return low
    }

    companion object {
        val EMPTY = NovelChapterContent("", emptyList())
    }
}

sealed interface NovelBlock {
    val start: Int
    val length: Int
    val end: Int get() = start + length
}

/** A block drawn as text: a [NovelTextBlock] or a [NovelTableBlock]. */
sealed interface NovelTextualBlock : NovelBlock

enum class NovelTextKind { PARAGRAPH, HEADING, QUOTE, PREFORMATTED }

enum class NovelAlign { START, CENTER, END, JUSTIFY }

/** A paragraph, heading, quote or preformatted text with inline [spans] (offsets relative to [text]). */
data class NovelTextBlock(
    override val start: Int,
    val text: String,
    val spans: List<NovelSpan> = emptyList(),
    val kind: NovelTextKind = NovelTextKind.PARAGRAPH,
    /** 1 to 6 for headings. */
    val level: Int = 0,
    val align: NovelAlign = NovelAlign.START,
) : NovelTextualBlock {
    override val length: Int get() = text.length
}

/**
 * A table. Its text is the cells' text, cells separated by a tab and rows by a line break; each cell's [NovelTableCell.block]
 * starts at its offset in [text].
 */
data class NovelTableBlock(
    override val start: Int,
    val text: String,
    val rows: List<List<NovelTableCell>>,
) : NovelTextualBlock {
    override val length: Int get() = text.length
    val columnCount: Int get() = rows.maxOfOrNull { it.size } ?: 0
}

/** A table cell: its text as a paragraph whose start is the offset in the table's text. */
data class NovelTableCell(
    val block: NovelTextBlock,
    val header: Boolean = false,
)

/** An image. It stands for one character ([OBJECT]) in the chapter text. */
data class NovelImageBlock(
    override val start: Int,
    val url: String,
    val alt: String? = null,
) : NovelBlock {
    override val length: Int get() = 1

    companion object {
        const val OBJECT = '￼'
    }
}

/** A horizontal rule or scene break. It stands for one character, as an image does. */
data class NovelRuleBlock(
    override val start: Int,
) : NovelBlock {
    override val length: Int get() = 1
}

/** [FONT] is a font file (its URI in the value) and [SIZE] a relative size (the ratio in the value). */
enum class NovelStyle { BOLD, ITALIC, UNDERLINE, STRIKE, SUBSCRIPT, SUPERSCRIPT, MONOSPACE, SMALL, BIG, LINK, RUBY, FONT, SIZE }

/** Inline style over [start] until [end] of a block's text. [value] is the link target, ruby annotation, font or size. */
data class NovelSpan(
    val start: Int,
    val end: Int,
    val style: NovelStyle,
    val value: String? = null,
)
// 8SIX <--
