package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MangaReaderUiStateTest {
    private val pages = listOf("1", "2", "3")
    private val next =
        ChapterTransition(side = TransitionSide.NEXT, fromTitle = "Chapter 3", toTitle = null, missingChapters = 0)
    private val loaded =
        MangaReaderUiState(
            isLoading = false,
            title = "Blue Period",
            chapterTitle = "Chapter 3",
            pages = pages,
            currentPage = 1,
            hasPreviousChapter = true,
            hasNextChapter = true,
            nextTransition = next,
            tapZonesMode = ReadingMode.RIGHT_TO_LEFT,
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
                    nextTransition = next,
                ),
            )

        assertEquals(loaded, state)
        assertEquals(2, state.currentItem)
        assertEquals(4, state.lastItem)
    }

    @Test
    fun `page events are clamped to the pages and other events leave the content`() {
        assertEquals(2, loaded.reduce(MangaReaderEvent.PageShown(10)).currentPage)
        assertEquals(0, loaded.reduce(MangaReaderEvent.PageShown(-1)).currentPage)
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PagePrefetchRequested(2)))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PauseRequested))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.NextChapterRequested))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.PreviousChapterRequested))
        assertEquals(loaded, loaded.reduce(MangaReaderEvent.Tapped(x = 0.5f, y = 0.5f)))
        assertEquals(0, MangaReaderUiState().reduce(MangaReaderEvent.PageShown(1)).currentPage)
    }

    @Test
    fun `the shown image follows the current page among the kept images`() {
        val image = ImageBitmap(10, 10)
        val decoded = loaded.reduce(MangaReaderEvent.PageImagesChanged(mapOf(1 to image)))
        val moved = decoded.reduce(MangaReaderEvent.PageShown(index = 2))
        val empty = MangaReaderUiState().reduce(MangaReaderEvent.PageImagesChanged(mapOf(1 to image)))

        assertSame(image, decoded.bitmap)
        assertNull(moved.bitmap)
        assertTrue(empty.pageImages.isEmpty())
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
        assertEquals(emptyList<String>(), loading.pages)
        assertNull(loading.nextTransition)
    }

    @Test
    fun `the end of the last chapter shows the menu and a page hides the transition`() {
        val last = loaded.copy(hasNextChapter = false)
        val atEnd = last.reduce(MangaReaderEvent.TransitionShown(TransitionSide.NEXT))
        val atStart = loaded.reduce(MangaReaderEvent.TransitionShown(TransitionSide.PREVIOUS))
        val back = atEnd.reduce(MangaReaderEvent.PageShown(2))

        assertTrue(atEnd.isMenuVisible)
        assertEquals(TransitionSide.NEXT, atEnd.shownTransition)
        assertEquals(atEnd.lastItem, atEnd.currentItem)
        assertFalse(atStart.isMenuVisible)
        assertEquals(0, atStart.currentItem)
        assertNull(back.shownTransition)
        assertEquals(3, back.currentItem)
    }

    @Test
    fun `the slider jumps without animation and taps move with the page transition setting`() {
        val slid = loaded.reduce(MangaReaderEvent.PageSelected(0))
        val tapped = slid.reduce(MangaReaderEvent.ActionRequested(ReaderAction.NEXT))
        val still = loaded.copy(settings = MangaReaderSettings(isPageTransitionAnimated = false))

        assertEquals(ReaderMove.ToItem(id = 1L, item = 1, isAnimated = false, isMenuKept = true), slid.move)
        assertEquals(ReaderMove.ToItem(id = 2L, item = 2, isAnimated = true), tapped.move)
        assertEquals(
            ReaderMove.ToItem(id = 1L, item = 3, isAnimated = false),
            still.reduce(MangaReaderEvent.ActionRequested(ReaderAction.NEXT)).move,
        )
    }

    @Test
    fun `a long strip scrolls by taps and hides the menu past the threshold`() {
        val strip = loaded.copy(viewerFlags = ReadingMode.WEBTOON.flagValue, isMenuVisible = true)
        val threshold = strip.settings.hideThreshold.toFloat()

        assertEquals(
            ReaderMove.Scroll(id = 1L, direction = -1, isAnimated = true),
            strip.reduce(MangaReaderEvent.ActionRequested(ReaderAction.PREVIOUS)).move,
        )
        assertTrue(strip.reduce(MangaReaderEvent.Scrolled(threshold)).isMenuVisible)
        assertFalse(strip.reduce(MangaReaderEvent.Scrolled(-threshold - 1f)).isMenuVisible)
    }

    @Test
    fun `the menu toggles and the settings sheet opens and closes`() {
        val shown = loaded.reduce(MangaReaderEvent.ActionRequested(ReaderAction.TOGGLE_MENU))
        val sheet = shown.reduce(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = true))

        assertTrue(shown.isMenuVisible)
        assertFalse(shown.reduce(MangaReaderEvent.MenuVisibilityChanged(isVisible = false)).isMenuVisible)
        assertTrue(sheet.isSettingsSheetVisible)
        assertFalse(
            sheet.reduce(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)).isSettingsSheetVisible,
        )
    }

    @Test
    fun `series choices change only their own bits of the viewer flags`() {
        val settings = MangaReaderSettings(defaultReadingMode = ReadingMode.LEFT_TO_RIGHT.flagValue)
        val opened = loaded.reduce(MangaReaderEvent.SettingsLoaded(settings = settings, viewerFlags = 0))
        val webtoon = opened.reduce(MangaReaderEvent.ReadingModeSelected(ReadingMode.WEBTOON))
        val locked = webtoon.reduce(MangaReaderEvent.OrientationSelected(ReaderOrientation.LOCKED_LANDSCAPE))
        val reset = locked.reduce(MangaReaderEvent.ReadingModeSelected(null))

        assertEquals(ReadingMode.LEFT_TO_RIGHT, opened.readingMode)
        assertEquals(ReaderOrientation.FREE, opened.orientation)
        assertEquals(ReadingMode.WEBTOON, locked.readingMode)
        assertEquals(ReaderOrientation.LOCKED_LANDSCAPE, locked.orientation)
        assertEquals(ReadingMode.LEFT_TO_RIGHT, reset.readingMode)
        assertEquals(ReaderOrientation.LOCKED_LANDSCAPE.flagValue, reset.viewerFlags)
    }

    // Equal states are what let Compose skip the pages while a sheet or an overlay changes.
    @Test
    fun `what only the overlays show leaves the pages state as it was`() {
        val state = MangaReaderUiState(isLoading = false, pages = listOf("1", "2"))
        val changed = state.copy(isSettingsSheetVisible = true, isChapterListVisible = true, flashCount = 3)

        assertEquals(state.forPages(), changed.forPages())
    }

    @Test
    fun `the viewer pages are planned once for a state`() {
        val state = MangaReaderUiState(isLoading = false, pages = listOf("1", "2"))

        assertSame(state.viewerPages, state.viewerPages)
    }

    @Test
    fun `an error brings the bars back with the toolbars`() {
        assertEquals(false, MangaReaderUiState(isLoading = false).isChromeVisible)
        assertEquals(true, MangaReaderUiState(isLoading = false, error = ReaderError.CONTENT_EMPTY).isChromeVisible)
    }
}
