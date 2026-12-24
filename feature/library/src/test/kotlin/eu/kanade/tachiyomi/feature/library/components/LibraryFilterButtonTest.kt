package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibraryFilterButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a long press names the filter button`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) { LibraryFilterButton(isActive = false, onClick = {}) }
        }

        composeRule.onNodeWithContentDescription("Filter").performTouchInput { longClick() }

        composeRule.onNodeWithText("Filter").assertExists()
    }

    @Test
    fun `with a filter in use the long press clears it instead`() {
        var clears = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryFilterButton(isActive = true, onClick = {}, onLongClick = { clears++ })
            }
        }

        composeRule.onNodeWithContentDescription("Filter").performTouchInput { longClick() }

        composeRule.onNodeWithText("Filter").assertDoesNotExist()
        assertEquals(1, clears)
    }
}
