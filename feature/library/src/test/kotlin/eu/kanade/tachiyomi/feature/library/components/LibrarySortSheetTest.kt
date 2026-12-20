package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class LibrarySortSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `sorts follow the j2k order with the new sorts at the end`() {
        assertEquals(
            listOf(
                LibrarySort.TITLE,
                LibrarySort.LAST_READ,
                LibrarySort.LATEST_CHAPTER,
                LibrarySort.UNREAD,
                LibrarySort.TOTAL_CHAPTERS,
                LibrarySort.DATE_ADDED,
                LibrarySort.DATE_FETCHED,
                LibrarySort.DRAG_AND_DROP,
                LibrarySort.AUTHOR,
                LibrarySort.ARTIST,
                LibrarySort.SOURCE,
                LibrarySort.RANDOM,
            ),
            LibrarySortOptions,
        )
        assertEquals(LibrarySort.entries.toSet(), LibrarySortOptions.toSet())
    }

    @Test
    fun `the current sort is selected with its direction and picks are reported`() {
        var picked: LibrarySort? = null

        show(sorting = LibrarySorting(sort = LibrarySort.UNREAD, isAscending = false), onSortPick = { picked = it })

        composeRule
            .onNodeWithText("Unread")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Descending"))
        composeRule.onNodeWithText("Date added").assertIsNotSelected().performClick()

        assertEquals(LibrarySort.DATE_ADDED, picked)
    }

    @Test
    fun `dynamic groups sort by category instead of by hand`() {
        show(sorting = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP), isDynamic = true)

        composeRule.onNodeWithText("Category").assertIsSelected()
        composeRule.onNodeWithText("Drag & drop").assertDoesNotExist()
    }

    @Test
    fun librarySortSheet() {
        show(sorting = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false))

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun librarySortSheetDark() {
        show(sorting = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP), isDynamic = true)

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        sorting: LibrarySorting,
        isDynamic: Boolean = false,
        onSortPick: (LibrarySort) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    LibrarySortSheetContent(sorting = sorting, isDynamic = isDynamic, onSortPick = onSortPick)
                }
            }
        }
    }
}
