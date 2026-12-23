package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor

/** Selection, highlights, search and contents. Offsets are into the text of the chapter they name. */
sealed interface NovelReaderToolEvent : NovelReaderEvent {
    data class HighlightsLoaded(
        val highlights: List<HighlightRecord>,
    ) : NovelHighlightEvent

    data class ContentsLoaded(
        val contents: List<NovelTocEntry>,
    ) : NovelContentsEvent

    /** A long press picked the word at [offset]. */
    data class SelectionStarted(
        val chapterPath: String,
        val offset: Int,
    ) : NovelSelectionEvent

    /** Dragging after the long press reached [offset] of the selected chapter. */
    data class SelectionExtended(
        val offset: Int,
    ) : NovelSelectionEvent

    data object SelectionCleared : NovelSelectionEvent

    /** Saves the selection as a highlight. */
    data class HighlightRequested(
        val color: NovelHighlightColor,
        val note: String? = null,
    ) : NovelSelectionEvent

    /** A tap on a highlight opens its editor. */
    data class HighlightTapped(
        val id: Long,
    ) : NovelHighlightEvent

    data class HighlightEdited(
        val id: Long,
        val color: NovelHighlightColor,
        val note: String?,
    ) : NovelHighlightEvent

    data class HighlightDeleted(
        val id: Long,
    ) : NovelHighlightEvent

    data object HighlightEditorDismissed : NovelHighlightEvent

    /** Opens the highlight's chapter at its start. */
    data class HighlightOpened(
        val id: Long,
    ) : NovelHighlightEvent

    data class SheetChanged(
        val sheet: NovelToolSheet,
    ) : NovelContentsEvent

    data class SearchVisibilityChanged(
        val isOpen: Boolean,
    ) : NovelSearchEvent

    data class SearchQueryChanged(
        val query: String,
    ) : NovelSearchEvent

    data object SearchNext : NovelSearchEvent

    data object SearchPrevious : NovelSearchEvent

    /** A match picked from the list of all of them. */
    data class SearchResultPicked(
        val index: Int,
    ) : NovelSearchEvent

    /** Opens the chapter from the contents at its start. */
    data class ContentsEntrySelected(
        val chapterPath: String,
    ) : NovelContentsEvent

    /** A tap on a link of [chapterPath]. */
    data class LinkTapped(
        val chapterPath: String,
        val target: LinkTarget,
    ) : NovelContentsEvent

    /** A tap on an illustration, to show it on its own. */
    data class ImageTapped(
        val source: String,
        val description: String?,
    ) : NovelContentsEvent

    /** Saves or shares the illustration shown full screen. */
    data class ImageExportRequested(
        val source: String,
        val isShare: Boolean,
    ) : NovelContentsEvent

    data class ImageExported(
        val outcome: NovelImageOutcome,
    ) : NovelContentsEvent

    data object ImageOutcomeShown : NovelContentsEvent

    data object PopupDismissed : NovelContentsEvent
}
