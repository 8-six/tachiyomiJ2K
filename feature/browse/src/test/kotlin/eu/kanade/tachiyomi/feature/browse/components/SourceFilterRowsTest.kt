package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceFilterPath
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class SourceFilterRowsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `compact filter rows keep their height and a 48 dp touch target`() {
        show(FILTERS)
        val rowHeight = TachiSpacing.forDensity(ThemeDensity.COMPACT).rowHeight

        assertEquals(40.dp, rowHeight)

        composeRule.onNodeWithText("Completed").assertRow(rowHeight)
        composeRule.onNodeWithContentDescription("Action").assertRow(rowHeight)
        composeRule.onNodeWithContentDescription("Type").assertTouchTargetAtLeast()
        composeRule.onNodeWithText("Sort").assertRow(rowHeight)
        composeRule.onNodeWithText("Genres").assertRow(rowHeight)

        composeRule.onNodeWithText("Sort").performClick()
        composeRule.onNodeWithText("Genres").performClick()
        composeRule.waitForIdle()

        val rows =
            listOf(
                composeRule.onNodeWithText("Completed"),
                composeRule.onNodeWithContentDescription("Action"),
                composeRule.onNodeWithContentDescription("Type"),
                composeRule.onNodeWithText("Sort"),
                composeRule.onNodeWithContentDescription("Popular"),
                composeRule.onNodeWithContentDescription("Latest"),
                composeRule.onNodeWithText("Genres"),
                composeRule.onNodeWithContentDescription("Drama"),
            )

        rows.forEachIndexed { index, row ->
            // The select row is a two-line TachiListItem whose content sets its height, over the row's minimum.
            if (index == SELECT_ROW_INDEX) row.assertTouchTargetAtLeast() else row.assertRow(rowHeight)
        }

        rows.zipWithNext().forEach { (above, below) ->
            val aboveBounds = above.getUnclippedBoundsInRoot()
            val belowBounds = below.getUnclippedBoundsInRoot()

            assertEquals("visual bounds overlap", aboveBounds.bottom.value, belowBounds.top.value, TOLERANCE)
        }
    }

    private fun SemanticsNodeInteraction.assertRow(rowHeight: Dp) {
        assertHeightIsEqualTo(rowHeight).assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

    private fun SemanticsNodeInteraction.assertTouchTargetAtLeast() {
        val touchHeight = fetchSemanticsNode().touchBoundsInRoot.height
        val targetHeight = with(composeRule.density) { TachiTokens.TouchTarget.toPx() }

        assertTrue("touch height $touchHeight is under $targetHeight px", touchHeight >= targetHeight)
    }

    private fun show(filters: List<SourceFilter>) {
        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                Surface {
                    Column {
                        filters.forEachIndexed { index, filter ->
                            SourceFilterRow(
                                filter = filter,
                                path = SourceFilterPath(index = index),
                                onEvent = {},
                            )
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val TOLERANCE = 0.5f
        const val SELECT_ROW_INDEX = 2

        val FILTERS =
            listOf(
                SourceFilter.CheckBox(name = "Completed"),
                SourceFilter.TriState(name = "Action", state = TriStateValue.IGNORE),
                SourceFilter.Select(name = "Type", options = listOf("Manga", "Manhwa")),
                SourceFilter.Sort(name = "Sort", options = listOf("Popular", "Latest")),
                SourceFilter.Group(name = "Genres", children = listOf(SourceFilter.TriState(name = "Drama"))),
            )
    }
}
