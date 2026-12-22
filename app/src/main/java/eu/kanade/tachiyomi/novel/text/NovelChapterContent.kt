package eu.kanade.tachiyomi.novel.text

import eu.kanade.tachiyomi.novel.document.ComputedStyle
import eu.kanade.tachiyomi.novel.document.DocumentFlow
import eu.kanade.tachiyomi.novel.document.InlinePayload
import eu.kanade.tachiyomi.novel.document.InlineRun
import eu.kanade.tachiyomi.novel.document.ResourceKey
import eu.kanade.tachiyomi.novel.document.StyleOrigin
import eu.kanade.tachiyomi.novel.document.StyleProperty
import eu.kanade.tachiyomi.novel.document.TextRange

// 8SIX -->

internal sealed interface NovelBlock {
    val start: Int
    val length: Int
    val end: Int get() = start + length
    val range: TextRange get() = TextRange(start, end)
    val id: Int get() = start
    val style: ComputedStyle
    val semantic: List<BlockSemantic>
}

/** A block drawn as text: a [NovelTextBlock] or a [NovelTableBlock]. */
internal sealed interface NovelTextualBlock : NovelBlock

internal enum class NovelTextKind { PARAGRAPH, HEADING, QUOTE, PREFORMATTED }

internal enum class NovelAlign { START, CENTER, END, JUSTIFY }

/** A paragraph, heading, quote or preformatted text with inline [spans] (offsets relative to [text]). */
internal data class NovelTextBlock(
    override val start: Int,
    val text: String,
    val spans: List<NovelSpan> = emptyList(),
    val kind: NovelTextKind = NovelTextKind.PARAGRAPH,
    /** 1 to 6 for headings. */
    val level: Int = 0,
    val align: NovelAlign = NovelAlign.START,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelTextualBlock {
    override val length: Int get() = text.length

    val runs: List<InlineRun>
        get() =
            spans.map { span ->
                val property = StyleProperty(span.style, span.value?.toFloatOrNull(), span.origin)
                val properties = if (span.payload == null && span.style != NovelStyle.FLOW) listOf(property) else emptyList()
                InlineRun(
                    TextRange(start + span.start, start + span.end),
                    ComputedStyle(span.flow ?: style.flow, text = properties),
                    span.payload,
                )
            }
}

/**
 * A table. Its text is the cells' text, cells separated by a tab and rows by a line break; each cell's [NovelTableCell.block]
 * starts at its offset in [text].
 */
internal data class NovelTableBlock(
    override val start: Int,
    val text: String,
    val rows: List<List<NovelTableCell>>,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelTextualBlock {
    override val length: Int get() = text.length
    val columnCount: Int get() = rows.maxOfOrNull { it.size } ?: 0
}

/** A table cell: its text as a paragraph whose start is the offset in the table's text. */
internal data class NovelTableCell(
    val block: NovelTextBlock,
    val header: Boolean = false,
    val row: Int = 0,
    val column: Int = 0,
    val rowSpan: Int = 1,
    val columnSpan: Int = 1,
)

/** An image. It stands for one character ([OBJECT]) in the chapter text. */
internal data class NovelImageBlock(
    override val start: Int,
    val resource: ResourceKey,
    val alt: String? = null,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelBlock {
    override val length: Int get() = 1

    companion object {
        const val OBJECT = '￼'
    }
}

/** A horizontal rule or scene break. It stands for one character, as an image does. */
internal data class NovelRuleBlock(
    override val start: Int,
    override val style: ComputedStyle = ComputedStyle(),
    override val semantic: List<BlockSemantic> = emptyList(),
) : NovelBlock {
    override val length: Int get() = 1
}

internal data class BlockSemantic(
    val tag: String,
    val marker: String? = null,
    val level: Int = 0,
    val ordinal: Int? = null,
    val markerType: String? = null,
)

internal enum class NovelStyle {
    BOLD,
    ITALIC,
    UNDERLINE,
    STRIKE,
    SUBSCRIPT,
    SUPERSCRIPT,
    MONOSPACE,
    SMALL,
    BIG,
    LINK,
    RUBY,
    FONT,
    SIZE,
    FLOW,
}

/** Inline style over [start] until [end] of a block's text. [value] is the relative size or ruby annotation. */
internal data class NovelSpan(
    val start: Int,
    val end: Int,
    val style: NovelStyle,
    val value: String? = null,
    val payload: InlinePayload? = null,
    val origin: StyleOrigin = StyleOrigin.NATIVE,
    val flow: DocumentFlow? = null,
)
// 8SIX <--
