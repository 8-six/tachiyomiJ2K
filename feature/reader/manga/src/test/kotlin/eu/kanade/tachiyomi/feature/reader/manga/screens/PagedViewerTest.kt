package eu.kanade.tachiyomi.feature.reader.manga.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.manga.components.MANGA_READER_PAGER_TAG
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.reduce
import eu.kanade.tachiyomi.feature.reader.manga.state.tapAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h800dp-mdpi")
class PagedViewerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var state by mutableStateOf(
        MangaReaderUiState(
            isLoading = false,
            title = "Work",
            chapterTitle = "Chapter 1",
            pages = List(PAGES) { page -> "$page" },
            pageImages = (0 until PAGES).associateWith { page(width = 400, height = 800) },
            currentPage = 2,
            viewerFlags = ReadingMode.LEFT_TO_RIGHT.flagValue,
            settings = MangaReaderSettings(doubleTapMillis = 0),
        ),
    )

    @Test
    fun `taps faster than the page turns each turn a page`() {
        show()

        composeRule.mainClock.autoAdvance = false
        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        advance(50)
        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        advance(50)
        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(5, state.currentPage)
    }

    @Test
    fun `a tap on a page that still turns turns one more`() {
        show()

        composeRule.mainClock.autoAdvance = false
        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        advance(60)
        touch { click(Offset(x = 380f, y = 400f)) }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(4, state.currentPage)
    }

    @Test
    fun `a turn that a finger takes back does not count for the next tap`() {
        show()

        composeRule.mainClock.autoAdvance = false
        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        advance(50)
        touch {
            down(Offset(x = 100f, y = 400f))
            repeat(10) { moveBy(Offset(x = 28f, y = 0f)) }
        }

        advance(500)
        touch { up() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        val stopped = state.currentPage

        reduce(MangaReaderEvent.Tapped(x = 0.9f, y = 0.5f))
        composeRule.waitForIdle()

        assertEquals(stopped + 1, state.currentPage)
    }

    @Test
    fun `a swiped page hides the menu and one picked on the slider keeps it`() {
        state = state.copy(isMenuVisible = true)
        show()

        assertTrue(state.isMenuVisible)

        reduce(MangaReaderEvent.PageSelected(4))
        composeRule.waitForIdle()

        assertEquals(4, state.currentPage)
        assertTrue(state.isMenuVisible)

        touch { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(5, state.currentPage)
        assertFalse(state.isMenuVisible)
    }

    @Test
    fun `a pan that reaches the edge of a zoomed page does not turn it and the next one does`() {
        show()
        touch { doubleClick(center) }
        composeRule.waitForIdle()

        touch { drag(from = 390f, to = 10f) }
        composeRule.waitForIdle()

        assertEquals(2, state.currentPage)

        touch { drag(from = 390f, to = 10f) }
        composeRule.waitForIdle()

        assertEquals(3, state.currentPage)
    }

    @Test
    fun `a tap zone first moves across a zoomed page and turns it at the edge`() {
        state = state.copy(settings = state.settings.copy(isPanNavigated = true))
        show()
        touch { doubleClick(center) }
        composeRule.waitForIdle()

        tapRight()
        assertEquals(2, state.currentPage)

        tapRight()
        assertEquals(3, state.currentPage)
    }

    @Test
    fun `a page fitted to the width fills it and starts at its top`() {
        val tall = page(width = 200, height = 800)

        state =
            state.copy(
                pageImages = mapOf(2 to tall),
                settings = state.settings.copy(pageScale = PageScale.FIT_WIDTH),
            )
        show()

        val before = pageTop()

        // The reader scrolls down a page that goes on below the screen.
        touch { swipe(start = Offset(x = 200f, y = 700f), end = Offset(x = 200f, y = 100f), durationMillis = 400) }
        composeRule.waitForIdle()

        assertEquals(0f, before.value, 1f)
        assertTrue(pageTop() < before)
        assertEquals(2, state.currentPage)
    }

    @Test
    fun `a left to right comic turns to the left on a phone set to a right to left language`() {
        show(direction = LayoutDirection.Rtl)

        touch { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(3, state.currentPage)
    }

    private fun tapRight() {
        touch { click(Offset(x = 380f, y = 400f)) }
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()
    }

    private fun pageTop(): Dp =
        composeRule.onNodeWithContentDescription("Page 3 of $PAGES").getUnclippedBoundsInRoot().top

    private fun TouchInjectionScope.drag(
        from: Float,
        to: Float,
    ) = swipe(start = Offset(x = from, y = 400f), end = Offset(x = to, y = 400f), durationMillis = 300)

    private fun touch(gesture: TouchInjectionScope.() -> Unit) {
        composeRule.onNodeWithTag(MANGA_READER_PAGER_TAG).performTouchInput(gesture)
    }

    // Lets what was just asked reach the viewer, and its animation run for a while.
    private fun advance(millis: Long) {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(millis)
    }

    // What the view model does with the events of the viewer.
    private fun reduce(event: MangaReaderEvent) {
        val asked =
            if (event is MangaReaderEvent.Tapped) {
                MangaReaderEvent.ActionRequested(state.tapAction(x = event.x, y = event.y))
            } else {
                event
            }

        state = state.reduce(asked)
    }

    private fun show(direction: LayoutDirection = LayoutDirection.Ltr) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                TachiTheme(dynamicColor = false) {
                    MangaReaderContent(state = state, onEvent = ::reduce, onBack = {})
                }
            }
        }

        composeRule.waitForIdle()
    }

    private fun page(
        width: Int,
        height: Int,
    ) = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

    private companion object {
        const val PAGES = 8
    }
}
