package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_SHEET_TAG
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPage
import eu.kanade.tachiyomi.feature.browse.components.browseSheetTabTag
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The back gesture over the open Browse sheet follows the finger down to its tabs. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class BrowseSheetBackTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the sheet follows the gesture and rests on its tabs when it commits`() {
        show()
        val peek = sheetTop()

        open()
        val expanded = sheetTop()

        drag(to = 0.5f)

        assertEquals((expanded + peek) / 2, sheetTop(), TOLERANCE)

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        val tops =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                sheetTop()
            }

        // From where the finger left it, never back up.
        assertTrue("$tops", tops.zipWithNext().all { (before, after) -> after >= before - TOLERANCE })
        assertTrue("$tops", tops.first() >= (expanded + peek) / 2 - TOLERANCE)
        assertEquals("$tops", peek, tops.last(), TOLERANCE)
    }

    @Test
    fun `a cancelled gesture leaves the sheet open`() {
        show()
        open()
        val expanded = sheetTop()

        drag(to = 0.5f)
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        composeRule.waitForIdle()

        assertEquals(expanded, sheetTop(), TOLERANCE)
    }

    private fun open() {
        composeRule.onNodeWithTag(browseSheetTabTag(BrowseSheetPage.MIGRATION)).performClick()
        composeRule.waitForIdle()
    }

    private fun drag(to: Float) {
        composeRule.runOnUiThread {
            val dispatcher = composeRule.activity.onBackPressedDispatcher

            dispatcher.dispatchOnBackStarted(event(0f))
            dispatcher.dispatchOnBackProgressed(event(to))
        }

        composeRule.waitForIdle()
    }

    private fun event(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)

    private fun sheetTop(): Float =
        composeRule
            .onNodeWithTag(BROWSE_SHEET_TAG)
            .fetchSemanticsNode()
            .boundsInRoot
            .top

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                BrowseContent(
                    state = BrowseUiState(isLoading = false),
                    onEvent = {},
                    onSourceClick = { _, _ -> },
                    onFilterClick = {},
                    sheetPage = {},
                )
            }
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val FRAMES = 60
        const val TOLERANCE = 2f
    }
}
