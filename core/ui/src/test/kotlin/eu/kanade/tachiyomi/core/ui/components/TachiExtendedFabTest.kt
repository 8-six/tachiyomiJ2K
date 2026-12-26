package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TachiExtendedFabTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isExpanded by mutableStateOf(true)
    private var container = 0

    @Test
    fun `the label is gone before the button narrows and the name stays`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                container = MaterialTheme.colorScheme.primaryContainer.toArgb()
                TachiExtendedFab(
                    expanded = isExpanded,
                    onClick = {},
                    label = "Chapter 100000",
                    description = "Continue",
                    icon = {
                        androidx.compose.foundation.layout
                            .Box(Modifier.size(24.dp))
                    },
                )
            }
        }

        val button = composeRule.onNodeWithContentDescription("Continue")

        button.assertHasClickAction()
        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { isExpanded = false }
        val widths = mutableListOf<Int>()
        var clipped = 0

        repeat(FRAMES) {
            composeRule.mainClock.advanceTimeByFrame()
            val pixels = button.captureToImage().toPixelMap()

            // Once narrower than at the start, nothing but the container is drawn past the icon.
            if (widths.isNotEmpty() && pixels.width < widths.first()) {
                val row = pixels.height / 2

                clipped +=
                    (pixels.width / 2 until pixels.width - EDGE).count { x -> pixels[x, row].toArgb() != container }
            }

            widths += pixels.width
        }

        assertTrue("$widths", widths.last() < widths.first())
        assertEquals("$widths", 0, clipped)
        button.assertHasClickAction()
    }

    @Test
    fun `the expanded button keeps the J2K padding around its icon and label`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiExtendedFab(
                    expanded = isExpanded,
                    onClick = {},
                    label = "",
                    description = "Continue",
                    icon = { Box(Modifier.size(24.dp)) },
                )
            }
        }

        val button = composeRule.onNodeWithContentDescription("Continue")

        // 16 dp start + 24 dp icon + 12 dp gap + 4 dp before an empty label + 16 dp end = 72 dp.
        assertEquals(72f, button.getUnclippedBoundsInRoot().width.value, 0.5f)

        composeRule.runOnUiThread { isExpanded = false }
        composeRule.waitForIdle()

        // The folded button stays 56 dp square.
        assertEquals(56f, button.getUnclippedBoundsInRoot().width.value, 0.5f)
    }

    @Test
    fun `the label folds at the animation speed of the settings`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false, animationSpeed = 2f) {
                TachiExtendedFab(
                    expanded = isExpanded,
                    onClick = {},
                    label = "Chapter 100000",
                    description = "Continue",
                    icon = { Box(Modifier.size(24.dp)) },
                )
            }
        }

        val button = composeRule.onNodeWithContentDescription("Continue")

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { isExpanded = false }

        // The motion takes 230 ms at the usual speed; half of it is over after ten frames of 16 ms.
        val widths =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                button.captureToImage().width
            }

        assertTrue("$widths", widths.last() < widths.first())
        assertEquals("$widths", widths.last(), widths[HALF_TIME_FRAMES])
    }

    private companion object {
        const val FRAMES = 30
        const val HALF_TIME_FRAMES = 10
        const val EDGE = 24
    }
}
