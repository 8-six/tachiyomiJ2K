package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryOverflowMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the library's actions stand over the app's, and each closes the menu`() {
        val calls = mutableListOf<String>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryOverflowMenu(
                    grouping =
                        LibraryGroupingChoice(
                            grouping = LibraryGrouping.CATEGORY,
                            hasCategories = true,
                            onPick = { picked -> calls += picked.name },
                        ),
                    onUpdate = { calls += "update" },
                    onRandom = { calls += "random" },
                    onAppearance = { calls += "appearance" },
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

        for (item in listOf("Update", "Random", "Appearance", "Settings")) {
            composeRule.onNodeWithTag(LIBRARY_MORE_TAG).performClick()
            composeRule.onNodeWithText(item).performClick()
        }

        composeRule.onNodeWithTag(LIBRARY_MORE_TAG).performClick()
        composeRule.onNodeWithText("Group by").performClick()
        composeRule.onNodeWithText("Manga or novel").performClick()

        composeRule.onNodeWithText("Settings").assertDoesNotExist()
        assertEquals(listOf("update", "random", "appearance", "settings", "MEDIA_KIND"), calls)
    }
}
