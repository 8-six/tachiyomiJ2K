package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiFoldRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the row opens and closes its rows and says which it did`() {
        var isExpanded by mutableStateOf(false)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiCardGroups {
                    TachiFoldRow(
                        label = "Auto-scroll",
                        summary = "Speed 4",
                        isExpanded = isExpanded,
                        onExpandedChange = { isExpanded = it },
                    )
                    TachiFoldRows(isExpanded = isExpanded) { Text(text = "Inside") }
                }
            }
        }

        val row = composeRule.onNodeWithText("Auto-scroll").assert(hasStateDescription("Collapsed"))

        composeRule.onNodeWithText("Inside").assertDoesNotExist()
        row.performClick().assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithText("Inside").assertExists()
        row.performSemanticsAction(SemanticsActions.Collapse)
        composeRule.onNodeWithText("Inside").assertDoesNotExist()
    }

    @Test
    fun `a choice row shows the pick and closes its dialog with the next one`() {
        var selected by mutableIntStateOf(0)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiChoiceRow(
                    label = "Rotation",
                    options = listOf("Free", "Locked"),
                    selected = selected,
                    onSelect = { selected = it },
                )
            }
        }

        composeRule.onNodeWithText("Free").assertHasClickAction().performClick()
        composeRule.onNode(isDialog()).assertExists()
        composeRule.onNodeWithText("Locked").performClick()

        assertEquals(1, selected)

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNodeWithText("Locked").assertExists()
    }
}
