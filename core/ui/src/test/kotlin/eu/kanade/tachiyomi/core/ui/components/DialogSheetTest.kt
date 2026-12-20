package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class DialogSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `alert dialog shows title and runs confirm and dismiss actions`() {
        var isConfirmed = false
        var isDismissed = false

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiAlertDialog(
                    onDismissRequest = { isDismissed = true },
                    title = { Text("Remove entry") },
                    text = { Text("This cannot be undone") },
                    confirmButton = { TachiButton(text = "Remove", onClick = { isConfirmed = true }) },
                    dismissButton = { TachiButton(text = "Cancel", onClick = { isDismissed = true }) },
                )
            }
        }

        composeRule.onNodeWithText("Remove entry").assertExists()
        composeRule.onNodeWithText("This cannot be undone").assertExists()
        composeRule.onNodeWithText("Remove").performClick()
        assertTrue(isConfirmed)
        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(isDismissed)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `bottom sheet shows its content`() {
        var isVisible by mutableStateOf(true)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                if (isVisible) {
                    TachiModalBottomSheet(
                        onDismissRequest = { isVisible = false },
                    ) {
                        Text("Sheet content")
                    }
                }
            }
        }

        composeRule.onNodeWithText("Sheet content").assertExists()
    }
}
