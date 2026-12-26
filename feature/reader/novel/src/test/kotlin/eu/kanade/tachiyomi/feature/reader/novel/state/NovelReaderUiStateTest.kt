package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelReaderUiStateTest {
    private val first = NovelChapterText(path = "/c1", title = "Chapter 1", text = "One.\n\nTwo.")
    private val loaded =
        NovelReaderUiState().reduce(
            NovelReaderEvent.ChapterLoaded(
                title = "Book",
                chapter = first,
                initialOffset = 6L,
                hasPreviousChapter = false,
                hasNextChapter = true,
            ),
        )

    private fun chapter(index: Int) =
        NovelChapterText(path = "/c$index", title = "Chapter $index", text = "Text $index")

    @Test
    fun `a loaded chapter sets the text, restored offset and a jump to it`() {
        assertFalse(loaded.isLoading)
        assertEquals("Book", loaded.title)
        assertEquals("Chapter 1", loaded.chapterTitle)
        assertEquals("One.\n\nTwo.", loaded.text)
        assertEquals(6L, loaded.offset)
        assertEquals(NovelJump(chapterPath = "/c1", offset = 6L, id = 1L), loaded.jump)
        assertEquals(60, loaded.progressPercent)
        assertTrue(loaded.isReady)
    }

    @Test
    fun `scroll and pause events keep the content`() {
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.EndReached))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.StartReached))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.ContentFitsViewport))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.PauseRequested))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.NextChapterRequested))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.PreviousChapterRequested))
    }

    @Test
    fun `a shown offset moves the progress only for the current chapter`() {
        val shown = loaded.reduce(NovelReaderEvent.OffsetShown(offset = 10L))
        val elsewhere = loaded.reduce(NovelReaderEvent.OffsetShown(offset = 2L, chapterPath = "/c2"))

        assertEquals(100, shown.progressPercent)
        assertEquals(loaded.jump, shown.jump)
        assertEquals(loaded, elsewhere)
    }

    @Test
    fun `failure and loading clear the text`() {
        val failed = loaded.reduce(NovelReaderEvent.LoadFailed(ReaderError.CONTENT_EMPTY))
        val loading = loaded.reduce(NovelReaderEvent.Loading)

        assertEquals(ReaderError.CONTENT_EMPTY, failed.error)
        assertFalse(failed.isLoading)
        assertEquals("", failed.text)
        assertTrue(loading.isLoading)
        assertNull(loading.error)
        assertEquals("", loading.text)
    }

    @Test
    fun `a failure stops the auto scroll and names the chapter that failed`() {
        val failed =
            loaded
                .copy(isAutoScrolling = true)
                .reduce(
                    NovelReaderEvent.LoadFailed(
                        error = ReaderError.CONTENT_NETWORK,
                        title = "Book",
                        chapterTitle = "Chapter 2",
                    ),
                )

        assertFalse(failed.isAutoScrolling)
        assertEquals("Book", failed.title)
        assertEquals("Chapter 2", failed.chapterTitle)
    }

    @Test
    fun `a selected progress moves the offset and asks the viewer to jump`() {
        val selected = loaded.reduce(NovelReaderEvent.ProgressSelected(fraction = 0.5f))

        assertEquals(5L, selected.offset)
        assertEquals(NovelJump(chapterPath = "/c1", offset = 5L, id = 2L), selected.jump)
        assertEquals(50, selected.progressPercent)
    }

    @Test
    fun `appending keeps two chapters ahead and one behind the current one`() {
        val window =
            (2..4).fold(loaded) { state, index ->
                state.reduce(NovelReaderEvent.ChapterAppended(chapter(index)))
            }

        assertEquals(listOf("/c1", "/c2", "/c3"), window.chapters.map { it.path })

        val changed =
            window.reduce(
                NovelReaderEvent.CurrentChapterChanged(
                    chapterPath = "/c3",
                    offset = 0L,
                    hasPreviousChapter = true,
                    hasNextChapter = true,
                ),
            )
        val moved =
            changed
                .reduce(NovelReaderEvent.ChapterAppended(chapter(4)))
                .reduce(NovelReaderEvent.ChapterAppended(chapter(5)))

        assertEquals(listOf("/c2", "/c3", "/c4", "/c5"), moved.chapters.map { it.path })
        assertEquals("/c3", moved.currentChapterPath)
    }

    @Test
    fun `a prepended chapter goes first and duplicates are ignored`() {
        val second = loaded.reduce(NovelReaderEvent.ChapterPrepended(chapter(0)))

        assertEquals(listOf("/c0", "/c1"), second.chapters.map { it.path })
        assertEquals(second, second.reduce(NovelReaderEvent.ChapterPrepended(chapter(0))))
        assertEquals(second.chapters, second.reduce(NovelReaderEvent.ChapterAppended(first)).chapters)
    }

    @Test
    fun `append errors show until retried`() {
        val started = loaded.reduce(NovelReaderEvent.AppendStarted)
        val failed = started.reduce(NovelReaderEvent.AppendFailed(ReaderError.CONTENT_EMPTY))
        val retried = failed.reduce(NovelReaderEvent.AppendRetried)

        assertTrue(started.isAppending)
        assertFalse(failed.isAppending)
        assertEquals(ReaderError.CONTENT_EMPTY, failed.appendError)
        assertNull(retried.appendError)
    }

    @Test
    fun `leaving the continuous mode keeps the position and drops the other chapters`() {
        val window =
            loaded
                .reduce(NovelReaderEvent.ChapterAppended(chapter(2)))
                .reduce(NovelReaderEvent.AppendFailed(ReaderError.CONTENT_EMPTY))
        val paged = window.reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED))

        assertEquals(NovelReadingMode.PAGED, paged.settings.readingMode)
        assertEquals(listOf("/c1"), paged.chapters.map { it.path })
        assertEquals(6L, paged.offset)
        assertEquals(NovelJump(chapterPath = "/c1", offset = 6L, id = 2L), paged.jump)
        assertNull(paged.appendError)

        val back = paged.reduce(NovelReaderEvent.ReadingModeSelected(null))

        assertEquals(NovelReadingMode.CONTINUOUS, back.settings.readingMode)
        assertNull(back.settings.seriesReadingMode)
    }

    @Test
    fun `picking the open mode again keeps the page number`() {
        val paged =
            loaded
                .reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED))
                .reduce(NovelReaderEvent.PageShown(index = 0, count = 32))

        assertEquals(paged.page, paged.reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED)).page)
        assertNull(paged.reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.CHAPTER)).page)
    }

    @Test
    fun `changed settings keep the reading mode and jump back to the position`() {
        val paged = loaded.reduce(NovelReaderEvent.ReadingModeSelected(NovelReadingMode.PAGED))
        val bigger =
            paged.reduce(
                NovelReaderEvent.SettingsChanged(
                    NovelReaderSettings(textSize = 24, seriesReadingMode = NovelReadingMode.CHAPTER),
                ),
            )

        assertEquals(24, bigger.settings.textSize)
        assertEquals(NovelReadingMode.PAGED, bigger.settings.readingMode)
        assertEquals(NovelJump(chapterPath = "/c1", offset = 6L, id = 3L), bigger.jump)
    }

    @Test
    fun `menu and settings sheet toggle`() {
        val menu = loaded.reduce(NovelReaderEvent.MenuToggled)
        val sheet = menu.reduce(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = true))

        assertTrue(menu.isMenuVisible)
        assertFalse(menu.reduce(NovelReaderEvent.MenuToggled).isMenuVisible)
        assertTrue(sheet.isSettingsSheetVisible)
        assertFalse(
            sheet.reduce(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)).isSettingsSheetVisible,
        )
    }

    // Equal states are what let Compose skip the list and its chapters while the reader scrolls.
    @Test
    fun `scrolled lines leave the text state as it was`() {
        val state = NovelReaderUiState(isLoading = false)

        assertEquals(state.forText(), state.copy(offset = 120L).forText())
    }

    @Test
    fun `the pager still gets its offset`() {
        val state =
            NovelReaderUiState(
                isLoading = false,
                settings = NovelReaderSettings(defaultReadingMode = NovelReadingMode.PAGED),
            )

        assertEquals(120L, state.copy(offset = 120L).forText().offset)
    }

    @Test
    fun `an error brings the bars back with the toolbars`() {
        assertEquals(false, NovelReaderUiState(isLoading = false).isChromeVisible)
        assertEquals(true, NovelReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY).isChromeVisible)
    }
}
