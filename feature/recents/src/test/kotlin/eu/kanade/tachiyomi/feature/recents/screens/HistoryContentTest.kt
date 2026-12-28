package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class HistoryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<HistoryEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `a row opens what was read, its cover the work and its button goes on reading`() {
        show()

        composeRule.onNodeWithText("Blue Period").performClick()
        composeRule.onNodeWithContentDescription("Details of Blue Period").performClick()
        composeRule.onNodeWithContentDescription("Continue ${FRIEREN.title}").performClick()

        assertEquals(listOf("Blue Period/15", "Blue Period", "${FRIEREN.title}/41"), opened)
    }

    @Test
    fun `a row of several chapters opens to them`() {
        show()
        composeRule.onNodeWithText(FRIEREN.title).performClick()

        assertEquals(listOf<HistoryEvent>(HistoryEvent.ExpandToggled(FRIEREN_READ.key)), events)
    }

    @Test
    fun `a swipe removes the read date and undo puts it back`() {
        show()

        composeRule.onNodeWithText("Blue Period").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                HistoryEvent.ChaptersRemoved(work = BLUE.key, chapterPaths = listOf("/15")),
                HistoryEvent.ChaptersRestored(work = BLUE.key, chapters = BLUE_READ.readChapters),
            ),
            events,
        )
    }

    @Test
    fun `a screen reader removes all the chapters of a row without the swipe`() {
        show()

        composeRule
            .onNodeWithText(FRIEREN.title)
            .performCustomAccessibilityActionWithLabel("Remove from history")

        assertEquals(
            listOf<HistoryEvent>(
                HistoryEvent.ChaptersRemoved(work = FRIEREN.key, chapterPaths = listOf("/40", "/39", "/38")),
            ),
            events,
        )
    }

    @Test
    fun `a long press asks and can remove the whole series`() {
        show()

        composeRule.onNodeWithText("Blue Period").performTouchInput { longClick() }
        composeRule.onNodeWithText("Reset all chapters for this series").performClick()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(listOf<HistoryEvent>(HistoryEvent.WorkRemoved(BLUE.key)), events)
    }

    @Test
    fun `an empty list that has more reads on`() {
        show(HistoryUiState(today = TODAY, isLoading = false, hasMore = true, query = "zzz", readLimit = 200))
        composeRule.waitForIdle()

        assertEquals(listOf<HistoryEvent>(HistoryEvent.LoadMore), events)
    }

    private fun show(state: HistoryUiState = HISTORY_STATE) {
        val links =
            RecentsLinks(
                onWork = { work -> opened += work.title },
                onChapter = { work, path -> opened += work.title + path },
            )

        composeRule.setRecentsContent {
            HistoryContent(state = state, onEvent = { event -> events += event }, links = links, onBack = {})
        }
    }
}
