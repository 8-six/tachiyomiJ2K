package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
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
@Config(qualifiers = "w412dp-h915dp-port-mdpi")
class EntryBarSolidTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the bar is solid once the cover has reached its bottom edge`() {
        var solid = 0

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                solid = MaterialTheme.colorScheme.surfaceContainer.toArgb()
                EntryContent(state = fullPage(), actions = EntryActions())
            }
        }

        composeRule.waitForIdle()

        // The cover starts 8 dp under the bar.
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
            assertTrue(scroll(0f, GAP_PIXELS))
        }

        composeRule.waitForIdle()

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()

        assertEquals(solid, pixels[CLEAR_X, CLEAR_Y].toArgb())
    }

    private companion object {
        const val GAP_PIXELS = 8f

        // In the bar, between the back arrow and the actions.
        const val CLEAR_X = 100
        const val CLEAR_Y = 6
    }
}
