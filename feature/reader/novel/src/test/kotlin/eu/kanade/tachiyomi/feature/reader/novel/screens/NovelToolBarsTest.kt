package eu.kanade.tachiyomi.feature.reader.novel.screens

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.reader.novel.components.NOVEL_SEARCH_FIELD_TAG
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class NovelToolBarsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var back: OnBackPressedDispatcher
    private var state by mutableStateOf(
        NovelReaderUiState(
            isLoading = false,
            title = "Book",
            chapters = listOf(NovelChapterText(path = "/c1", title = "Chapter 1", text = "The rain kept falling.")),
            currentChapterPath = "/c1",
        ),
    )

    @Test
    fun `the search bar slides away with the words it searched`() {
        show()
        send(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true))
        send(NovelReaderToolEvent.SearchQueryChanged("rain"))

        val top = searchTop()

        composeRule.mainClock.autoAdvance = false
        send(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false))
        composeRule.mainClock.advanceTimeBy(HALFWAY_MILLIS)

        composeRule.onNodeWithTag(NOVEL_SEARCH_FIELD_TAG).assertTextContains("rain")
        assertTrue(searchTop() < top)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(NOVEL_SEARCH_FIELD_TAG).assertDoesNotExist()
    }

    @Test
    fun `back closes the selection, not the reader`() {
        show()
        send(NovelReaderToolEvent.SelectionStarted(chapterPath = "/c1", offset = 5))
        composeRule.onNodeWithContentDescription("Green highlight").assertExists()

        composeRule.runOnUiThread { back.onBackPressed() }
        composeRule.waitForIdle()

        assertNull(state.tools.selection)
        composeRule.onNodeWithContentDescription("Green highlight").assertDoesNotExist()
    }

    @Test
    fun `a match at the top of the scrolled text shows under the search bar`() {
        state = state.copy(settings = NovelReaderSettings(seriesReadingMode = NovelReadingMode.CHAPTER))

        assertMatchShows()
    }

    @Test
    fun `a match at the top of a page shows under the search bar`() {
        state = state.copy(settings = NovelReaderSettings(seriesReadingMode = NovelReadingMode.PAGED))

        assertMatchShows()
    }

    // The chapter's first line has the match, so the text itself has to stand under the bar.
    private fun assertMatchShows() {
        show()

        val restTop = textTop()

        send(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true))
        send(NovelReaderToolEvent.SearchQueryChanged("rain"))
        assertTrue(textTop() >= searchBottom())

        send(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = false))
        assertEquals(restTop, textTop())
    }

    private fun textTop(): Dp = composeRule.onNodeWithText("The rain", substring = true).getUnclippedBoundsInRoot().top

    private fun searchBottom(): Dp = composeRule.onNodeWithTag(NOVEL_SEARCH_FIELD_TAG).getUnclippedBoundsInRoot().bottom

    private fun searchTop(): Float =
        composeRule
            .onNodeWithTag(NOVEL_SEARCH_FIELD_TAG)
            .getUnclippedBoundsInRoot()
            .top
            .value

    private fun send(event: NovelReaderToolEvent) {
        composeRule.runOnUiThread { state = state.reduce(event) }
        composeRule.waitForIdle()
    }

    private fun show() {
        composeRule.setContent {
            back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher

            TachiTheme(darkTheme = false, dynamicColor = false) {
                NovelReaderContent(
                    state = state,
                    onEvent = { event -> state = state.reduce(event) },
                    onBack = {},
                )
            }
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val HALFWAY_MILLIS = 100L
    }
}
