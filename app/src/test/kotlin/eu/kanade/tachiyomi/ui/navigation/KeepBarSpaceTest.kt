package eu.kanade.tachiyomi.ui.navigation

import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val PAGE = "page"
private const val STATUS = 48
private const val NAVIGATION = 96

@RunWith(RobolectricTestRunner::class)
class KeepBarSpaceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var view: View

    @Test
    fun `a page over the bottom bar leaves no second room for the system's`() {
        composeRule.setContent {
            view = LocalView.current
            Box(modifier = Modifier.fillMaxSize().consumeWindowInsets(WindowInsets(bottom = NAVIGATION * 2))) {
                Box(modifier = Modifier.fillMaxSize().keepBarSpace().systemBarsPadding()) {
                    Box(modifier = Modifier.fillMaxSize().testTag(PAGE))
                }
            }
        }

        val shown = place(areShown = true)
        val hidden = place(areShown = false)

        assertEquals(composeRule.onRoot().getUnclippedBoundsInRoot().bottom, shown.bottom)
        assertEquals(shown, hidden)
    }

    @Test
    fun `a page keeps its place while the system bars are away`() {
        composeRule.setContent {
            view = LocalView.current
            Box(modifier = Modifier.fillMaxSize().keepBarSpace().systemBarsPadding()) {
                Box(modifier = Modifier.fillMaxSize().testTag(PAGE))
            }
        }

        val shown = place(areShown = true)
        val hidden = place(areShown = false)

        assertTrue("$shown stands clear of the bars", shown.top > 0.dp)
        assertEquals(shown, hidden)
    }

    @Test
    fun `a page that keeps clear of the camera's cutout is not moved twice`() {
        composeRule.setContent {
            view = LocalView.current
            Box(modifier = Modifier.fillMaxSize().keepBarSpace().safeDrawingPadding()) {
                Box(modifier = Modifier.fillMaxSize().testTag(PAGE))
            }
        }

        val shown = place(areShown = true, cutout = STATUS)
        val hidden = place(areShown = false, cutout = STATUS)

        assertTrue("$shown stands clear of the cutout", shown.top > 0.dp)
        assertEquals(shown, hidden)
    }

    private fun place(
        areShown: Boolean,
        cutout: Int = 0,
    ): DpRect {
        composeRule.runOnIdle {
            val status = Insets.of(0, STATUS, 0, 0)
            val navigation = Insets.of(0, 0, 0, NAVIGATION)
            val insets =
                WindowInsetsCompat
                    .Builder()
                    .setInsets(WindowInsetsCompat.Type.statusBars(), if (areShown) status else Insets.NONE)
                    .setInsets(WindowInsetsCompat.Type.navigationBars(), if (areShown) navigation else Insets.NONE)
                    .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars(), status)
                    .setInsetsIgnoringVisibility(WindowInsetsCompat.Type.navigationBars(), navigation)
                    .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(0, cutout, 0, 0))
                    .setVisible(WindowInsetsCompat.Type.statusBars(), areShown)
                    .setVisible(WindowInsetsCompat.Type.navigationBars(), areShown)
                    .build()

            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }

        composeRule.waitForIdle()

        return composeRule.onNodeWithTag(PAGE).getUnclippedBoundsInRoot()
    }
}
