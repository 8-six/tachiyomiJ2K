package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.text.NovelSpan
import eu.kanade.tachiyomi.core.novel.text.NovelStyle
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImageSize
import eu.kanade.tachiyomi.feature.reader.novel.state.chapterSpans
import eu.kanade.tachiyomi.feature.reader.novel.state.imagesByOffset
import eu.kanade.tachiyomi.feature.reader.novel.state.ruleOffsets

const val NOVEL_IMAGE_TAG = "novel_image"
const val NOVEL_RULE_TAG = "novel_rule"

// An image of unknown size gets the line's width and a common illustration shape.
private const val DEFAULT_HEIGHT_RATIO = 1.4f

// No image is taller than most of the window, so the paged mode can still show it on one page.
private const val MAX_HEIGHT_SHARE = 0.85f
private const val RUBY_SIZE = 0.5f
private const val RULE_ALPHA = 0.4f

/**
 * One placeholder a line wide for each illustration of [chapter], drawn with Coil from its source at the size of the
 * placeholder, so the decoded bitmap is never larger than what the screen shows. An image of known size keeps its
 * shape, and its own width when that is narrower than the line, read as density-independent pixels like CSS pixels.
 * An image without a source keeps its place but stays empty, so offsets and pages do not move when it fails.
 */
@Composable
internal fun rememberInlineImages(
    chapter: NovelChapterText,
    lineWidth: Int,
    maxHeight: Float? = null,
): Map<String, InlineTextContent> {
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text } ?: return emptyMap()
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val limit = maxHeight ?: windowHeight * MAX_HEIGHT_SHARE

    return remember(document, chapter.imageSources, chapter.imageSizes, lineWidth, limit, density) {
        document
            .imagesByOffset()
            .entries
            .associate { (offset, image) ->
                val size = chapter.imageSizes[image.resource]
                val height =
                    size.shownHeight(lineWidth = lineWidth.toFloat(), maxHeight = limit, density = density.density)

                imageContentId(offset) to
                    InlineTextContent(
                        placeholder =
                            with(density) {
                                Placeholder(
                                    width = lineWidth.toSp(),
                                    height = height.toSp(),
                                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                                )
                            },
                    ) {
                        AsyncImage(
                            model = chapter.imageSources[image.resource],
                            contentDescription = image.alt,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().testTag(NOVEL_IMAGE_TAG),
                        )
                    }
            }
    }
}

/** One line of text for each horizontal rule of [document], with a line drawn across it in the text's color. */
@Composable
internal fun rememberInlineRules(
    document: NovelChapterDocument?,
    lineWidth: Int,
    color: Color,
): Map<String, InlineTextContent> {
    val density = LocalDensity.current

    return remember(document, lineWidth, color, density) {
        val placeholder =
            Placeholder(
                width = with(density) { lineWidth.toSp() },
                height = 1.em,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            )

        document?.ruleOffsets().orEmpty().associate { offset ->
            ruleContentId(offset) to
                InlineTextContent(placeholder = placeholder) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        TachiDivider(
                            modifier = Modifier.testTag(NOVEL_RULE_TAG),
                            color = color.copy(alpha = RULE_ALPHA),
                        )
                    }
                }
        }
    }
}

/** The height in pixels an image of this size takes in a line [lineWidth] pixels wide. */
internal fun NovelImageSize?.shownHeight(
    lineWidth: Float,
    maxHeight: Float,
    density: Float,
): Float {
    val width = if (this == null) lineWidth else minOf(a = lineWidth, b = width * density)
    val ratio = if (this == null) DEFAULT_HEIGHT_RATIO else height.toFloat() / this.width

    return (width * ratio).coerceIn(minimumValue = 1f, maximumValue = maxHeight.coerceAtLeast(1f))
}

/** The ruby spans of [chapter] outside its tables, whose annotations [rubyAnnotations] draws. */
internal fun rubySpans(chapter: NovelChapterText): List<NovelSpan> {
    val document = chapter.document?.takeIf { parsed -> parsed.text == chapter.text } ?: return emptyList()
    // A table's text sits under its grid placeholder, where the chapter layout has no line to draw above.
    val tables = document.gridTables().map { table -> table.start until table.start + table.length }

    return document
        .chapterSpans()
        .filter { span -> span.style == NovelStyle.RUBY && !span.value.isNullOrBlank() }
        .filter { span -> tables.none { table -> span.start in table } }
}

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
