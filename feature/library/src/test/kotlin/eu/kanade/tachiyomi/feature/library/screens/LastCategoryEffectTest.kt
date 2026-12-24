package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class LastCategoryEffectTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<LibraryEvent>()

    private val state =
        LibraryUiState(
            isLoading = false,
            sections =
                listOf("Reading", "Later", "Done").mapIndexed { index, name ->
                    section(index = index, name = name)
                },
        )

    @Test
    fun `the library opens on the category last seen`() {
        show(state.copy(selectedMangaCategoryId = 2L, isLastUsedCategoryAtTop = false))

        // Its header and the line under the search hint.
        composeRule.onAllNodesWithText("Later", useUnmergedTree = true).assertCountEquals(2)
        composeRule.onNodeWithText("Reading 0").assertDoesNotExist()
        assertEquals(emptyList<LibraryEvent>(), events)
    }

    @Test
    fun `the first category opens at the top, with whatever is over it`() {
        show(state.copy(selectedMangaCategoryId = 2L, isLastUsedCategoryAtTop = true))

        composeRule.onAllNodesWithText("Reading", useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun `the category where the list stops is remembered`() {
        show(state.copy(selectedMangaCategoryId = 1L))

        repeat(SWIPES) {
            composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeUp() }
            composeRule.waitForIdle()
        }

        assertEquals(LibraryEvent.CategoryReached(3L), events.last())
    }

    @Test
    fun `a filtered list says nothing of the last category`() {
        show(state.copy(selectedMangaCategoryId = 2L, isLastUsedCategoryAtTop = false, searchQuery = "0"))

        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertEquals(0, events.count { event -> event is LibraryEvent.CategoryReached })
    }

    private fun show(state: LibraryUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                LibraryContent(state = state, onEvent = { events += it }, onEntryClick = {}, onImportClick = {})
            }
        }
    }

    private fun section(
        index: Int,
        name: String,
    ): LibrarySection =
        LibrarySection(
            key = LibraryGroupKey.Category(LibraryCategory(id = index + 1L, name = name, order = index)),
            title = name,
            collapseKey = name,
            entries =
                List(ENTRIES) { number ->
                    LibraryEntryItem(
                        id = index * ENTRIES + number + 1L,
                        key = WorkKey(sourceId = 1L, path = "/$name/$number"),
                        title = "$name $number",
                        kind = MediaKind.MANGA,
                    )
                },
        )

    private companion object {
        const val ENTRIES = 30
        const val SWIPES = 12
    }
}
