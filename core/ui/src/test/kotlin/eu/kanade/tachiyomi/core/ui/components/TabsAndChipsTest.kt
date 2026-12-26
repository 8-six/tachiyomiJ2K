package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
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
    fun `every chip form reads its label at J2K's 13 sp`() {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                Column {
                    TachiFilterChip(selected = false, onClick = {}, label = { Text("Filter slot") })
                    TachiInputChip(selected = false, onClick = {}, label = { Text("Input slot") })
                    TachiAssistChip(onClick = {}, label = { Text("Assist") })
                    TachiSuggestionChip(onClick = {}, label = { Text("Suggestion") })
                }
            }
        }

        listOf("Filter slot", "Input slot", "Assist", "Suggestion").forEach { label ->
            val layouts = mutableListOf<TextLayoutResult>()

            composeRule
                .onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }

            val layout = layouts.single()

            assertEquals(13f, layout.layoutInput.style.fontSize.value, 0.01f)
        }
    }

    @Test
    fun `sheet tabs select and meet the touch target`() {
        var selectedIndex by mutableIntStateOf(0)

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiTabRow(selectedTabIndex = selectedIndex) {
                    listOf("General", "History", "Updates").forEachIndexed { index, title ->
                        TachiTab(
                            selected = selectedIndex == index,
                            onClick = { selectedIndex = index },
                            text = { Text(title) },
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("General").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
        composeRule.onNodeWithText("History").performClick()
        composeRule.runOnIdle {
            assertEquals(1, selectedIndex)
        }

        composeRule.onNodeWithText("History").assertIsSelected().assertTouchHeightIsEqualTo(48.dp)
    }

    @Test
    fun `segmented buttons select and report the clicked option`() {
        var selectedIndex by mutableIntStateOf(0)
        var primary = 0

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                primary = MaterialTheme.colorScheme.primary.toArgb()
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

        val bounds = composeRule.onNodeWithText("Dark").getUnclippedBoundsInRoot()
        val density = composeRule.density.density
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val x = ((bounds.left + 4.dp).value * density).toInt()
        val y = (((bounds.top + bounds.bottom) / 2).value * density).toInt()

        assertEquals(primary, pixels[x, y].toArgb())
    }
}
