package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ViewerPagesStateTest {
    private val doubleLtr =
        MangaReaderUiState(
            isLoading = false,
            pages = List(6) { page -> "$page" },
            currentPage = 4,
            settings =
                MangaReaderSettings(
                    defaultReadingMode = ReadingMode.LEFT_TO_RIGHT.flagValue,
                    pageLayout = PageLayout.DOUBLE_PAGES,
                ),
        )

    @Test
    fun `a spread is one viewer item and reports its first page`() {
        assertEquals(4, doubleLtr.viewerPages.size)
        assertEquals(3, doubleLtr.currentItem)
        assertEquals(3, doubleLtr.companionPage)
        assertEquals(MangaReaderEvent.PageShown(3), doubleLtr.itemShownEvent(3))
        assertEquals(5, doubleLtr.lastItem)
    }

    @Test
    fun `a page decoded wide stays alone for the rest of the chapter`() {
        val wide =
            doubleLtr
                .reduce(MangaReaderEvent.PageImagesChanged(mapOf(2 to ImageBitmap(width = 400, height = 300))))
                .reduce(MangaReaderEvent.PageImagesChanged(emptyMap()))

        assertEquals(setOf(2), wide.widePages)
        assertEquals(ViewerPage.Single(2), wide.viewerPages[wide.itemOfPage(2) - 1])
        assertEquals(emptySet<Int>(), wide.reduce(MangaReaderEvent.Loading).widePages)
    }

    @Test
    fun `automatic layout follows the screen and a long strip keeps single pages`() {
        val automatic =
            doubleLtr.reduce(MangaReaderEvent.ImageSettingChanged(ImageSettingChange.Layout(PageLayout.AUTOMATIC)))
        val webtoon = doubleLtr.copy(viewerFlags = ReadingMode.WEBTOON.flagValue)

        assertNull(automatic.companionPage)
        assertEquals(3, automatic.reduce(MangaReaderEvent.LandscapeChanged(isLandscape = true)).companionPage)
        assertEquals(6, webtoon.viewerPages.size)
    }
}
