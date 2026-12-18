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
import eu.kanade.tachiyomi.feature.reader.novel.state.topmostAt

private const val HIGHLIGHT_ALPHA = 0.45f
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
 * [text] with its [document]'s styles and links, [accent] being the theme color for links. Highlights, search matches
 * and the selection are painted behind the laid out text instead (see [textMarks]), so changing them never lays the
 * chapter out again.
 */
internal fun decoratedText(
    text: String,
    document: NovelChapterDocument?,
    accent: Color,
): AnnotatedString =
    buildAnnotatedString {
        // A document parsed from other text than the one shown would put its styles on the wrong letters.
        val shownDocument = document?.takeIf { parsed -> parsed.text == text }

        append(text.withoutTableBreaks(shownDocument))

        if (shownDocument != null) addDocumentStyles(document = shownDocument, linkColor = accent)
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

/** The highlight under [offset] of [chapter]'s shown text, the top one of the layers when several overlap. */
internal fun NovelTextToolsState.highlightAt(
    chapter: NovelChapterText,
    offset: Int,
): HighlightRecord? =
    shownHighlightsOf(chapter.path, chapter.document?.takeIf { parsed -> parsed.text == chapter.text })
        .topmostAt(offset)
