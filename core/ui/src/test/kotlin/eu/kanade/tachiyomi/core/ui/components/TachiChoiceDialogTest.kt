package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertLeftPositionInRootIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val BoxWidth = 24.dp

@RunWith(RobolectricTestRunner::class)
class TachiChoiceDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the dialog opens at the picked option of a long list and hands over a tap`() {
        val picked = mutableListOf<Int>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiChoiceDialog(
                    title = "Score",
                    options = (0..100).map { score -> "$score points" },
                    selected = 80,
                    onSelect = { index -> picked += index },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(TACHI_CHOICE_TAG + 80).assertIsSelected()
        composeRule.onNodeWithText("81 points").performClick()

        assertEquals(listOf(81), picked)
    }

    @Test
    fun `the sheet hands over one tap, however many it took`() {
        val picked = mutableListOf<Int>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiChoiceSheet(
                    title = "Date",
                    options = listOf("Short", "Medium", "Long", "Full"),
                    selected = 1,
                    onSelect = { index -> picked += index },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithTag(TACHI_CHOICE_TAG + 1).assertIsSelected()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Long").performClick()
        composeRule.onNodeWithText("Full").performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(listOf(2), picked)
    }

    // At three pixels to the dp, or the scaled gaps are rounded.
    @Test
    @Config(qualifiers = "xxhdpi")
    fun `the labels of every kind of row start together, at the density in use`() {
        val compact = TachiSpacing.forDensity(ThemeDensity.COMPACT)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CompositionLocalProvider(LocalTachiSpacing provides compact) {
                    val edge = TachiTokens.ListHorizontalMargin

                    Column {
                        TachiCheckRow(isChecked = true, onCheckedChange = {}, edge = edge) { Label("Check") }
                        TachiRadioRow(isSelected = true, onClick = {}, edge = edge) { Label("Radio") }
                        TachiTriStateRow(state = ToggleableState.Off, onClick = {}, edge = edge) { Label("State") }
                    }
                }
            }
        }

        for (label in listOf("Check", "Radio", "State")) {
            composeRule
                .onNodeWithTag(label, useUnmergedTree = true)
                .assertLeftPositionInRootIsEqualTo(compact.scaled(16.dp) + BoxWidth + compact.scaled(16.dp))
        }
    }

    @Composable
    private fun Label(text: String) {
        Text(text = text, modifier = Modifier.testTag(text))
    }
}
