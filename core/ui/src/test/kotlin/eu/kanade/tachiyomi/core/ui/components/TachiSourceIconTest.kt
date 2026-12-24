package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TachiSourceIconTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `without a picture or a fallback it shows the name's first letter`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) { TachiSourceIcon(name = "bato", url = null) }
        }

        composeRule.onNodeWithText("B").assertExists()
    }
}
