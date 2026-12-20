package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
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
class LibraryGroupingSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `groupings follow the j2k order`() {
        assertEquals(
            listOf(
                LibraryGrouping.CATEGORY,
                LibraryGrouping.TAG,
                LibraryGrouping.SOURCE,
                LibraryGrouping.STATUS,
                LibraryGrouping.AUTHOR,
                LibraryGrouping.TRACKING_STATUS,
                LibraryGrouping.LANGUAGE,
                LibraryGrouping.UNGROUPED,
            ),
            libraryGroupingOptions(hasCategories = true),
        )
    }

    @Test
    fun `without categories the category grouping reads as ungrouped`() {
        show(grouping = LibraryGrouping.UNGROUPED, hasCategories = false)

        assertEquals(false, LibraryGrouping.UNGROUPED in libraryGroupingOptions(hasCategories = false))
        composeRule.onNodeWithText("Ungrouped").assertIsSelected()
        composeRule.onNodeWithText("Categories").assertDoesNotExist()
    }

    @Test
    fun `picking a grouping reports it`() {
        var picked: LibraryGrouping? = null

        show(grouping = LibraryGrouping.CATEGORY, hasCategories = true, onGroupingChange = { picked = it })

        composeRule.onNodeWithText("Categories").assertIsSelected()
        composeRule.onNodeWithText("Author").assertIsNotSelected().performClick()

        assertEquals(LibraryGrouping.AUTHOR, picked)
    }

    @Test
    fun libraryGroupingSheet() {
        show(grouping = LibraryGrouping.SOURCE, hasCategories = true)

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryGroupingSheetDark() {
        show(grouping = LibraryGrouping.CATEGORY, hasCategories = true)

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        grouping: LibraryGrouping,
        hasCategories: Boolean,
        onGroupingChange: (LibraryGrouping) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    LibraryGroupingSheetContent(
                        grouping = grouping,
                        hasCategories = hasCategories,
                        onGroupingChange = onGroupingChange,
                    )
                }
            }
        }
    }
}
