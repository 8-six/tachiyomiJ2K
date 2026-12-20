package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsRow
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class SuggestionsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SuggestionsEvent>()
    private var backs = 0

    @Test
    fun `each row names its source or tracker and where its works come from`() {
        show(suggestionsState())

        composeRule.onNodeWithTag(SUGGESTIONS_ROWS_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("MangaDex").assertIsDisplayed()
        composeRule.onNodeWithText("Title search").assertIsDisplayed()
        composeRule.onNodeWithText("AniList").assertIsDisplayed()
        composeRule.onAllNodesWithText("Recommendations").assertCountEquals(3)
    }

    @Test
    fun `a card opens its work and the arrow opens its row`() {
        show(suggestionsState())

        composeRule.onNodeWithText("Ao Haru Ride").performClick()
        composeRule.onNodeWithContentDescription("Show all of AniList").performClick()

        assertEquals(
            listOf(
                SuggestionsEvent.Clicked(suggestionsState().rows[0].items[0]),
                SuggestionsEvent.RowOpened("tracker_2"),
            ),
            events,
        )
    }

    @Test
    fun `an opened row shows as a grid and back closes it`() {
        show(suggestionsState().copy(openedRowId = SuggestionsRow.SOURCE_ROW_ID))

        composeRule.onNodeWithTag(SUGGESTIONS_GRID_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("MangaDex").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(listOf<SuggestionsEvent>(SuggestionsEvent.RowClosed), events)
        assertEquals(0, backs)
    }

    @Test
    fun `back leaves the screen from the rows`() {
        show(suggestionsState())
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `a failed row offers a retry`() {
        show(suggestionsState(trackerStatus = SuggestionsRow.Status.FAILED))
        composeRule.onNodeWithTag(SUGGESTIONS_ROW_RETRY_TAG).performClick()

        assertEquals(listOf<SuggestionsEvent>(SuggestionsEvent.RowRetried("tracker_2")), events)
    }

    @Test
    fun `without rows the screen says nothing related was found`() {
        show(SuggestionsUiState(title = "Blue Period", isLoadingRows = false))

        composeRule.onNodeWithText("No related works found").assertIsDisplayed()
    }

    private fun show(state: SuggestionsUiState) {
        composeRule.setContent {
            WithPaintedCovers {
                SuggestionsContent(state = state, onEvent = { event -> events += event }, onBack = { backs++ })
            }
        }

        composeRule.waitForIdle()
    }
}

internal fun suggestionsState(trackerStatus: SuggestionsRow.Status = SuggestionsRow.Status.LOADED): SuggestionsUiState {
    val loaded = loadedSuggestions()

    return SuggestionsUiState(
        title = "Blue Period",
        isLoadingRows = false,
        rows =
            listOf(
                SuggestionsRow(name = "MangaDex", status = SuggestionsRow.Status.LOADED, items = loaded.items),
                SuggestionsRow(
                    name = "AniList",
                    trackerId = 2,
                    status = trackerStatus,
                    items = if (trackerStatus == SuggestionsRow.Status.LOADED) loaded.relations else emptyList(),
                ),
                SuggestionsRow(name = "MyAnimeList", trackerId = 1, status = SuggestionsRow.Status.LOADED),
                SuggestionsRow(name = "Kitsu", trackerId = 3),
            ),
    )
}
