package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiCardDepthTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `each level is closer to the background and never on it`() {
        val levels = mutableListOf<Color>()
        lateinit var colors: ColorScheme

        composeRule.setContent {
            TachiTheme(darkTheme = true, dynamicColor = false) {
                colors = MaterialTheme.colorScheme
                levels += tachiCardColor()
                TachiCardDepth {
                    levels += tachiCardColor()
                    TachiCardDepth { levels += tachiCardColor() }
                }
            }
        }

        composeRule.waitForIdle()

        assertEquals(colors.surfaceContainerHigh, levels.first())

        val shades = levels.map { level -> level.luminance() } + colors.background.luminance()

        assertEquals(4, shades.distinct().size)
        assertTrue(shades.toString(), shades == shades.sortedDescending())
    }

    @Test
    fun `a dialog that a deep row opened starts over`() {
        var card = Color.Unspecified
        var inDialog = Color.Unspecified

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                card = tachiCardColor()
                TachiCardDepth {
                    TachiAlertDialog(
                        onDismissRequest = {},
                        title = { Text(text = "Rotation") },
                        confirmButton = {},
                        text = { inDialog = tachiCardColor() },
                    )
                }
            }
        }

        composeRule.waitForIdle()

        assertTrue(card.isSpecified)
        assertEquals(card, inDialog)
    }
}
