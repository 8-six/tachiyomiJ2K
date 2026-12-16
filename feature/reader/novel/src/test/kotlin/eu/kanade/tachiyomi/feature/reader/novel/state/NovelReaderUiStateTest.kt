package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelReaderUiStateTest {
    private val loaded =
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapterTitle = "Chapter 1",
            text = "One.\n\nTwo.",
            initialOffset = 6L,
            hasPreviousChapter = false,
            hasNextChapter = true,
        )

    @Test
    fun `a loaded chapter sets the text and restored offset`() {
        val state =
            NovelReaderUiState().reduce(
                NovelReaderEvent.ChapterLoaded(
                    title = "Book",
                    chapterTitle = "Chapter 1",
                    text = "One.\n\nTwo.",
                    initialOffset = 6L,
                    hasPreviousChapter = false,
                    hasNextChapter = true,
                ),
            )

        assertEquals(loaded, state)
    }

    @Test
    fun `scroll and pause events keep the content`() {
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.OffsetShown(6L)))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.EndReached))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.ContentFitsViewport))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.PauseRequested))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.NextChapterRequested))
        assertEquals(loaded, loaded.reduce(NovelReaderEvent.PreviousChapterRequested))
    }

    @Test
    fun `failure and loading clear the text`() {
        val failed = loaded.reduce(NovelReaderEvent.LoadFailed(ReaderError.CONTENT_EMPTY))
        val loading = loaded.reduce(NovelReaderEvent.Loading)

        assertEquals(ReaderError.CONTENT_EMPTY, failed.error)
        assertEquals(false, failed.isLoading)
        assertEquals("", failed.text)
        assertEquals(true, loading.isLoading)
        assertNull(loading.error)
        assertEquals("", loading.text)
    }
}
