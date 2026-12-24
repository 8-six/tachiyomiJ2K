package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_CATEGORY_CARD_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class LibraryCurrentCategoryTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the search card names the category on screen without any setting`() {
        show(isCardShown = false)

        // The section's header and the line under the search hint.
        composeRule.onAllNodesWithText("Reading", useUnmergedTree = true).assertCountEquals(2)
        composeRule.onNodeWithTag(LIBRARY_CATEGORY_CARD_TAG).assertDoesNotExist()
    }

    @Test
    fun `always show current category adds the card, which offers the others`() {
        show(isCardShown = true)

        composeRule.onNodeWithTag(LIBRARY_CATEGORY_CARD_TAG).performClick()

        // The header of the other category and its entry in the card's menu.
        composeRule.onAllNodesWithText("Later", useUnmergedTree = true).assertCountEquals(2)
    }

    private fun show(isCardShown: Boolean) {
        val sections =
            listOf("Reading", "Later").mapIndexed { index, name ->
                LibrarySection(
                    key = LibraryGroupKey.Category(LibraryCategory(id = index + 1L, name = name, order = index)),
                    title = name,
                    collapseKey = name,
                    entries =
                        listOf(
                            LibraryEntryItem(
                                id = index + 1L,
                                key = WorkKey(sourceId = 1L, path = "/$name"),
                                title = "Work $index",
                                kind = MediaKind.MANGA,
                            ),
                        ),
                )
            }

        val state =
            LibraryUiState(
                isLoading = false,
                display = LibraryDisplaySettings(isCurrentCategoryShown = isCardShown),
                sections = sections,
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryContent(state = state, onEvent = {}, onEntryClick = {}, onImportClick = {})
            }
        }
    }
}
