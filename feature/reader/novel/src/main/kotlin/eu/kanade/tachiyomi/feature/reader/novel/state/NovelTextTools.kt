package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The side effects of the text tools: highlights saved through [store], and chapters outside the window opened
 * through [openChapter] at a stored offset or at an anchor of its document. The reducer already applied each event to
 * the state.
 */
internal class NovelTextTools(
    private val key: WorkKey,
    private val store: NovelHighlightStore,
    private val scope: CoroutineScope,
    private val state: () -> NovelReaderUiState,
    private val onEvent: (NovelReaderEvent) -> Unit,
    private val openChapter: (chapterPath: String, offset: Long?, anchor: String?) -> Unit,
) {
    fun load() {
        scope.launch { onEvent(NovelReaderToolEvent.HighlightsLoaded(store.highlights(key))) }
    }

    fun handle(event: NovelReaderToolEvent) {
        when (event) {
            is NovelReaderToolEvent.HighlightRequested -> save(color = event.color, note = event.note)

            is NovelReaderToolEvent.HighlightEdited -> update(event)

            is NovelReaderToolEvent.HighlightDeleted -> delete(event.id)

            is NovelReaderToolEvent.HighlightOpened -> openHighlight(event.id)

            is NovelReaderToolEvent.ContentsEntrySelected -> openIfNotLoaded(event.chapterPath, 0L)

            is NovelReaderToolEvent.LinkTapped -> openLinked(event)

            is NovelReaderToolEvent.HighlightsLoaded,
            is NovelReaderToolEvent.ContentsLoaded,
            is NovelReaderToolEvent.SelectionStarted,
            is NovelReaderToolEvent.SelectionExtended,
            NovelReaderToolEvent.SelectionCleared,
            is NovelReaderToolEvent.HighlightTapped,
            NovelReaderToolEvent.HighlightEditorDismissed,
            is NovelReaderToolEvent.SheetChanged,
            is NovelReaderToolEvent.SearchVisibilityChanged,
            is NovelReaderToolEvent.SearchQueryChanged,
            NovelReaderToolEvent.SearchNext,
            NovelReaderToolEvent.SearchPrevious,
            is NovelReaderToolEvent.SearchResultPicked,
            is NovelReaderToolEvent.ImageTapped,
            is NovelReaderToolEvent.ImageExportRequested,
            is NovelReaderToolEvent.ImageExported,
            NovelReaderToolEvent.ImageOutcomeShown,
            NovelReaderToolEvent.PopupDismissed,
            -> Unit
        }
    }

    private fun save(
        color: NovelHighlightColor,
        note: String?,
    ) {
        val current = state()
        val selection = current.tools.selection ?: return
        val chapter = current.chapters.firstOrNull { it.path == selection.chapterPath } ?: return
        // Stored like progress, as flat-text offsets; the quoted passage finds it again in the shown text.
        val record =
            HighlightRecord(
                workKey = key,
                chapterPath = selection.chapterPath,
                start = chapter.storedOffset(selection.start.toLong()).toInt(),
                end = chapter.storedOffset(selection.end.toLong()).toInt(),
                text = chapter.text.substring(startIndex = selection.start, endIndex = selection.end),
                color = color.ordinal,
                note = cleanNote(note),
                dateCreated = System.currentTimeMillis(),
            )

        onEvent(NovelReaderToolEvent.SelectionCleared)
        scope.launch {
            store.add(record)
            onEvent(NovelReaderToolEvent.HighlightsLoaded(store.highlights(key)))
        }
    }

    private fun update(event: NovelReaderToolEvent.HighlightEdited) {
        val note = cleanNote(event.note)

        scope.launch { store.update(id = event.id, color = event.color.ordinal, note = note) }
    }

    private fun delete(id: Long) {
        scope.launch { store.delete(id) }
    }

    private fun openHighlight(id: Long) {
        val highlight = state().tools.highlights.firstOrNull { record -> record.id == id } ?: return

        openIfNotLoaded(chapterPath = highlight.chapterPath, offset = highlight.start.toLong())
    }

    private fun openLinked(event: NovelReaderToolEvent.LinkTapped) {
        val current = state()
        val destination = current.linkDestination(chapterPath = event.chapterPath, target = event.target) ?: return

        if (current.chapters.none { chapter -> chapter.path == destination.chapterPath }) {
            openChapter(destination.chapterPath, null, destination.anchor)
        }
    }

    private fun openIfNotLoaded(
        chapterPath: String,
        offset: Long,
    ) {
        if (state().chapters.none { chapter -> chapter.path == chapterPath }) openChapter(chapterPath, offset, null)
    }
}
