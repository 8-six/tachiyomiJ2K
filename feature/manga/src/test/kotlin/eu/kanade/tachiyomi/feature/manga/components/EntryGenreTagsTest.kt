package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.feature.manga.screens.sampleHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class EntryGenreTagsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isExpanded by mutableStateOf(false)

    private val genres = List(12) { index -> "Genre $index" }

    @Test
    fun `tags are 28 dp tall, 8 dp apart and keep a 48 dp target`() {
        show()
        isExpanded = true
        composeRule.waitForIdle()

        val first = bounds(genres.first())
        val beside = bounds(genres[1])
        val under = genres.map(::bounds).first { it.top > first.top }

        assertEquals(28f, (first.bottom - first.top).value, TOLERANCE)
        assertEquals(8f, (beside.left - first.right).value, TOLERANCE)
        assertEquals(8f, (under.top - first.bottom).value, TOLERANCE)
        composeRule.onNodeWithTag(entryGenreTag(genres.first())).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `tags sit closer on a compact density`() {
        show(density = ThemeDensity.COMPACT)
        isExpanded = true
        composeRule.waitForIdle()

        val gap = (bounds(genres[1]).left - bounds(genres.first()).right).value

        assertEquals(8f * ThemeDensity.COMPACT.scale / ThemeDensity.COMFORTABLE.scale, gap, TOLERANCE)
        composeRule.onNodeWithTag(entryGenreTag(genres.first())).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `a tag travels from the row to its place in the flow`() {
        show()
        val folded = bounds(genres.first()).top

        composeRule.mainClock.autoAdvance = false

        composeRule.runOnIdle { isExpanded = true }
        val tops =
            (0 until FRAMES).map {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule
                    .onAllNodesWithTag(entryGenreTag(genres.first()))
                    .fetchSemanticsNodes()
                    .maxOf { node -> node.positionInRoot.y }
            }

        composeRule.mainClock.autoAdvance = true
        val unfolded = bounds(genres.first()).top
        val folding = with(composeRule.density) { folded.toPx() }
        val opened = with(composeRule.density) { unfolded.toPx() }

        assertTrue("$folding to $opened by $tops", tops.any { top -> top > folding + 1f && top < opened - 1f })
    }

    @Test
    fun `a tag the folded row did not show appears in its place`() {
        show()
        val hidden =
            genres.filter { genre ->
                composeRule
                    .onAllNodesWithTag(entryGenreTag(genre))
                    .fetchSemanticsNodes()
                    .none { node -> node.boundsInRoot.width > 0f }
            }

        composeRule.mainClock.autoAdvance = false

        composeRule.runOnIdle { isExpanded = true }
        // The tags leave the row once the unfold has moved.
        composeRule.mainClock.advanceTimeUntil {
            hidden.all { genre ->
                composeRule.onAllNodesWithTag(entryGenreTag(genre)).fetchSemanticsNodes().size == 1
            }
        }

        val columns = hidden.associateWith { mutableSetOf<Float>() }

        repeat(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            columns.forEach { (genre, seen) ->
                // One node: no copy of the row's fades beside it.
                seen +=
                    composeRule
                        .onNodeWithTag(entryGenreTag(genre))
                        .fetchSemanticsNode()
                        .positionInRoot
                        .x
            }
        }

        // It goes down with the text above it, and nothing travels in from the edge.
        assertTrue("$columns", hidden.isNotEmpty() && columns.values.all { seen -> seen.size == 1 })
    }

    @Test
    fun `the block and its tags unfold and fold together without a jump`() {
        show()
        val folded = frame()

        composeRule.mainClock.autoAdvance = false

        listOf(true, false).forEach { target ->
            composeRule.runOnIdle { isExpanded = target }

            val frames =
                (0 until SETTLING_FRAMES).map {
                    composeRule.mainClock.advanceTimeByFrame()
                    frame()
                }

            val travel = frames.maxOf { it.height } - folded.height
            val heights = frames.map { it.height }
            val steps = heights.zipWithNext { from, to -> if (target) to - from else from - to }

            assertTrue("$heights", steps.all { step -> step in -1f..travel * LONGEST_STEP })
            assertTrue(
                "$frames",
                frames.zipWithNext { from, to -> to.tag - from.tag }.all { step -> abs(step) <= travel * LONGEST_STEP },
            )
        }

        assertEquals(folded, frame())
    }

    private data class Frame(
        val height: Float,
        val tag: Float,
    )

    private fun frame(): Frame =
        Frame(
            height =
                composeRule
                    .onNodeWithTag(BLOCK_TAG)
                    .fetchSemanticsNode()
                    .size
                    .height
                    .toFloat(),
            tag =
                composeRule
                    .onNodeWithTag(entryGenreTag(genres.first()))
                    .fetchSemanticsNode()
                    .positionInRoot
                    .y,
        )

    private fun bounds(genre: String) = composeRule.onNodeWithTag(entryGenreTag(genre)).getUnclippedBoundsInRoot()

    private fun show(density: ThemeDensity = ThemeDensity.COMFORTABLE) {
        val header = sampleHeader(description = "A long description. ".repeat(30)).copy(genres = genres)

        composeRule.setContent {
            TachiTheme(dynamicColor = false, density = density) {
                Column {
                    EntryDescriptionBlock(
                        header = header,
                        isExpanded = isExpanded,
                        onToggle = {},
                        onGenreSearch = { _, _ -> },
                        modifier = Modifier.testTag(BLOCK_TAG),
                    )
                }
            }
        }
    }

    private companion object {
        const val BLOCK_TAG = "block"
        const val FRAMES = 40
        const val SETTLING_FRAMES = 90

        // The largest part of the way one frame of a smooth unfold covers.
        const val LONGEST_STEP = 0.2f
        const val TOLERANCE = 0.6f
    }
}
