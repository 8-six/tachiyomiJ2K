package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.screens.EntryWithCover
import eu.kanade.tachiyomi.feature.manga.screens.headerState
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
}
