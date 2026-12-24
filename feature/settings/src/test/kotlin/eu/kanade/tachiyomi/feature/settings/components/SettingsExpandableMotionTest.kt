package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 20
private const val ROWS = "rows"
private const val BELOW = "below"

/** The shell measures its pages twice for the shared covers; the rows under an opening one must still follow it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-mdpi")
class SettingsExpandableMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isExpanded by mutableStateOf(false)

    @Test
    fun `the row below follows the opening rows edge under the shared covers' transition`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SharedTransitionLayout {
                    LazyColumn {
                        item {
                            SettingsExpandableRow(isExpanded = isExpanded, modifier = Modifier.testTag(ROWS)) {
                                Box(modifier = Modifier.fillMaxWidth().height(200.dp))
                            }
                        }

                        item { Box(modifier = Modifier.fillMaxWidth().height(48.dp).testTag(BELOW)) }
                    }
                }
            }
        }

        assertFollows(expand = true)
        assertFollows(expand = false)
    }

    private fun assertFollows(expand: Boolean) {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread {
            isExpanded = expand
            Snapshot.sendApplyNotifications()
        }

        val places =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                edge() to top()
            }

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        // The row moves by steps, and never leaves a gap or lies over the rows.
        assertTrue("$places", places.map { it.second }.distinct().size > 2)
        places.forEach { (edge, top) -> if (edge != null) assertEquals("$places", edge, top, 1f) }
    }

    private fun edge(): Float? =
        composeRule
            .onAllNodesWithTag(ROWS)
            .fetchSemanticsNodes()
            .firstOrNull()
            ?.let { node -> node.positionInRoot.y + node.size.height }

    private fun top(): Float {
        val place =
            composeRule
                .onNodeWithTag(BELOW)
                .fetchSemanticsNode()
                .positionInRoot

        return place.y
    }
}
