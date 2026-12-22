package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TabsAndChipsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `primary tabs select and report the clicked tab`() {
        var selectedIndex by mutableIntStateOf(0)
        val tabs = listOf(TachiTab("Manga"), TachiTab("Novel"))

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiPrimaryTabs(tabs = tabs, selectedIndex = selectedIndex, onSelect = { selectedIndex = it })
            }
        }

        composeRule.onNodeWithText("Manga").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
        composeRule.onNodeWithText("Novel").performClick()
        composeRule.runOnIdle {
            assertEquals(1, selectedIndex)
        }

        composeRule.onNodeWithText("Novel").assertIsSelected()
    }

    @Test
    fun `secondary tabs select and report the clicked tab`() {
        var selectedIndex by mutableIntStateOf(1)
        val tabs = listOf(TachiTab("Details"), TachiTab("Chapters"))

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiSecondaryTabs(tabs = tabs, selectedIndex = selectedIndex, onSelect = { selectedIndex = it })
            }
        }

        composeRule.onNodeWithText("Chapters").assertIsSelected()
        composeRule.onNodeWithText("Details").performClick()
        composeRule.runOnIdle {
            assertEquals(0, selectedIndex)
        }

        composeRule.onNodeWithText("Details").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `filter chips toggle selection and meet the touch target`() {
        var isSelected by mutableStateOf(false)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiFilterChip(label = "Completed", selected = isSelected, onClick = { isSelected = !isSelected })
            }
        }

        composeRule
            .onNodeWithText("Completed")
            .assertTouchHeightIsEqualTo(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        composeRule.runOnIdle {
            assertEquals(true, isSelected)
        }

        composeRule.onNodeWithText("Completed").assertIsSelected()
    }

    @Test
    fun `input chips toggle selection and meet the touch target`() {
        var isSelected by mutableStateOf(true)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiInputChip(label = "English", selected = isSelected, onClick = { isSelected = !isSelected })
            }
        }

        composeRule.onNodeWithText("English").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
        composeRule.onNodeWithText("English").performClick()
        composeRule.runOnIdle {
            assertEquals(false, isSelected)
        }
    }

    @Test
    fun `segmented buttons select and report the clicked option`() {
        var selectedIndex by mutableIntStateOf(0)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiSegmentedButtons(
                    options = listOf("Light", "Dark"),
                    selectedIndex = selectedIndex,
                    onSelect = { selectedIndex = it },
                )
            }
        }

        composeRule.onNodeWithText("Light").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.runOnIdle {
            assertEquals(1, selectedIndex)
        }

        composeRule.onNodeWithText("Dark").assertIsSelected().assertWidthIsAtLeast(48.dp)
    }
}
