package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.text.NovelStyle
import eu.kanade.tachiyomi.core.novel.text.NovelTextBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTextKind
import eu.kanade.tachiyomi.feature.reader.novel.state.chapterSpans
import eu.kanade.tachiyomi.feature.reader.novel.state.imagesByOffset
import eu.kanade.tachiyomi.feature.reader.novel.state.ruleOffsets

// The tag BasicText reads inline content from; appendInlineContent cannot mark text that is already appended.
internal const val INLINE_CONTENT_TAG = "androidx.compose.foundation.text.inlineContent"
private const val IMAGE_ID_PREFIX = "novel-image:"
private const val RULE_ID_PREFIX = "novel-rule:"
private const val SCRIPT_SIZE = 0.75f
private const val SMALL_SIZE = 0.85f
private const val BIG_SIZE = 1.2f
private val HEADING_SIZES = listOf(1.5f, 1.35f, 1.2f, 1.1f, 1f, 1f)
private val RELATIVE_SIZES = 0.5f..2.5f

internal fun imageContentId(offset: Int): String = "$IMAGE_ID_PREFIX$offset"

internal fun ruleContentId(offset: Int): String = "$RULE_ID_PREFIX$offset"

/**
 * Draws the document's inline styles, headings, quotes and links over [document]'s text (table headers come bold from
 * the parser), and marks each image or rule character and each table's characters for their inline content. Nothing
 * is inserted, so offsets stay the same.
 */
internal fun AnnotatedString.Builder.addDocumentStyles(
    document: NovelChapterDocument,
    linkColor: Color,
) {
    val length = document.text.length

    fun add(
        style: SpanStyle,
        start: Int,
        end: Int,
    ) {
        val from = start.coerceIn(minimumValue = 0, maximumValue = length)
        val to = end.coerceIn(minimumValue = from, maximumValue = length)

        if (to > from) addStyle(style = style, start = from, end = to)
    }

    document.blocks.filterIsInstance<NovelTextBlock>().forEach { block ->
        block.blockStyle()?.let { style -> add(style = style, start = block.start, end = block.end) }
    }

    document.chapterSpans().forEach { span ->
        span.style.spanStyle(value = span.value, linkColor = linkColor)?.let { style ->
            add(style = style, start = span.start, end = span.end)
        }
    }

    document.gridTables().forEach { table ->
        addStringAnnotation(
            tag = INLINE_CONTENT_TAG,
            annotation = tableContentId(table.start),
            start = table.start,
            end = minOf(a = table.start + table.length, b = length),
        )
    }

    val images = document.imagesByOffset().keys.map { offset -> offset to imageContentId(offset) }
    val rules = document.ruleOffsets().map { offset -> offset to ruleContentId(offset) }

    (images + rules).forEach { (offset, id) ->
        if (offset < length) {
            addStringAnnotation(tag = INLINE_CONTENT_TAG, annotation = id, start = offset, end = offset + 1)
        }
    }
}

private fun NovelTextBlock.blockStyle(): SpanStyle? =
    when (kind) {
        NovelTextKind.HEADING -> {
            val size = HEADING_SIZES.getOrElse(level - 1) { 1f }

            SpanStyle(fontWeight = FontWeight.Bold, fontSize = size.em)
        }

        NovelTextKind.QUOTE -> {
            SpanStyle(fontStyle = FontStyle.Italic)
        }

        NovelTextKind.PREFORMATTED -> {
            SpanStyle(fontFamily = FontFamily.Monospace)
        }

        NovelTextKind.PARAGRAPH -> {
            null
        }
    }

/** The span's look; ruby is drawn above its base text instead, and fonts and writing flow keep the reader's. */
internal fun NovelStyle.spanStyle(
    value: String?,
    linkColor: Color,
): SpanStyle? =
    when (this) {
        NovelStyle.BOLD -> {
            SpanStyle(fontWeight = FontWeight.Bold)
        }

        NovelStyle.ITALIC -> {
            SpanStyle(fontStyle = FontStyle.Italic)
        }

        NovelStyle.UNDERLINE -> {
            SpanStyle(textDecoration = TextDecoration.Underline)
        }

        NovelStyle.STRIKE -> {
            SpanStyle(textDecoration = TextDecoration.LineThrough)
        }

        NovelStyle.SUBSCRIPT -> {
            SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = SCRIPT_SIZE.em)
        }

        NovelStyle.SUPERSCRIPT -> {
            SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = SCRIPT_SIZE.em)
        }

        NovelStyle.MONOSPACE -> {
            SpanStyle(fontFamily = FontFamily.Monospace)
        }

        NovelStyle.SMALL -> {
            SpanStyle(fontSize = SMALL_SIZE.em)
        }

        NovelStyle.BIG -> {
            SpanStyle(fontSize = BIG_SIZE.em)
        }

        NovelStyle.LINK -> {
            SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
        }

        NovelStyle.SIZE -> {
            value
                ?.toFloatOrNull()
                ?.takeIf { size -> size in RELATIVE_SIZES }
                ?.let { size -> SpanStyle(fontSize = size.em) }
        }

        NovelStyle.RUBY, NovelStyle.FONT, NovelStyle.FLOW -> {
            null
        }
    }
