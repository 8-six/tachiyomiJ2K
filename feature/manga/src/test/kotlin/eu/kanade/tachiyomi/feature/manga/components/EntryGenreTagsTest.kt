package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class EntryGenreTagsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isExpanded by mutableStateOf(false)

    private val genres = List(12) { index -> "Genre $index" }

    @Test
    fun `tags sit 4 dp apart and keep a 48 dp target`() {
        show()
        isExpanded = true
        composeRule.waitForIdle()

        val first = bounds(genres.first())
        val beside = bounds(genres[1])
        val under = genres.map(::bounds).first { it.top > first.top }

        assertEquals(4f, (beside.left - first.right).value, TOLERANCE)
        assertEquals(4f, (under.top - first.bottom).value, TOLERANCE)
        composeRule.onNodeWithTag(entryGenreTag(genres.first())).assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `tags sit closer on a compact density`() {
        show(density = ThemeDensity.COMPACT)
        isExpanded = true
        composeRule.waitForIdle()

        val gap = (bounds(genres[1]).left - bounds(genres.first()).right).value

        assertEquals(4f * ThemeDensity.COMPACT.scale / ThemeDensity.COMFORTABLE.scale, gap, TOLERANCE)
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
        // Those past the row's end or cut by it.
        val hidden =
            genres.filter { genre ->
                val node = composeRule.onAllNodesWithTag(entryGenreTag(genre)).fetchSemanticsNodes().singleOrNull()

                node == null || node.boundsInRoot.width < node.size.width
            }

        // Where the cut ones stand while folded; they are seen there until the unfold composes.
        val folded =
            hidden.associateWith { genre ->
                val node = composeRule.onAllNodesWithTag(entryGenreTag(genre)).fetchSemanticsNodes().singleOrNull()

                node?.positionInRoot
            }

        composeRule.mainClock.autoAdvance = false

        composeRule.runOnIdle { isExpanded = true }
        val places = hidden.associateWith { mutableSetOf<Offset>() }

        repeat(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            places.forEach { (genre, seen) ->
                composeRule
                    .onAllNodesWithTag(entryGenreTag(genre))
                    .fetchSemanticsNodes()
                    .filter { node -> node.layoutInfo.isPlaced }
                    .forEach { node -> seen += node.positionInRoot }
            }
        }

        // It is only ever in one place: nothing travels in from the edge, and no copy of the row's fades beside it.
        val moved = places.filter { (genre, seen) -> seen.count { place -> place != folded[genre] } > 1 }

        assertTrue("$places", hidden.isNotEmpty() && moved.isEmpty())
    }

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
                    )
                }
            }
        }
    }

    private companion object {
        const val FRAMES = 40
        const val TOLERANCE = 0.6f
    }
}
