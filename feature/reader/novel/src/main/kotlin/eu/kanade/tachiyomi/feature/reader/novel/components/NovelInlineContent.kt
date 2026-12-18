package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.novel.text.NovelSpan
import eu.kanade.tachiyomi.core.novel.text.NovelStyle
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.chapterSpans
import eu.kanade.tachiyomi.feature.reader.novel.state.imagesByOffset

// Images keep no size in the chapter, so each gets the line's width and a common illustration shape.
private const val IMAGE_HEIGHT_RATIO = 1.4f
private const val RUBY_SIZE = 0.5f
private val DEFAULT_FONT_SIZE = 16.sp

/**
 * One placeholder a line wide for each illustration of [chapter], drawn with Coil from its source. An image without a
 * source keeps its place but stays empty, so offsets and pages do not move when it fails.
 */
@Composable
internal fun rememberInlineImages(
    chapter: NovelChapterText,
    style: TextStyle,
    horizontalMargin: Dp,
): Map<String, InlineTextContent> {
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text } ?: return emptyMap()
    val density = LocalDensity.current
    val windowWidth = LocalWindowInfo.current.containerSize.width
    val fontSize = if (style.fontSize.isSpecified) style.fontSize else DEFAULT_FONT_SIZE
    val fontPx = with(density) { fontSize.toPx() }
    val widthEm = ((windowWidth - with(density) { horizontalMargin.toPx() } * 2) / fontPx).coerceAtLeast(1f)

    return remember(document, chapter.imageSources, widthEm) {
        document
            .imagesByOffset()
            .entries
            .associate { (offset, image) ->
                imageContentId(offset) to
                    InlineTextContent(
                        placeholder =
                            Placeholder(
                                width = widthEm.em,
                                height = (widthEm * IMAGE_HEIGHT_RATIO).em,
                                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                            ),
                    ) {
                        AsyncImage(
                            model = chapter.imageSources[image.resource],
                            contentDescription = image.alt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
            }
    }
}

/** The ruby spans of [chapter], whose annotations [rubyAnnotations] draws. */
internal fun rubySpans(chapter: NovelChapterText): List<NovelSpan> =
    chapter.document
        ?.takeIf { parsed -> parsed.text == chapter.text }
        ?.chapterSpans()
        .orEmpty()
        .filter { span -> span.style == NovelStyle.RUBY && !span.value.isNullOrBlank() }

/**
 * Draws each annotation of [rubies] at half the text size, centred above its base text in the space the line height
 * leaves there, so the text and its offsets stay as they are.
 */
internal fun Modifier.rubyAnnotations(
    rubies: List<NovelSpan>,
    measurer: TextMeasurer,
    style: TextStyle,
    layout: () -> TextLayoutResult?,
): Modifier {
    val rubyStyle = TextStyle(color = style.color, fontFamily = style.fontFamily, fontSize = style.fontSize * RUBY_SIZE)

    return if (rubies.isEmpty()) {
        this
    } else {
        drawWithContent {
            drawContent()
            layout()?.let { result ->
                rubies.forEach { span ->
                    drawRuby(
                        measurer = measurer,
                        result = result,
                        start = span.start,
                        end = span.end,
                        annotation = span.value.orEmpty(),
                        style = rubyStyle,
                    )
                }
            }
        }
    }
}

@Suppress("LongParameterList") // One annotation's text, place and look.
private fun DrawScope.drawRuby(
    measurer: TextMeasurer,
    result: TextLayoutResult,
    start: Int,
    end: Int,
    annotation: String,
    style: TextStyle,
) {
    val length = result.layoutInput.text.length

    if (start !in 0 until length || end <= start) return

    val last = (end - 1).coerceAtMost(length - 1)
    val first = result.getBoundingBox(start)
    // A base split over two lines keeps its annotation over the first line.
    val right =
        if (result.getLineForOffset(last) ==
            result.getLineForOffset(start)
        ) {
            result.getBoundingBox(last).right
        } else {
            first.right
        }

    val measured = measurer.measure(text = annotation, style = style)
    val x = (first.left + right) / 2 - measured.size.width / 2
    val y = result.getLineTop(result.getLineForOffset(start)) - measured.size.height / 2

    drawText(textLayoutResult = measured, topLeft = Offset(x, y))
}
