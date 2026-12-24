package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.screens.EntryWithCover
import eu.kanade.tachiyomi.feature.manga.screens.headerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntryCoverHostTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `back closes the whole cover and the page under it is out of reach meanwhile`() {
        composeRule.setContent { EntryWithCover(state = headerState()) }
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertExists()
        // The screen reader is left with the cover alone, as with a dialog.
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).assertDoesNotExist()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).assertExists()
    }

    @Test
    fun `the back gesture shrinks the whole cover with the finger and lets it grow again`() {
        composeRule.setContent { EntryWithCover(state = headerState()) }

        val header = composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.waitForIdle()

        val whole = picture()
        val back = composeRule.activity.onBackPressedDispatcher

        composeRule.runOnUiThread { back.dispatchOnBackStarted(backEvent(progress = 0f)) }

        GESTURE_STEPS.forEach { progress ->
            composeRule.runOnUiThread { back.dispatchOnBackProgressed(backEvent(progress = progress)) }
            composeRule.waitForIdle()

            val expected = whole.width - (whole.width - header.width) * progress

            assertEquals("width at $progress", expected.value, picture().width.value, TOLERANCE)
        }

        composeRule.runOnUiThread { back.dispatchOnBackCancelled() }
        composeRule.waitForIdle()

        assertEquals(whole.width.value, picture().width.value, TOLERANCE)
    }

    @Test
    fun `back takes the whole cover into the header through the sizes between`() {
        composeRule.setContent { EntryWithCover(state = headerState()) }

        val header = composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.waitForIdle()

        val whole = picture()

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        val seen =
            buildList {
                repeat(FRAMES) {
                    composeRule.mainClock.advanceTimeByFrame()
                    composeRule
                        .onAllNodesWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true)
                        .fetchSemanticsNodes()
                        .forEach { node -> add(with(composeRule.density) { node.size.width.toDp() }) }
                }
            }

        // How much of the way is left in each frame: some of them in every quarter, ending on the header's size.
        val left = seen.map { width -> (width - header.width) / (whole.width - header.width) }

        QUARTERS.forEach { quarter ->
            assertTrue("$quarter of $left", left.any { it > quarter - QUARTER && it <= quarter })
        }

        assertEquals(header.width.value, seen.last().value, TOLERANCE)
    }

    private fun picture() =
        composeRule.onNodeWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun backEvent(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}

private val GESTURE_STEPS = listOf(0.25f, 0.5f, 0.75f)
private val QUARTERS = listOf(0.75f, 0.5f, 0.25f)
private const val QUARTER = 0.25f
private const val FRAMES = 90
private const val TOLERANCE = 1f
