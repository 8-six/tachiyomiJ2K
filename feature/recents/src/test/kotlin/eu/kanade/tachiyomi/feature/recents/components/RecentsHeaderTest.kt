package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w320dp-h640dp")
class RecentsHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the type chips stay while the next mode loads and go when it has no novel`() {
        var isLoading by mutableStateOf(false)
        var hasNovels by mutableStateOf(true)
        var selected by mutableStateOf(RecentsKindFilter.NOVEL)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    SharedRecentsKindChips(
                        header = rememberRecentsHeaderState(),
                        isLoading = isLoading,
                        hasNovels = hasNovels,
                        selected = selected,
                        onSelect = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Novel").assertIsSelected()

        isLoading = true
        hasNovels = false
        selected = RecentsKindFilter.ALL
        composeRule.onNodeWithText("Novel").assertIsSelected()

        isLoading = false
        composeRule.onNodeWithText("Novel").assertDoesNotExist()
    }

    @Test
    fun `the selected view chip scrolls into sight`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                RecentsModeTabs(selected = RecentsViewTab.UPCOMING, onSelect = {})
            }
        }

        composeRule.onNodeWithText("Upcoming").assertIsDisplayed()
    }
}
