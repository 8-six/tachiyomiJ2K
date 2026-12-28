package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.feature.recents.components.RECENTS_FILTER_TAG
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class UpcomingContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<UpcomingEvent>()
    private val opened = mutableListOf<String>()

    @Test
    fun `each release says its chapter and pace, and opens its work`() {
        show()

        composeRule.onNodeWithText("Chapter 88 • Weekly").assertExists()
        composeRule.onNodeWithText("Chapter 16 • Every 2 weeks").assertExists()
        composeRule.onNodeWithText("Witch Hat Atelier").performClick()

        assertEquals(listOf("Witch Hat Atelier"), opened)
    }

    @Test
    fun `the filter picks a type`() {
        show()

        composeRule.press(RECENTS_FILTER_TAG)
        composeRule.onNodeWithText("Novel").performClick()

        assertEquals(listOf<UpcomingEvent>(UpcomingEvent.KindPicked(RecentsKindFilter.NOVEL)), events)
    }

    @Test
    fun `without a novel there is no filter`() {
        show(UPCOMING_STATE.copy(hasNovels = false))

        composeRule.onNodeWithContentDescription("Filter").assertDoesNotExist()
    }

    private fun show(state: UpcomingUiState = UPCOMING_STATE) =
        composeRule.setRecentsContent {
            UpcomingContent(
                state = state,
                onEvent = { event -> events += event },
                onWorkClick = { work -> opened += work.title },
                onBack = {},
            )
        }
}
