package eu.kanade.tachiyomi.feature.manga.screens

import android.view.View
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpRect
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val STATUS = 48

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-port-mdpi")
class EntryBarReturnTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var view: View

    @Test
    fun `the cover stays still in each frame of the status bar's return`() {
        composeRule.setContent {
            view = LocalView.current
            TachiTheme(dynamicColor = false) { EntryContent(state = fullPage(), actions = EntryActions()) }
        }

        showStatusBar(height = 0)
        composeRule.waitForIdle()
        val away = coverBounds()

        // The bar's animation moves the insets after the frame has composed: only layout sees them in time.
        composeRule.mainClock.autoAdvance = false
        showStatusBar(height = STATUS / 2)

        assertEquals(away, coverBounds())
    }

    private fun coverBounds(): DpRect =
        composeRule.onNodeWithTag(ENTRY_COVER_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()

    // The camera's cutout is as tall as the bar, so the page's top does not depend on it.
    private fun showStatusBar(height: Int) {
        composeRule.runOnIdle {
            val status = WindowInsetsCompat.Type.statusBars()
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(status, Insets.of(0, height, 0, 0))
                    .setInsetsIgnoringVisibility(status, Insets.of(0, STATUS, 0, 0))
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, STATUS, 0, 0))
                    .setVisible(status, height > 0)
                    .build()

            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
    }
}
