package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaReaderUiStateTest {
    private val pages = listOf("1", "2", "3")
    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = pages,
            currentPage = 1,
            hasPreviousChapter = true,
            hasNextChapter = true,
        )

    @Test
    fun `a loaded chapter replaces the loading state`() {
        val state =
            MangaReaderUiState().reduce(
                MangaReaderEvent.ChapterLoaded(
                    title = "Blue Period",
                    chapterTitle = "Chapter 3",
                    pages = pages,
                    page = 1,
                    hasPreviousChapter = true,
                    hasNextChapter = true,
                ),
            )

        assertEquals(loaded, state)
    }

    @Test
    fun `page events are clamped to the pages and other events leave the content`() {
        assertEquals(2, loaded.reduce(MangaReaderEvent.PageShown(10)).currentPage)
        assertEquals(0, loaded.reduce(MangaReaderEvent.PageShown(-1)).currentPage)
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PagePrefetchRequested(2)))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PauseRequested))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.NextChapterRequested))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PreviousChapterRequested))
        assertEquals(0, MangaReaderUiState().reduce(MangaReaderEvent.PageShown(1)).currentPage)
    }

    @Test
    fun `a late page result cannot replace the current page`() {
        val image = ImageBitmap(10, 10)
        val current = loaded.reduce(MangaReaderEvent.PageLoaded(index = 1, bitmap = image))
        val moved = current.reduce(MangaReaderEvent.PageShown(index = 2))
        val late = moved.reduce(MangaReaderEvent.PageLoaded(index = 1, bitmap = image))

        assertEquals(image, current.bitmap)
        assertNull(moved.bitmap)
        assertNull(late.bitmap)
        assertEquals(2, late.currentPage)
    }

    @Test
    fun `failure and loading clear the pages`() {
        val failed = loaded.reduce(MangaReaderEvent.LoadFailed(ReaderError.CONTENT_FILE_MISSING))
        val loading = loaded.reduce(MangaReaderEvent.Loading)

        assertEquals(ReaderError.CONTENT_FILE_MISSING, failed.error)
        assertEquals(false, failed.isLoading)
        assertEquals(emptyList<String>(), failed.pages)
        assertEquals(true, loading.isLoading)
        assertNull(loading.error)
        assertEquals(emptyList<ImageBitmap>(), loading.pages)
    }
}
