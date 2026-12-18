package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import eu.kanade.tachiyomi.core.novel.text.NovelBionic
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelTextToolsState
import eu.kanade.tachiyomi.feature.reader.novel.state.shownHighlightsOf

private const val HIGHLIGHT_ALPHA = 0.45f
private const val SELECTION_ALPHA = 0.35f
private const val MATCH_ALPHA = 0.3f
private val BionicStyle = SpanStyle(fontWeight = FontWeight.Bold)

/** The highlight's color as drawn behind text, light enough for dark text and paper. */
internal fun NovelHighlightColor.background(): Color = Color(argb).copy(alpha = HIGHLIGHT_ALPHA)

@get:StringRes
internal val NovelHighlightColor.labelRes: Int
    get() =
        when (this) {
            NovelHighlightColor.YELLOW -> R.string.novel_reader_highlight_yellow
            NovelHighlightColor.GREEN -> R.string.novel_reader_highlight_green
            NovelHighlightColor.BLUE -> R.string.novel_reader_highlight_blue
            NovelHighlightColor.PINK -> R.string.novel_reader_highlight_pink
        }

/**
 * [text] of [chapterPath] with its [document]'s styles and links, and its highlights, search matches and selection
 * drawn behind the letters. [accent] is the theme color for links, the selection and the shown match.
 */
internal fun decoratedText(
    chapterPath: String,
    text: String,
    document: NovelChapterDocument?,
    tools: NovelTextToolsState,
    accent: Color,
): AnnotatedString =
    buildAnnotatedString {
        append(text)

        // A document parsed from other text than the one shown would put its styles on the wrong letters.
        val shownDocument = document?.takeIf { parsed -> parsed.text == text }

        if (shownDocument != null) addDocumentStyles(document = shownDocument, linkColor = accent)

        tools.shownHighlightsOf(chapterPath, shownDocument).forEach { highlight ->
            addBackground(highlight, text.length)
        }

        val search = tools.search

        if (search.chapterPath == chapterPath) {
            search.matches.forEachIndexed { index, match ->
                val color =
                    if (index ==
                        search.index
                    ) {
                        accent.copy(alpha = SELECTION_ALPHA * 2)
                    } else {
                        accent.copy(alpha = MATCH_ALPHA)
                    }

                addStyle(style = SpanStyle(background = color), start = match.start, end = match.end)
            }
        }

        tools.selection?.takeIf { selection -> selection.chapterPath == chapterPath }?.let { selection ->
            addStyle(
                style = SpanStyle(background = accent.copy(alpha = SELECTION_ALPHA)),
                start = selection.start.coerceAtMost(text.length),
                end = selection.end.coerceAtMost(text.length),
            )
        }
    }

/** This text with the start of each word drawn bold when [isBionic] is on; the letters themselves stay the same. */
internal fun AnnotatedString.withBionic(isBionic: Boolean): AnnotatedString =
    if (isBionic) {
        val ranges = NovelBionic.boldRanges(text)

        buildAnnotatedString {
            append(this@withBionic)

            for (index in ranges.indices step 2) {
                addStyle(style = BionicStyle, start = ranges[index], end = ranges[index + 1])
            }
        }
    } else {
        this
    }

/** The highlight under [offset] of [chapter]'s shown text, the latest one when several overlap. */
internal fun NovelTextToolsState.highlightAt(
    chapter: NovelChapterText,
    offset: Int,
): HighlightRecord? =
    shownHighlightsOf(chapter.path, chapter.document?.takeIf { parsed -> parsed.text == chapter.text })
        .lastOrNull { highlight -> offset in highlight.start until highlight.end }

private fun AnnotatedString.Builder.addBackground(
    highlight: HighlightRecord,
    length: Int,
) {
    val start = highlight.start.coerceIn(minimumValue = 0, maximumValue = length)
    val end = highlight.end.coerceIn(minimumValue = start, maximumValue = length)

    addStyle(
        style = SpanStyle(background = NovelHighlightColor.fromIndex(highlight.color).background()),
        start = start,
        end = end,
    )
}
