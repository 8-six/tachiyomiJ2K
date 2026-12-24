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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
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

    private companion object {
        const val FRAMES = 30
        const val EDGE = 24
    }
}
