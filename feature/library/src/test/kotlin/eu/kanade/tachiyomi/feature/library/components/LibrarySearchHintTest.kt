package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 30

// Blocks at opposite ends, so ink on the left is the first hint and ink on the right the second.
private const val FIRST_HINT = "\u2588\u2588"
private const val SECOND_HINT = "                    \u2588\u2588"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h200dp-mdpi")
class LibrarySearchHintTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var hint by mutableStateOf(FIRST_HINT)

    @Test
    fun `the next hint only shows once the last one has left`() {
        var surface = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                surface = MaterialTheme.colorScheme.surface.toArgb()
                Surface(color = MaterialTheme.colorScheme.surface) {
                    SearchHint(hint = hint, subtitle = null, isFocused = false)
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        hint = SECOND_HINT
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                ink(surface)
            }

        assertTrue(frames.last().second)
        assertEquals(emptyList<Pair<Boolean, Boolean>>(), frames.filter { (first, second) -> first && second })
    }

    // Whether anything is drawn where each hint's blocks go.
    private fun ink(surface: Int): Pair<Boolean, Boolean> {
        val image = composeRule.onRoot().captureToImage().asAndroidBitmap()

        fun isInked(columns: IntRange): Boolean =
            columns.any { x -> (0 until image.height).any { y -> image.getPixel(x, y) != surface } }

        return isInked(0 until 30) to isInked(60 until image.width)
    }
}
