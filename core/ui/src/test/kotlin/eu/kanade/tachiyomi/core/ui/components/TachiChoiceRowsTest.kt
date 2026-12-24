package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiChoiceRowsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a tap on a row's label turns or picks it, on a row at least 48 dp tall`() {
        val taps = mutableListOf<String>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    TachiCheckRow(isChecked = false, onCheckedChange = { taps += "check $it" }) { Text("Check") }
                    TachiRadioRow(isSelected = true, onClick = { taps += "radio" }) { Text("Radio") }
                    TachiSwitchRow(isChecked = false, onCheckedChange = { taps += "switch $it" }) { Text("Switch") }
                }
            }
        }

        composeRule
            .onNodeWithText("Check")
            .assertIsOff()
            .assertHeightIsEqualTo(48.dp)
            .performClick()
        composeRule
            .onNodeWithText("Radio")
            .assertIsSelected()
            .performClick()
        composeRule
            .onNodeWithText("Switch")
            .assertIsOff()
            .performClick()

        assertEquals(listOf("check true", "radio", "switch true"), taps)
    }
}
