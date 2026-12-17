package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.highlight.NovelHighlightColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NovelTextToolsReducerTest {
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val text = "The quick brown fox. The lazy dog sleeps.\n\nThe end."
    private val ready =
        NovelReaderUiState(
            isLoading = false,
            chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = text)),
            currentChapterPath = "/c1",
        )

    @Test
    fun `long press selects the word and dragging extends it word by word in both directions`() {
        val started = ready.reduce(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c1", offset = 11))
        val forward = started.reduce(NovelReaderToolEvent.SelectionExtended(offset = 17))
        val backward = forward.reduce(NovelReaderToolEvent.SelectionExtended(offset = 1))

        assertEquals(NovelTextSelection(chapterPath = "/c1", start = 10, end = 15), started.tools.selection)
        assertEquals("brown fox", selected(forward))
        assertEquals("The quick brown", selected(backward))
        assertNull(backward.reduce(NovelReaderToolEvent.SelectionCleared).tools.selection)
    }

    @Test
    fun `a long press on white space selects nothing`() {
        val state = ready.reduce(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c1", offset = 42))

        assertNull(state.tools.selection)
    }

    @Test
    fun `tapping a highlight opens its editor and editing or deleting it closes the editor`() {
        val loaded = ready.reduce(NovelReaderToolEvent.HighlightsLoaded(listOf(highlight(id = 1L), highlight(id = 2L))))
        val editing = loaded.reduce(NovelReaderToolEvent.HighlightTapped(id = 2L))
        val edited =
            editing.reduce(
                NovelReaderToolEvent.HighlightEdited(id = 2L, color = NovelHighlightColor.PINK, note = "  Note  "),
            )
        val deleted =
            edited.reduce(NovelReaderToolEvent.HighlightTapped(id = 1L)).reduce(
                NovelReaderToolEvent.HighlightDeleted(id = 1L),
            )

        assertEquals(2L, editing.tools.editing?.id)
        assertNull(edited.tools.editingId)
        assertEquals(NovelHighlightColor.PINK.ordinal, edited.tools.highlights[1].color)
        assertEquals("Note", edited.tools.highlights[1].note)
        assertEquals(listOf(2L), deleted.tools.highlights.map { it.id })
        assertNull(deleted.tools.editingId)
    }

    @Test
    fun `search starts at the first match after the position and wraps both ways`() {
        val searched =
            ready
                .copy(offset = 5L)
                .reduce(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true))
                .reduce(NovelReaderToolEvent.SearchQueryChanged("the"))
        val next = searched.reduce(NovelReaderToolEvent.SearchNext)
        val wrapped = next.reduce(NovelReaderToolEvent.SearchNext)
        val back = wrapped.reduce(NovelReaderToolEvent.SearchPrevious)
        val closed = back.reduce(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false))

        assertEquals(
            listOf(0, 21, 43),
            searched.tools.search.matches
                .map { it.start },
        )
        assertEquals(
            21,
            searched.tools.search.current
                ?.start,
        )
        assertEquals(21L, searched.jump?.offset)
        assertEquals(43L, next.jump?.offset)
        assertEquals(
            0,
            wrapped.tools.search.current
                ?.start,
        )
        assertEquals(
            43,
            back.tools.search.current
                ?.start,
        )
        assertEquals(NovelSearchState(), closed.tools.search)
    }

    @Test
    fun `search with no match keeps the position`() {
        val state = ready.reduce(NovelReaderToolEvent.SearchQueryChanged("zebra"))

        assertNull(state.tools.search.current)
        assertNull(state.jump)
        assertEquals(state, state.reduce(NovelReaderToolEvent.SearchNext))
    }

    @Test
    fun `a loaded chapter from the contents jumps to its start and closes the sheet`() {
        val state =
            ready
                .copy(offset = 30L)
                .reduce(NovelReaderToolEvent.SheetChanged(NovelToolSheet.CONTENTS))
                .reduce(NovelReaderToolEvent.ContentsEntrySelected(chapterPath = "/c1"))
        val elsewhere = ready.reduce(NovelReaderToolEvent.ContentsEntrySelected(chapterPath = "/c9"))

        assertEquals(NovelToolSheet.NONE, state.tools.sheet)
        assertEquals(NovelJump(chapterPath = "/c1", offset = 0L, id = 1L), state.jump)
        assertNull(elsewhere.jump)
    }

    @Test
    fun `opening a highlight in a loaded chapter jumps to its start`() {
        val state =
            ready
                .reduce(NovelReaderToolEvent.HighlightsLoaded(listOf(highlight(id = 4L, start = 21))))
                .reduce(NovelReaderToolEvent.HighlightOpened(id = 4L))

        assertEquals(21L, state.jump?.offset)
    }

    @Test
    fun `an open search runs again on the next loaded chapter`() {
        val searched =
            ready.reduce(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true)).reduce(
                NovelReaderToolEvent.SearchQueryChanged("dog"),
            )
        val next =
            searched.reduce(
                NovelReaderEvent.ChapterLoaded(
                    title = "Work",
                    chapter = NovelChapterText(path = "/c2", title = "Chapter 2", text = "A dog and a dog."),
                    initialOffset = 0L,
                    hasPreviousChapter = true,
                    hasNextChapter = false,
                ),
            )

        assertEquals("/c2", next.tools.search.chapterPath)
        assertEquals(
            listOf(2, 12),
            next.tools.search.matches
                .map { it.start },
        )
    }

    private fun selected(state: NovelReaderUiState): String? =
        state.tools.selection?.let { selection ->
            text.substring(startIndex = selection.start, endIndex = selection.end)
        }

    private fun highlight(
        id: Long,
        start: Int = 0,
    ) = HighlightRecord(id = id, workKey = key, chapterPath = "/c1", start = start, end = start + 3, text = "The")
}
