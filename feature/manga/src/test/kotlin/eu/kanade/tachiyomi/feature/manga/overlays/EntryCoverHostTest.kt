package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.screens.EntryWithCover
import eu.kanade.tachiyomi.feature.manga.screens.headerState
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
    fun `the back gesture drags the whole cover towards the header's one before it is let go`() {
        composeRule.setContent { EntryWithCover(state = headerState()) }

        val header = composeRule.onNodeWithTag(ENTRY_COVER_TAG).getUnclippedBoundsInRoot()

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.waitForIdle()

        val whole =
            composeRule.onNodeWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val back = composeRule.activity.onBackPressedDispatcher

        composeRule.runOnUiThread {
            back.dispatchOnBackStarted(backEvent(progress = 0f))
            back.dispatchOnBackProgressed(backEvent(progress = HALF))
        }

        composeRule.waitForIdle()

        val held =
            composeRule.onNodeWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue("$held between $header and $whole", held.width < whole.width && held.width > header.width)
        assertTrue("$held on its way up from $whole", held.top > whole.top && held.top < header.top)

        composeRule.runOnUiThread { back.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    private fun backEvent(progress: Float) =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)
}

private const val HALF = 0.5f
