package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DelayedLoadingStateTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a short load shows no indicator and a long one does`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                DelayedLoadingState(label = "Fetching")
            }
        }

        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS - 100)
        composeRule.onNodeWithContentDescription("Fetching").assertDoesNotExist()

        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onNodeWithContentDescription("Fetching").assertExists()
    }
}
