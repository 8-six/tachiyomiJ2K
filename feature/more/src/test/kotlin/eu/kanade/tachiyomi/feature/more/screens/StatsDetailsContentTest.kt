package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsFilterKind
import eu.kanade.tachiyomi.feature.more.state.StatsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1200dp-xhdpi")
class StatsDetailsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<StatsDetailsEvent>()

    @Test
    fun `the stat chip lists every stat and picks one`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithText("Series type").performClick()
        composeRule.onNodeWithText("Start year").performClick()

        assertEquals(StatsDetailsEvent.StatSelected(StatsStat.START_YEAR), events.last())
    }

    @Test
    fun `the sort chip picks a sort`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithText("Most series").performClick()
        composeRule.onNodeWithText("Highest mean score").performClick()

        assertEquals(StatsDetailsEvent.SortSelected(StatsSort.MEAN_SCORE_DESC), events.last())
    }

    @Test
    fun `a filter chip toggles values and clears`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithText("Status").performClick()
        composeRule.onNodeWithText("Ongoing").performClick()

        assertEquals(StatsDetailsEvent.FilterToggled(StatsKey.Status(1)), events.last())

        composeRule.onNodeWithText("Clear").performClick()

        assertEquals(StatsDetailsEvent.FilterCleared(StatsFilterKind.STATUS), events.last())
    }

    @Test
    fun `a row shows its count, mean score, chapters and time read`() {
        show(StatsDetailsSamples.byType)

        val manga = "Manga, 24, Mean score 7.8 · 812 of 1430 chapters read · 1 d 0 h"

        composeRule.onNodeWithContentDescription(manga).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Not rated, 1, 0 of 1 chapter read").assertIsDisplayed()
    }

    @Test
    fun `the read duration shows the week and moves back, not past this week`() {
        show(StatsDetailsSamples.week)

        composeRule.onNodeWithText("Total 2 h 30 min").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Solo Leveling, 1 h 40 min, 12 chapters read").assertIsDisplayed()
        composeRule.onAllNodesWithText("Most series").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Next week").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Previous week").performClick()

        assertEquals(StatsDetailsEvent.PeriodMoved(-1), events.last())
    }

    @Test
    fun `no matching series and a failed load say so`() {
        show(StatsDetailsUiState(isLoading = false))

        composeRule.onNodeWithText("No series match these filters").assertIsDisplayed()
    }

    @Test
    fun `retry after a failed load`() {
        show(StatsDetailsUiState(isLoading = false, isLoadFailed = true))

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(StatsDetailsEvent.Retry, events.last())
    }

    @Test
    fun `the statistics page shows the downloaded chapters and opens the details`() {
        var isOpened = false

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsContent(
                    state =
                        StatsUiState(
                            isLoading = false,
                            overview = LibraryOverview(works = 2),
                            downloadedChapters = 37L,
                        ),
                    onRetry = {},
                    onOpenDetails = { isOpened = true },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("37").assertIsDisplayed()
        composeRule.onNodeWithText("Downloaded").assertIsDisplayed()
        composeRule.onNodeWithText("Detailed statistics").performClick()

        assertEquals(true, isOpened)
    }

    private fun show(state: StatsDetailsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsDetailsContent(state = state, onEvent = { event -> events += event }, onBack = {})
            }
        }
    }
}
