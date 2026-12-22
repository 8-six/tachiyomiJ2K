package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument

/**
 * Selection, highlights, search and contents of the reader; [editingId] is the highlight whose editor is open. [popup]
 * is the footnote, external link or illustration a tap opened.
 */
@Immutable
data class NovelTextToolsState(
    val highlights: List<HighlightRecord> = emptyList(),
    val selection: NovelTextSelection? = null,
    val editingId: Long? = null,
    val search: NovelSearchState = NovelSearchState(),
    val sheet: NovelToolSheet = NovelToolSheet.NONE,
    val contents: List<NovelTocEntry> = emptyList(),
    val popup: NovelPopup? = null,
    val imageOutcome: NovelImageOutcome? = null,
) {
    val editing: HighlightRecord?
        get() = editingId?.let { id -> highlights.firstOrNull { highlight -> highlight.id == id } }
}

/** The highlights of [chapterPath], for drawing them on its text. */
fun NovelTextToolsState.highlightsOf(chapterPath: String): List<HighlightRecord> =
    highlights.filter { highlight -> highlight.chapterPath == chapterPath }

/** The highlights of [chapterPath] at their offsets in the shown text of [document], when it has one. */
internal fun NovelTextToolsState.shownHighlightsOf(
    chapterPath: String,
    document: NovelChapterDocument?,
): List<HighlightRecord> = highlightsOf(chapterPath).map { highlight -> highlight.shownIn(document) }
