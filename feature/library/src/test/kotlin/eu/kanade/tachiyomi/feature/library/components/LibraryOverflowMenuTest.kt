package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.library.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryOverflowMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the app's entries sit above the import and close the menu`() {
        val calls = mutableListOf<String>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryOverflowMenu(
                    isImportEnabled = true,
                    onImportClick = { calls += "import" },
                    overflowItems = { onDismiss ->
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            onClick = {
                                onDismiss()
                                calls += "settings"
                            },
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithTag(LIBRARY_MORE_TAG).performClick()
        composeRule.onNodeWithText(string(R.string.library_import_backup)).assertIsDisplayed()
        composeRule.onNodeWithText("Settings").performClick()

        composeRule.onNodeWithText("Settings").assertDoesNotExist()
        assertEquals(listOf("settings"), calls)
    }

    private fun string(id: Int): String = RuntimeEnvironment.getApplication().getString(id)
}
