package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.FoldArea
import eu.kanade.tachiyomi.core.ui.components.LocalFoldArea
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_DESCRIPTION_TOGGLE_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The header beside its chapters, as J2K shows them on a tablet in landscape. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w1280dp-h800dp-land-mdpi")
class EntryPanesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a landscape tablet shows the header left of the chapters`() {
        show()

        val header = composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).getUnclippedBoundsInRoot()
        val chapters = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).getUnclippedBoundsInRoot()

        assertTrue("$header overlaps $chapters", header.right <= chapters.left)
        assertTrue("$header is not the narrower pane", header.right < chapters.right - chapters.left)
    }

    @Test
    fun `the header stays while the chapters scroll`() {
        show()
        val before = composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(SCROLLED_INDEX)

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).assertIsDisplayed()
        assertEquals(before, composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot())
    }

    @Test
    fun `the only read button is in the header and opens its chapter`() {
        val opened = mutableListOf<String>()

        show(actions = EntryActions(onChapterClick = { path -> opened += path }))
        composeRule.onAllNodesWithTag(ENTRY_READ_BUTTON_TAG).assertCountEquals(1)
        composeRule
            .onNode(hasTestTag(ENTRY_READ_BUTTON_TAG) and hasAnyAncestor(hasTestTag(ENTRY_HEADER_PANE_TAG)))
            .performClick()

        assertEquals(listOf("/41"), opened)
    }

    @Test
    fun `the description is open with nothing to fold`() {
        show()

        composeRule.onNodeWithText("what others spent their lives on", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag(ENTRY_DESCRIPTION_TOGGLE_TAG).assertDoesNotExist()
    }

    @Test
    fun `the chapter count and filter head the chapter pane`() {
        show()

        composeRule
            .onNode(hasContentDescription("Filter and sort") and hasAnyAncestor(hasTestTag(ENTRY_CHAPTERS_TAG)))
            .performClick()

        composeRule.onNodeWithText("By upload date").assertExists()
    }

    @Test
    fun `the scroll handle covers no chapter button`() {
        show()

        val handle = composeRule.onNodeWithTag(ENTRY_FAST_SCROLLER_TAG).getUnclippedBoundsInRoot()
        val row = composeRule.onNodeWithText("Chapter 48").getUnclippedBoundsInRoot()

        assertTrue("$handle covers $row", row.right <= handle.left)
    }

    @Test
    fun `picked chapters keep the header read button`() {
        show(state = fullPage().copy(selection = EntrySelection(paths = setOf("/48"))))

        composeRule.onAllNodesWithTag(ENTRY_READ_BUTTON_TAG).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi")
    fun `a portrait tablet keeps one list`() {
        show()

        composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w412dp-h915dp-port-mdpi")
    fun `a portrait phone keeps one list`() {
        show()

        composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w915dp-h412dp-land-mdpi")
    fun `a landscape phone keeps one list`() {
        show()

        composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).assertDoesNotExist()
        // J2K keeps its read button there too.
        composeRule.onNodeWithContentDescription("Continue: chapter 41").assertHasClickAction()
    }

    @Test
    fun entryPanes() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun entryPanesNovelDark() {
        show(state = fullPage(MediaKind.NOVEL), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w1280dp-h800dp-land-mdpi", fontScale = 1.3f)
    fun entryPanesPtBrFontScale() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryPanesScrolled() {
        show()
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(SCROLLED_INDEX)
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w841dp-h701dp-land-mdpi")
    fun `a hinge parts the panes`() {
        show(fold = FoldArea(left = 420, right = 450))

        val header = composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).getUnclippedBoundsInRoot()
        val chapters = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).getUnclippedBoundsInRoot()

        assertEquals(420.dp, header.right)
        assertTrue("$chapters starts on the hinge", chapters.left >= 450.dp)
    }

    @Test
    @Config(qualifiers = "w841dp-h701dp-land-mdpi")
    fun `a hinge parts the panes of a right to left layout`() {
        show(fold = FoldArea(left = 420, right = 450), direction = LayoutDirection.Rtl)

        val header = composeRule.onNodeWithTag(ENTRY_HEADER_PANE_TAG).getUnclippedBoundsInRoot()
        val chapters = composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).getUnclippedBoundsInRoot()

        assertEquals(450.dp, header.left)
        assertTrue("$chapters ends on the hinge", chapters.right <= 420.dp)
    }

    // The inner screen of a foldable: the narrowest window that takes two panes.
    @Test
    @Config(qualifiers = "w841dp-h701dp-land-mdpi")
    fun entryPanesFoldable() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: EntryUiState = fullPage(),
        actions: EntryActions = EntryActions(tracking = EntryTracking(linkedCount = 1)),
        darkTheme: Boolean = false,
        fold: FoldArea? = null,
        direction: LayoutDirection = LayoutDirection.Ltr,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalFoldArea provides fold, LocalLayoutDirection provides direction) {
                EntryWithCover(
                    state = state,
                    actions = actions,
                    darkTheme = darkTheme,
                    suggestions = loadedSuggestions(),
                )
            }
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val SCROLLED_INDEX = 20
    }
}
