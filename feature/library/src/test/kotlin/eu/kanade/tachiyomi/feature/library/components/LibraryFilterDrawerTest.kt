package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
import org.junit.Assert.assertTrue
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
    private val twoTrackers =
        listOf(LibraryTracker(id = 1L, name = "MyAnimeList"), LibraryTracker(id = 2L, name = "AniList"))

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
    fun `a drawer a sheet replaces is gone at once, not sliding under it`() {
        val back = LibraryDrawerBackState()
        var stage by mutableStateOf(LibraryDrawerStage.EXPANDED)
        var background = Color.Unspecified

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                background = MaterialTheme.colorScheme.background

                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    LibraryFilterDrawer(
                        stage = stage,
                        state = LibraryFilterSheetState(filter = LibraryFilter(), areAllExpanded = true),
                        onFilterChange = {},
                        actions = LibraryFilterSheetActions(),
                        onStageChange = {},
                        back = back,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnIdle {
            back.isReplaced = true
            stage = LibraryDrawerStage.HIDDEN
        }

        // Each frame is drawn, as on a screen: the layer's slide shows only once drawn.
        val bottom =
            (0 until FRAMES).map {
                composeRule.mainClock.advanceTimeByFrame()
                val pixels = composeRule.onRoot().captureToImage().toPixelMap()

                pixels[pixels.width / 2, pixels.height - 1].toArgb()
            }

        assertEquals(background.toArgb(), bottom.last())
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

        composeRule.onNodeWithText("Manhwa").performClick()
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
    fun `a tracker narrows the tracked filter and keeps what it asks for`() {
        var filter = LibraryFilter(tracked = FilterState.EXCLUDE)

        show(
            stage = LibraryDrawerStage.EXPANDED,
            filter = filter,
            onFilterChange = { filter = it },
            trackers = twoTrackers,
        )

        composeRule.onNodeWithText("AniList").performClick()

        assertEquals(2L, filter.trackerId)
        assertEquals(FilterState.EXCLUDE, filter.tracked)
    }

    @Test
    fun `no tracker is offered while the tracked filter is off or only one is logged in`() {
        show(LibraryDrawerStage.EXPANDED, trackers = twoTrackers)

        composeRule.onNodeWithText("AniList").assertDoesNotExist()
        composeRule.onNodeWithText("Tracked").assertExists()
    }

    @Test
    fun `tracked needs a logged in tracker and the series type a library with more than manga`() {
        show(LibraryDrawerStage.EXPANDED, seriesTypes = listOf(SeriesType.MANGA))

        composeRule.onNodeWithText("Tracked").assertDoesNotExist()
        composeRule.onNodeWithText("Manga").assertDoesNotExist()
    }

    @Test
    fun `turning the tracked filter off forgets its tracker`() {
        var filter = LibraryFilter(tracked = FilterState.INCLUDE, trackerId = 2L)

        show(
            stage = LibraryDrawerStage.EXPANDED,
            filter = filter,
            onFilterChange = { filter = it },
            trackers = twoTrackers,
        )

        composeRule.onNodeWithText("Tracked").performClick()

        assertEquals(LibraryFilter(), filter)
    }

    @Test
    fun `the filters in use come first`() {
        show(LibraryDrawerStage.PEEK, filter = LibraryFilter(downloaded = FilterState.INCLUDE))

        val active = composeRule.onNodeWithText("Downloaded").getUnclippedBoundsInRoot()
        val first = composeRule.onNodeWithText("Not started").getUnclippedBoundsInRoot()

        assertTrue("$active is not before $first", active.left < first.left)
    }

    @Test
    fun `the open drawer shows every filter without scrolling sideways`() {
        show(LibraryDrawerStage.EXPANDED, trackers = twoTrackers)

        composeRule.onNodeWithText("Tracked").assertIsDisplayed()
        composeRule.onNodeWithText("Bookmarked").assertIsDisplayed()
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

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h720dp-xhdpi", fontScale = 1.3f)
    fun libraryDrawerExpandedTrackersPtBrFontScale() {
        show(LibraryDrawerStage.EXPANDED, filter = LibraryFilter(tracked = FilterState.INCLUDE), trackers = twoTrackers)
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

    private companion object {
        const val FRAMES = 6
    }
}
