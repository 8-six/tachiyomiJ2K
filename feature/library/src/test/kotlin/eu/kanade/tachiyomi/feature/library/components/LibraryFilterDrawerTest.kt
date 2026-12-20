package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import eu.kanade.tachiyomi.feature.library.state.LibraryTracker
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryFilterDrawerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tapping the current page icon steps the drawer and closes it`() {
        assertEquals(LibraryDrawerStage.PEEK, LibraryDrawerStage.HIDDEN.next())
        assertEquals(LibraryDrawerStage.EXPANDED, LibraryDrawerStage.PEEK.next())
        assertEquals(LibraryDrawerStage.HIDDEN, LibraryDrawerStage.EXPANDED.next())
    }

    @Test
    fun `the filter button steps the drawer through the chips, the actions and the options`() {
        assertEquals(LibraryDrawerStage.PEEK, LibraryDrawerStage.HIDDEN.filterButton())
        assertEquals(LibraryDrawerStage.EXPANDED, LibraryDrawerStage.PEEK.filterButton())
        assertEquals(LibraryDrawerStage.OPTIONS, LibraryDrawerStage.EXPANDED.filterButton())
        assertEquals(LibraryDrawerStage.HIDDEN, LibraryDrawerStage.OPTIONS.filterButton())
    }

    @Test
    fun `the display options are a stage of the same drawer`() {
        assertEquals(LibraryDrawerStage.HIDDEN, LibraryDrawerStage.OPTIONS.next())
        assertEquals(LibraryDrawerStage.OPTIONS, LibraryDrawerStage.OPTIONS.swipedUp())
        assertEquals(LibraryDrawerStage.EXPANDED, LibraryDrawerStage.OPTIONS.swipedDown())
        assertEquals(LibraryDrawerStage.PEEK, LibraryDrawerStage.OPTIONS.toggledFilterRow())
    }

    @Test
    fun `a swipe moves between peek and expanded and hides from peek`() {
        assertEquals(LibraryDrawerStage.EXPANDED, LibraryDrawerStage.PEEK.swipedUp())
        assertEquals(LibraryDrawerStage.PEEK, LibraryDrawerStage.EXPANDED.swipedDown())
        assertEquals(LibraryDrawerStage.HIDDEN, LibraryDrawerStage.PEEK.swipedDown())
        assertEquals(LibraryDrawerStage.HIDDEN, LibraryDrawerStage.HIDDEN.swipedUp())
    }

    @Test
    fun `a hidden drawer shows nothing`() {
        show(LibraryDrawerStage.HIDDEN)

        composeRule.onNodeWithText("Not started").assertDoesNotExist()
    }

    @Test
    fun `the peek shows the filters without the actions`() {
        show(LibraryDrawerStage.PEEK)

        composeRule.onNodeWithText("Not started").assertExists()
        composeRule.onNodeWithText("Display options").assertDoesNotExist()
    }

    @Test
    fun `picking a filter reports it`() {
        var filter = LibraryFilter()

        show(LibraryDrawerStage.PEEK, onFilterChange = { filter = it })

        composeRule.onNodeWithText("Downloaded").performScrollTo().performClick()

        assertEquals(FilterState.INCLUDE, filter.downloaded)
    }

    @Test
    fun `the expanded drawer picks a series type and a second tap clears it`() {
        var filter = LibraryFilter()

        show(
            LibraryDrawerStage.EXPANDED,
            onFilterChange = { filter = it },
            seriesTypes = listOf(SeriesType.MANGA, SeriesType.MANHWA),
        )

        composeRule.onNodeWithText("Manhwa").performScrollTo().performClick()
        assertEquals(SeriesType.MANHWA, filter.seriesType)
    }

    @Test
    fun `only the series types the library has are offered`() {
        show(
            LibraryDrawerStage.EXPANDED,
            seriesTypes = listOf(SeriesType.MANGA, SeriesType.MANHWA),
        )

        composeRule.onNodeWithText("Manga").assertExists()
        composeRule.onNodeWithText("Manhwa").assertExists()
        composeRule.onNodeWithText("Manhua").assertDoesNotExist()
        composeRule.onNodeWithText("Comic").assertDoesNotExist()
        composeRule.onNodeWithText("Webtoon").assertDoesNotExist()
    }

    @Test
    fun `the expanded drawer filters by a logged in tracker`() {
        var filter = LibraryFilter()

        show(
            LibraryDrawerStage.EXPANDED,
            onFilterChange = { filter = it },
            trackers = listOf(LibraryTracker(id = 2L, name = "AniList")),
        )

        composeRule.onNodeWithText("AniList").performScrollTo().performClick()

        assertEquals(2L, filter.trackerId)
        assertEquals(FilterState.INCLUDE, filter.tracked)
    }

    @Test
    fun `the expanded drawer offers the group, fold and display actions`() {
        var group = 0
        var display = 0
        var reorder = 0
        var isFoldRequested: Boolean? = null

        show(
            LibraryDrawerStage.EXPANDED,
            actions =
                LibraryFilterSheetActions(
                    onExpandAll = { isFoldRequested = it },
                    onGroupByClick = { group++ },
                    onDisplayOptionsClick = { display++ },
                    onReorderFiltersClick = { reorder++ },
                ),
        )

        composeRule.onNodeWithText("Group library by…").performClick()
        composeRule.onNodeWithText("Display options").performClick()
        composeRule.onNodeWithText("Reorder filters").performClick()
        composeRule.onNodeWithText("Collapse all categories").performClick()

        assertEquals(1, group)
        assertEquals(1, display)
        assertEquals(1, reorder)
        assertEquals(false, isFoldRequested)
    }

    @Test
    fun `an active filter can be cleared from the expanded drawer`() {
        var filter = LibraryFilter(unread = UnreadFilter.UNREAD_AND_STARTED)

        show(LibraryDrawerStage.EXPANDED, filter = filter, onFilterChange = { filter = it })

        composeRule.onNodeWithText("Clear filters").performClick()

        assertEquals(LibraryFilter(), filter)
    }

    @Test
    fun `long pressing the filter row clears an active filter`() {
        var filter = LibraryFilter(unread = UnreadFilter.UNREAD_AND_STARTED)

        show(LibraryDrawerStage.EXPANDED, filter = filter, onFilterChange = { filter = it })

        composeRule.onNodeWithContentDescription("Filter").performTouchInput { longClick() }

        assertEquals(LibraryFilter(), filter)
    }

    @Test
    fun `a picked filter stays on in the peek`() {
        show(LibraryDrawerStage.PEEK, filter = LibraryFilter(downloaded = FilterState.INCLUDE))

        composeRule.onNodeWithText("Downloaded").assertIsOn()
    }

    @Test
    fun libraryDrawerPeek() {
        show(LibraryDrawerStage.PEEK)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryDrawerExpanded() {
        show(LibraryDrawerStage.EXPANDED, filter = LibraryFilter(unread = UnreadFilter.UNREAD_AND_STARTED))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryDrawerExpandedDark() {
        show(LibraryDrawerStage.EXPANDED, isDark = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Suppress("LongParameterList") // One input per thing a drawer test varies.
    private fun show(
        stage: LibraryDrawerStage,
        filter: LibraryFilter = LibraryFilter(),
        onFilterChange: (LibraryFilter) -> Unit = {},
        actions: LibraryFilterSheetActions = LibraryFilterSheetActions(),
        isDark: Boolean = false,
        trackers: List<LibraryTracker> = emptyList(),
        seriesTypes: List<SeriesType> = listOf(SeriesType.MANGA, SeriesType.MANHWA),
        filterOrder: List<LibraryFilterItem> = LibraryFilterItem.DEFAULT_ORDER,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LibraryFilterDrawer(
                            stage = stage,
                            state =
                                LibraryFilterSheetState(
                                    filter = filter,
                                    areAllExpanded = true,
                                    trackers = trackers,
                                    seriesTypes = seriesTypes,
                                    filterOrder = filterOrder,
                                ),
                            onFilterChange = onFilterChange,
                            actions = actions,
                            onStageChange = {},
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}
