package eu.kanade.tachiyomi.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.pressBack
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiSearchBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `back clears the text first, and only then leaves the page`() {
        val field = TextFieldState("blue")
        var pageBacks = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                BackHandler { pageBacks++ }
                TachiSearchBar(field = field, hint = "Search", clearLabel = "Clear", onSearch = {})
            }
        }

        composeRule.waitForIdle()
        pressBack()
        composeRule.waitForIdle()

        assertEquals("", field.text.toString())
        assertEquals(0, pageBacks)

        pressBack()

        assertEquals(1, pageBacks)
    }

    @Test
    fun `the arrow of a main tab clears the text and leaves the field, the X only clears it`() {
        val field = TextFieldState()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiSearchBar(
                    field = field,
                    hint = "Find",
                    clearLabel = "Clear",
                    onSearch = {},
                    fieldModifier = Modifier.testTag("field"),
                    hasBackArrow = true,
                )
            }
        }

        composeRule.onNodeWithContentDescription("Search").performClick()
        composeRule.onNodeWithTag("field").assertIsFocused()
        composeRule.onNodeWithTag("field").performTextInput("blue")
        composeRule.onNodeWithContentDescription("Clear").performClick()

        assertEquals("", field.text.toString())
        composeRule.onNodeWithTag("field").assertIsFocused()

        composeRule.onNodeWithTag("field").performTextInput("blue")
        composeRule.onNodeWithContentDescription("Close search").performClick()

        assertEquals("", field.text.toString())
        composeRule.onNodeWithTag("field").assertIsNotFocused()
        composeRule.onNodeWithContentDescription("Search").assertExists()
    }
}
