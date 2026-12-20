package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryFilterSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `picking a filter leaves it alone in its group`() {
        val filter = showSheet(LibraryFilter())

        composeRule.onNodeWithText("Downloaded").performClick()

        assertEquals(FilterState.INCLUDE, filter().downloaded)
        composeRule.onNodeWithText("Downloaded").assertIsOn()
        composeRule.onNodeWithText("Not downloaded").assertDoesNotExist()

        composeRule.onNodeWithText("Downloaded").performClick()

        assertEquals(FilterState.IGNORE, filter().downloaded)
        composeRule.onNodeWithText("Not downloaded").assertExists()
    }

    @Test
    fun `clear filters shows only while a filter is on`() {
        val filter = showSheet(LibraryFilter(unread = UnreadFilter.UNREAD_AND_STARTED))

        composeRule.onNodeWithText("Clear filters").performClick()

        assertEquals(LibraryFilter(), filter())
        composeRule.onNodeWithText("Clear filters").assertDoesNotExist()
    }

    @Test
    fun `the expand button follows the sections`() {
        var isExpandRequested: Boolean? = null

        show(
            LibraryFilterSheetState(filter = LibraryFilter(), areAllExpanded = true),
            onExpandAll = { isExpandRequested = it },
        )

        composeRule.onNodeWithText("Collapse all categories").performClick()

        assertEquals(false, isExpandRequested)
    }

    @Test
    fun `one section hides the expand button`() {
        var isExpandRequested: Boolean? = null

        show(
            LibraryFilterSheetState(filter = LibraryFilter(), areAllExpanded = null),
            onExpandAll = { isExpandRequested = it },
        )

        composeRule.onNodeWithText("Expand all categories").assertDoesNotExist()
        composeRule.onNodeWithText("Collapse all categories").assertDoesNotExist()
        assertNull(isExpandRequested)
    }

    @Test
    fun `group by opens the grouping choice`() {
        var clicks = 0

        show(LibraryFilterSheetState(filter = LibraryFilter(), areAllExpanded = null), onGroupByClick = { clicks++ })

        composeRule.onNodeWithText("Group library by…").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun libraryFilterSheet() {
        show(
            LibraryFilterSheetState(
                filter = LibraryFilter(unread = UnreadFilter.INCLUDE, downloaded = FilterState.EXCLUDE),
                areAllExpanded = false,
            ),
        )

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryFilterSheetDark() {
        show(LibraryFilterSheetState(filter = LibraryFilter(completed = FilterState.INCLUDE), areAllExpanded = true))

        composeRule.onRoot().captureRoboImage()
    }

    // Shows the sheet with its filter kept in state, as the screen does, and returns a reader for it.
    private fun showSheet(initial: LibraryFilter): () -> LibraryFilter {
        var latest = initial

        composeRule.setContent {
            var filter by remember { mutableStateOf(initial) }

            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    LibraryFilterSheetContent(
                        state = LibraryFilterSheetState(filter = filter, areAllExpanded = null),
                        onFilterChange = { next ->
                            filter = next
                            latest = next
                        },
                        actions = LibraryFilterSheetActions(),
                    )
                }
            }
        }

        return { latest }
    }

    private fun show(
        state: LibraryFilterSheetState,
        onExpandAll: (Boolean) -> Unit = {},
        onGroupByClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    LibraryFilterSheetContent(
                        state = state,
                        onFilterChange = {},
                        actions = LibraryFilterSheetActions(onExpandAll = onExpandAll, onGroupByClick = onGroupByClick),
                    )
                }
            }
        }
    }
}
