package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.ComputedStyle
import eu.kanade.tachiyomi.core.novel.document.InlineRun
import eu.kanade.tachiyomi.core.novel.document.StyleProperty
import eu.kanade.tachiyomi.core.novel.document.TextRange

/** A paragraph, heading, quote or preformatted text with inline [spans] (offsets relative to [text]). */
data class NovelTextBlock(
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
                val properties =
                    if (span.payload == null &&
                        span.style != NovelStyle.FLOW
                    ) {
                        listOf(property)
                    } else {
                        emptyList()
                    }

                InlineRun(
                    TextRange(start = start + span.start, endExclusive = start + span.end),
                    ComputedStyle(span.flow ?: style.flow, text = properties),
                    span.payload,
                )
            }
}
