package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-xxhdpi")
class LibrarySelectedCheckTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the cover check keeps its 24 dp badge and 6 dp margin in every density`() {
        composeRule.setContent {
            Column {
                ThemeDensity.entries.forEach { density ->
                    TachiTheme(density = density, dynamicColor = false) {
                        Box(
                            modifier =
                                Modifier
                                    .size(100.dp)
                                    .background(Color.Black)
                                    .testTag(density.name),
                        ) {
                            LibrarySelectedCheck()
                        }
                    }
                }
            }
        }

        val background = Color.Black.toArgb()

        ThemeDensity.entries.forEach { density ->
            val pixels = composeRule.onNodeWithTag(density.name).captureToImage().toPixelMap()
            val scale = pixels.width / TILE_DP
            val centerX = ((TILE_DP - CHECK_MARGIN - MARK_SIZE / 2f) * scale).toInt()
            val centerY = ((CHECK_MARGIN + MARK_SIZE / 2f) * scale).toInt()
            val horizontal = pixels.horizontalRunAt(x = centerX, y = centerY, background = background)
            val vertical = pixels.verticalRunAt(x = centerX, y = centerY, background = background)

            assertEquals(MARK_SIZE, (horizontal.last - horizontal.first + 1) / scale, TOLERANCE)
            assertEquals(MARK_SIZE, (vertical.last - vertical.first + 1) / scale, TOLERANCE)
            assertEquals(TILE_DP - CHECK_MARGIN - MARK_SIZE, horizontal.first / scale, TOLERANCE)
            assertEquals(CHECK_MARGIN, vertical.first / scale, TOLERANCE)
        }
    }

    private companion object {
        const val TILE_DP = 100f
        const val MARK_SIZE = 24f
        const val CHECK_MARGIN = 6f
        const val TOLERANCE = 0.75f
    }
}

private fun PixelMap.horizontalRunAt(
    x: Int,
    y: Int,
    background: Int,
): IntRange {
    require(this[x, y].toArgb() != background)

    var left = x

    while (left > 0 && this[left - 1, y].toArgb() != background) {
        left--
    }

    var right = x

    while (right < width - 1 && this[right + 1, y].toArgb() != background) {
        right++
    }

    return left..right
}

private fun PixelMap.verticalRunAt(
    x: Int,
    y: Int,
    background: Int,
): IntRange {
    require(this[x, y].toArgb() != background)

    var top = y

    while (top > 0 && this[x, top - 1].toArgb() != background) {
        top--
    }

    var bottom = y

    while (bottom < height - 1 && this[x, bottom + 1].toArgb() != background) {
        bottom++
    }

    return top..bottom
}
