package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument

/**
 * A range of a chapter's shown text painted behind the letters: a highlight in its [colorIndex], a search match or
 * the selection. Marks are drawn in list order and translucent, so overlapping ones show through each other.
 */
@Immutable
data class NovelTextMark(
    val start: Int,
    val end: Int,
    val kind: NovelMarkKind,
    val colorIndex: Int = 0,
)

/**
 * The highlights in the order they are layered: longer ones below shorter ones, and the newer of two equal ranges on
 * top. The top one under a tap is what the tap edits, so a highlight inside another stays reachable.
 */
internal fun List<HighlightRecord>.inLayerOrder(): List<HighlightRecord> =
    sortedWith(
        compareByDescending<HighlightRecord> { highlight -> highlight.end - highlight.start }
            .thenBy { highlight -> highlight.id ?: Long.MAX_VALUE }
            .thenBy { highlight -> highlight.dateCreated },
    )

/** The top highlight of the layers that covers [offset]. */
internal fun List<HighlightRecord>.topmostAt(offset: Int): HighlightRecord? =
    inLayerOrder().lastOrNull { highlight -> offset in highlight.start until highlight.end }

/**
 * The marks of [chapterPath] in drawing order: its highlights in layer order at their offsets in the shown text of
 * [document], then the search matches, then the selection on top. Ranges are kept inside [length].
 */
internal fun NovelTextToolsState.marksOf(
    chapterPath: String,
    document: NovelChapterDocument?,
    length: Int,
): List<NovelTextMark> {
    val highlights =
        shownHighlightsOf(chapterPath, document).inLayerOrder().map { highlight ->
            NovelTextMark(
                start = highlight.start,
                end = highlight.end,
                kind = NovelMarkKind.HIGHLIGHT,
                colorIndex = highlight.color,
            )
        }

    val matches =
        if (search.chapterPath == chapterPath) {
            search.matches.mapIndexed { index, match ->
                val kind = if (index == search.index) NovelMarkKind.CURRENT_MATCH else NovelMarkKind.MATCH

                NovelTextMark(start = match.start, end = match.end, kind = kind)
            }
        } else {
            emptyList()
        }

    val selected =
        selection
            ?.takeIf { selected -> selected.chapterPath == chapterPath }
            ?.let { selected ->
                NovelTextMark(start = selected.start, end = selected.end, kind = NovelMarkKind.SELECTION)
            }

    return (highlights + matches + listOfNotNull(selected)).clippedTo(start = 0, end = length)
}

/**
 * The parts of these marks between [start] and [end], in the same order. A mark that runs over the edge of a page is
 * cut at it, so each page paints its own part; marks with nothing left are dropped.
 */
internal fun List<NovelTextMark>.clippedTo(
    start: Int,
    end: Int,
): List<NovelTextMark> =
    mapNotNull { mark ->
        val from = mark.start.coerceIn(minimumValue = start, maximumValue = end)
        val to = mark.end.coerceIn(minimumValue = from, maximumValue = end)

        when {
            to <= from -> null
            from == mark.start && to == mark.end -> mark
            else -> mark.copy(start = from, end = to)
        }
    }
