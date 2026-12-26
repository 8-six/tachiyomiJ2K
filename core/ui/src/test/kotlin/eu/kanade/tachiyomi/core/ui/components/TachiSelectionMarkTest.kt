package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TachiSelectionMarkTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the mark keeps its cover size in every density`() {
        composeRule.setContent {
            Column {
                ThemeDensity.entries.forEach { density ->
                    TachiTheme(density = density, dynamicColor = false) {
                        TachiSelectionMark(modifier = Modifier.testTag(density.name))
                    }
                }
            }
        }

        ThemeDensity.entries.forEach { density ->
            composeRule
                .onNodeWithTag(density.name)
                .assertWidthIsEqualTo(24.dp)
                .assertHeightIsEqualTo(24.dp)
        }
    }

    @Test
    fun `the mark corners follow the theme corner style`() {
        var primary = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column {
                        ThemeCorners.entries.forEach { corners ->
                            TachiTheme(corners = corners, dynamicColor = false) {
                                primary = MaterialTheme.colorScheme.primary.toArgb()
                                TachiSelectionMark(modifier = Modifier.testTag(corners.name))
                            }
                        }
                    }
                }
            }
        }

        ThemeCorners.entries.forEach { corners ->
            val pixels = composeRule.onNodeWithTag(corners.name).captureToImage().toPixelMap()
            val corner = pixels[0, 0].toArgb()
            val body = pixels[pixels.width / 2, 2].toArgb()

            assertEquals(primary, body)

            if (corners == ThemeCorners.SQUARE) {
                assertEquals(primary, corner)
            } else {
                assertNotEquals(primary, corner)
            }
        }
    }

    @Test
    fun `an indeterminate mark keeps the badge and off draws nothing`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Row {
                    TachiSelectionMark(
                        modifier = Modifier.testTag("indeterminate"),
                        state = ToggleableState.Indeterminate,
                    )
                    TachiSelectionMark(
                        modifier = Modifier.testTag("off"),
                        state = ToggleableState.Off,
                    )
                }
            }
        }

        composeRule
            .onNodeWithTag("indeterminate")
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)
        composeRule.onNodeWithTag("off").assertDoesNotExist()
    }
}
