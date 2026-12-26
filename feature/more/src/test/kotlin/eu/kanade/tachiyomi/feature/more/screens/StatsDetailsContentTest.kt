package eu.kanade.tachiyomi.feature.more.screens

import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.data.LibraryOverview
import eu.kanade.tachiyomi.core.data.stats.StatsKey
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.data.stats.StatsStat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsEvent
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsRow
import eu.kanade.tachiyomi.feature.more.state.StatsDetailsUiState
import eu.kanade.tachiyomi.feature.more.state.StatsFilterKind
import eu.kanade.tachiyomi.feature.more.state.StatsLabel
import eu.kanade.tachiyomi.feature.more.state.StatsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h1200dp-450dpi", fontScale = 0.85f)
class StatsDetailsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<StatsDetailsEvent>()
    private val libraries = mutableListOf<Pair<String, LibraryScope>>()

    @Test
    fun `the stat chip keeps the app's chip height and a 48 dp touch target`() {
        show(StatsDetailsSamples.byType)

        composeRule
            .onNodeWithText("Series type")
            .assertHeightIsEqualTo(FilterChipDefaults.Height)
            .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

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

        composeRule.onNodeWithText("Most entries").performClick()
        composeRule.onNodeWithText("Mean tracking score").performClick()

        assertEquals(StatsDetailsEvent.SortSelected(StatsSort.MEAN_SCORE_DESC), events.last())
    }

    @Test
    fun `a filter chip toggles values and clears`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithText("Completed").performClick()
        composeRule.onNodeWithText("Ongoing").performClick()

        assertEquals(StatsDetailsEvent.FilterToggled(StatsKey.Status(1)), events.last())

        composeRule.onNodeWithText("Clear").performClick()

        assertEquals(StatsDetailsEvent.FilterCleared(StatsFilterKind.STATUS), events.last())
    }

    @Test
    fun `a row shows its count, mean score, chapters and time read`() {
        show(StatsDetailsSamples.byType)

        val manga = "Manga, 24 (70.6%), Mean score 7.8 · 812 of 1430 chapters read · 1d"

        composeRule.onNodeWithContentDescription(manga).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Not rated, 1 (2.9%) · 0 of 1 chapter read").assertIsDisplayed()
    }

    @Test
    fun `the read duration shows the week and moves back, not past this week`() {
        show(StatsDetailsSamples.week)

        composeRule.onNodeWithText("Total 2h 30min").assertIsDisplayed()
        composeRule
            .onNodeWithContentDescription("01., Solo Leveling, 1h 40min, Webtoons · 12 chapters read")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Most entries").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("Next week").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Previous week").performClick()

        assertEquals(StatsDetailsEvent.PeriodMoved(-1), events.last())
        composeRule.onNodeWithContentDescription("Previous day").performClick()

        assertEquals(StatsDetailsEvent.PeriodShifted(-1), events.last())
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
        composeRule.onNodeWithText("Downloaded chapters").assertIsDisplayed()
        composeRule.onNodeWithText("Statistics details").performClick()

        assertEquals(true, isOpened)
    }

    @Test
    fun `an active filter chip shows its chosen value and clears with its close icon`() {
        show(StatsDetailsSamples.byType.copy(filters = listOf(StatsDetailsSamples.statuses)))

        composeRule.onNodeWithText("Completed").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Clear")[0].performClick()

        assertEquals(StatsDetailsEvent.FilterCleared(StatsFilterKind.STATUS), events.last())
    }

    @Test
    fun `several chosen values show the count and clear all resets every filter`() {
        val twoStatuses =
            StatsDetailsSamples.statuses.copy(
                choices =
                    StatsDetailsSamples.statuses.choices.map { choice ->
                        if (choice.key == StatsKey.Status(1)) choice.copy(isSelected = true) else choice
                    },
            )

        show(StatsDetailsSamples.byType.copy(filters = listOf(twoStatuses)))

        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithText("Clear all").performClick()

        assertEquals(StatsDetailsEvent.FiltersCleared, events.last())
    }

    @Test
    fun `the search field sits inside the toolbar height`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithContentDescription("Search").performClick()
        val field = composeRule.onNode(hasSetTextAction()).assertIsDisplayed()
        val height = field.getUnclippedBoundsInRoot().height

        assertTrue("The search field is $height high", height <= 57.dp)
    }

    @Test
    fun `search filters the rows by label`() {
        show(StatsDetailsSamples.byType)

        composeRule.onNodeWithContentDescription("Search").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("webtoon")

        composeRule
            .onNodeWithContentDescription("Manga, 24 (70.6%), Mean score 7.8 · 812 of 1430 chapters read · 1d")
            .assertDoesNotExist()
        composeRule
            .onNodeWithContentDescription("Webtoon, 9 (100%) · 240 of 600 chapters read · 2h")
            .assertIsDisplayed()
    }

    @Test
    fun `the week day chips emit the picked day`() {
        show(StatsDetailsSamples.week)

        composeRule.onNodeWithText("13").performClick()

        assertEquals(StatsDetailsEvent.DaySelected(LocalDate.of(2026, 12, 13)), events.last())
    }

    @Test
    fun `a read duration work row opens the entry`() {
        var opened: WorkKey? = null

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsDetailsContent(
                    state = StatsDetailsSamples.week,
                    onEvent = {},
                    onBack = {},
                    onOpenWork = { key -> opened = key },
                    onOpenLibrary = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithContentDescription("02., Frieren, 50min, MangaDex · 3 chapters read").performClick()

        assertEquals(WorkKey(sourceId = 6L, path = "/frieren"), opened)
    }

    @Test
    fun `a score opens its works under the score and its star`() {
        val scope = LibraryScope(score = 8)

        show(group(stat = StatsStat.SCORE, label = "8", scope = scope))
        composeRule.onNodeWithContentDescription("8★", substring = true).performClick()

        assertEquals(listOf("8★" to scope), libraries)
    }

    @Test
    fun `a length opens its works under the number of chapters`() {
        val scope = LibraryScope(chapters = 11..25)

        show(group(stat = StatsStat.LENGTH, label = "11–25", scope = scope))
        composeRule.onNodeWithContentDescription("11–25", substring = true).performClick()

        assertEquals(listOf("11–25 chapters" to scope), libraries)
    }

    private fun group(
        stat: StatsStat,
        label: String,
        scope: LibraryScope,
    ): StatsDetailsUiState =
        StatsDetailsUiState(
            isLoading = false,
            stat = stat,
            rows = listOf(StatsDetailsRow(label = StatsLabel.Named(label), count = 2, scope = scope)),
        )

    private fun show(state: StatsDetailsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                StatsDetailsContent(
                    state = state,
                    onEvent = { event -> events += event },
                    onBack = {},
                    onOpenWork = {},
                    onOpenLibrary = { title, scope -> libraries += title to scope },
                )
            }
        }
    }
}
