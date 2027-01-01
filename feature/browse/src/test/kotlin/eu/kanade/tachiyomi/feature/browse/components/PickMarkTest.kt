package eu.kanade.tachiyomi.feature.browse.components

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
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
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
class PickMarkTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the picked mark keeps its 24 dp badge in the corner of the cover in every density`() {
        val tilePaddings = mutableMapOf<ThemeDensity, Float>()

        composeRule.setContent {
            Column {
                ThemeDensity.entries.forEach { density ->
                    TachiTheme(density = density, dynamicColor = false) {
                        tilePaddings[density] = scaled(TilePadding).value

                        Box(
                            modifier =
                                Modifier
                                    .size(width = TILE_WIDTH.dp, height = TILE_HEIGHT.dp)
                                    .background(Color.Black)
                                    .testTag(density.name),
                        ) {
                            PickMark(isPicked = true, isMerged = false)
                        }
                    }
                }
            }
        }

        val background = Color.Black.toArgb()

        ThemeDensity.entries.forEach { density ->
            val pixels = composeRule.onNodeWithTag(density.name).captureToImage().toPixelMap()
            val scale = pixels.width / TILE_WIDTH
            val cornerRoom = tilePaddings.getValue(density) + MARK_PADDING
            val centerX = ((TILE_WIDTH - cornerRoom - MARK_SIZE / 2f) * scale).toInt()
            val centerY = ((cornerRoom + MARK_SIZE / 2f) * scale).toInt()
            val horizontal = pixels.horizontalRunAt(x = centerX, y = centerY, background = background)
            val vertical = pixels.verticalRunAt(x = centerX, y = centerY, background = background)

            assertEquals(MARK_SIZE, (horizontal.last - horizontal.first + 1) / scale, TOLERANCE)
            assertEquals(MARK_SIZE, (vertical.last - vertical.first + 1) / scale, TOLERANCE)
            assertEquals(TILE_WIDTH - cornerRoom - MARK_SIZE, horizontal.first / scale, TOLERANCE)
            assertEquals(cornerRoom, vertical.first / scale, TOLERANCE)
        }
    }

    private companion object {
        const val TILE_WIDTH = 100f
        const val TILE_HEIGHT = 140f
        const val MARK_PADDING = 4f
        const val MARK_SIZE = 24f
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
