package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The scroll handle lies over the rows' download buttons on a phone: a tap reaches the button, a drag scrolls. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-port-mdpi")
class EntryFastScrollerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntryChapterEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `a tap on a download button beside the handle queues its chapter`() {
        show()
        val handle = handleBounds()
        val button = buttonUnder(handle)
        val tap = button.intersect(handle).center

        composeRule.onRoot().performTouchInput { click(tap) }

        val event = events.single() as EntryChapterEvent.DownloadRequested

        assertEquals(EntryDownloadAction.DOWNLOAD, event.action)
        assertEquals(emptyList<String>(), opened)
    }

    @Test
    fun `a drag on the handle scrolls the chapters and presses nothing`() {
        show()
        val before = handleBounds()

        composeRule.onRoot().performTouchInput {
            down(before.center)
            moveTo(before.center + Offset(x = 0f, y = DRAG / 2f))
            moveTo(before.center + Offset(x = 0f, y = DRAG))
        }

        composeRule.waitForIdle()

        val dragged = handleBounds()

        composeRule.onRoot().performTouchInput { up() }

        assertTrue("$before did not move: $dragged", dragged.top > before.top + DRAG / 2f)
        assertEquals(emptyList<EntryChapterEvent>(), events)
        assertEquals(emptyList<String>(), opened)
    }

    private fun show() {
        composeRule.setContent {
            EntryWithCover(
                state = fullPage(),
                actions =
                    EntryActions(
                        onChapterClick = { path -> opened += path },
                        onChapterEvent = { event -> events += event },
                    ),
            )
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(SCROLLED_INDEX)
        composeRule.waitForIdle()
    }

    private fun handleBounds(): Rect =
        composeRule.onNodeWithTag(ENTRY_FAST_SCROLLER_TAG).fetchSemanticsNode().boundsInRoot

    private fun buttonUnder(handle: Rect): Rect {
        val nodes = composeRule.onAllNodes(hasContentDescription("Download")).fetchSemanticsNodes()
        val button =
            nodes
                .map { node -> node.boundsInRoot }
                .firstOrNull { bounds -> !bounds.intersect(handle).isEmpty }

        return checkNotNull(button) { "no download button under $handle: ${nodes.map { it.boundsInRoot }}" }
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val SCROLLED_INDEX = 20
        const val DRAG = 200f
    }
}
