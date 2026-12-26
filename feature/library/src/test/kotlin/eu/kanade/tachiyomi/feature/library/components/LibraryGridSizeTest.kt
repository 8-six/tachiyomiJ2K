package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.size.pxOrElse
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val Widths = listOf(320, 360, 393, 411, 452, 480, 600, 840)
private const val LAST_STEP = 7
private const val FRAMES = 12

// The screen's margin at the default density.
private const val SCREEN_MARGIN = 16f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w900dp-h1600dp-mdpi")
class LibraryGridSizeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val scrollerHolder = mutableListOf<LibraryScroller>()
    private var width by mutableStateOf(Widths.first())
    private var gridSize by mutableFloatStateOf(1f)
    private val widths = mutableListOf<Int>()

    // Records the width each cover is asked at, and keeps the covers off the network.
    @OptIn(DelicateCoilApi::class)
    @Before
    fun recordCoverRequests() {
        val recorder =
            Interceptor { chain ->
                widths += chain.size.width.pxOrElse { 0 }

                ErrorResult(image = null, request = chain.request, throwable = IllegalStateException())
            }

        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication()).components { add(recorder) }.build(),
        )
    }

    @OptIn(DelicateCoilApi::class)
    @After
    fun resetCoverLoader() {
        SingletonImageLoader.reset()
    }

    @Test
    fun `the label says how many columns the grid has at every width and step`() {
        showGridAndOptions()

        for (next in Widths) {
            for (step in 0..LAST_STEP) {
                width = next
                gridSize = gridStepToSize(step.toFloat())
                composeRule.waitForIdle()

                val grid = scrollerHolder.last().grid
                val columns = grid.layoutInfo.maxSpan
                val label =
                    RuntimeEnvironment
                        .getApplication()
                        .resources
                        .getQuantityString(
                            R.plurals.library_display_per_row,
                            columns,
                            columns,
                        )

                composeRule.onNodeWithText(label).assertExists("$next dp, step $step")
            }
        }
    }

    @Test
    fun `covers jump to their places when the columns change`() {
        width = 452
        showGridAndOptions()
        composeRule.waitForIdle()
        val before = secondCover()

        composeRule.mainClock.autoAdvance = false

        gridSize = gridStepToSize(LAST_STEP.toFloat())
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                secondCover()
            }

        composeRule.mainClock.advanceTimeBy(2_000L)
        val settled = secondCover()

        // Every frame shows it either still in its old place or already in its new one, never on the way.
        assertNotEquals(before, settled)
        assertEquals(emptyList<Offset>(), frames.filterNot { place -> place == before || place == settled })
    }

    @Test
    fun `covers are twelve apart and stand at the screen's margin`() {
        width = 360
        showGridAndOptions()
        composeRule.waitForIdle()

        val tiles =
            (1..4).map { index ->
                composeRule.onNodeWithContentDescription("Work $index").fetchSemanticsNode().boundsInRoot
            }

        // Each tile keeps half the gap around its cover, so tiles that touch hold covers a whole gap apart.
        val half = CoverGap.value / 2

        assertEquals(SCREEN_MARGIN - half, tiles[0].left)
        assertEquals(tiles[0].right, tiles[1].left)
        // The three columns share a width that does not divide by three, to the pixel.
        assertEquals(width - SCREEN_MARGIN + half, tiles[2].right, 1f)
        assertEquals(tiles[0].bottom, tiles[3].top)
    }

    // Read at once: a node answers with where it is when asked, not when it was found.
    private fun secondCover(): Offset =
        composeRule.onNodeWithContentDescription("Work 2").fetchSemanticsNode().positionInRoot

    @Test
    fun `a resized grid asks for covers of the new cell size`() {
        width = 452
        showGridAndOptions()
        composeRule.waitForIdle()
        val small = widths.max()

        widths.clear()
        gridSize = gridStepToSize(LAST_STEP.toFloat())
        composeRule.waitForIdle()

        assertTrue("$widths after $small", widths.isNotEmpty() && widths.max() > small * 2)
    }

    private fun showGridAndOptions() {
        val entries =
            (1..12).map { index ->
                LibraryEntryItem(
                    id = index.toLong(),
                    key = WorkKey(sourceId = 1L, path = "/$index"),
                    title = "Work $index",
                    kind = MediaKind.MANGA,
                    coverUrl = "https://example.org/$index.jpg",
                )
            }

        val sections = listOf(LibrarySection(key = LibraryGroupKey.All, entries = entries))

        composeRule.setContent {
            val scroller = rememberLibraryScroller().also { scrollerHolder += it }
            val display = LibraryDisplaySettings(gridSize = gridSize)

            TachiTheme(dynamicColor = false) {
                Column(modifier = Modifier.width(width.dp)) {
                    LibrarySectionsGrid(
                        model =
                            LibraryGridModel(
                                sections = sections,
                                display = display,
                                coverRatios = emptyMap(),
                                isHeaderShown = false,
                            ),
                        onEntryClick = {},
                        onEvent = {},
                        scroller = scroller,
                        modifier = Modifier.height(900.dp),
                    )
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        LibraryDisplayTab(
                            display = display,
                            onDisplayChange = {},
                            gridWidthPx = scroller.gridWidthPx,
                        )
                    }
                }
            }
        }
    }
}
