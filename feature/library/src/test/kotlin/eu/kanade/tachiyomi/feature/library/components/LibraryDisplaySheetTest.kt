package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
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
class LibraryDisplaySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var latest: LibraryDisplaySheetState
    private var editCategoriesClicks = 0

    @Test
    fun `grid size steps follow the j2k slider`() {
        assertEquals(3f, gridSizeToStep(1f))
        assertEquals(0f, gridSizeToStep(-0.5f))
        assertEquals(7f, gridSizeToStep(3f))
        assertEquals(7f, gridSizeToStep(10f))
        assertEquals(1f, gridStepToSize(3f))
        assertEquals(-0.5f, gridStepToSize(0f))
    }

    @Test
    fun `picking compact grid shows its authors option`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Show authors in compact grid").assertDoesNotExist()
        composeRule.onNodeWithText("Compact").performClick()

        assertEquals(LibraryLayout.COMPACT_GRID, latest.display.layout)
        composeRule.onNodeWithText("Compact").assertIsSelected()
        composeRule.onNodeWithText("Show authors in compact grid").performScrollTo().performClick()
        assertEquals(true, latest.display.isCompactGridAuthors)
    }

    @Test
    fun `staggered grid waits for non uniform covers`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Use staggered grid").assertIsNotEnabled()
        composeRule
            .onNodeWithText("Uniform grid covers")
            .performScrollTo()
            .assertIsOn()
            .performClick()

        assertEquals(false, latest.display.isUniformGrid)
        composeRule
            .onNodeWithText("Use staggered grid")
            .performScrollTo()
            .assertIsOff()
            .performClick()
        assertEquals(true, latest.display.isStaggeredGrid)
    }

    @Test
    fun `reset puts the grid back to the default size`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(gridSize = 2f), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Reset").performScrollTo().performClick()

        assertEquals(1f, latest.display.gridSize)
        composeRule.onNodeWithText("Reset").assertIsNotEnabled()
    }

    @Test
    fun `badges tab edits badges and display badges`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Dot").performScrollTo().performClick()
        composeRule.onNodeWithText("Source icon").performScrollTo().performClick()
        composeRule.onNodeWithText("Download badges").performScrollTo().performClick()

        assertEquals(UnreadBadgeMode.DOT, latest.badges.unreadMode)
        assertEquals(true, latest.badges.isDownloadBadgeShown)
        assertEquals(true, latest.display.isSourceBadgeShown)
    }

    @Test
    fun `categories tab edits the category options`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Show empty categories while filtering").performScrollTo().performClick()

        assertEquals(true, latest.display.isShowingEmptyCategoriesWhileFiltering)
    }

    @Test
    fun `the current category is only named while every category shows, as in J2K`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Always show current category").assertIsEnabled()
        composeRule.onNodeWithText("Show all categories").performScrollTo().performClick()

        composeRule.onNodeWithText("Always show current category").assertIsNotEnabled()
    }

    @Test
    fun `categories tab opens edit categories`() {
        showSheet(LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings()))

        composeRule.onNodeWithText("Add/Edit categories").performScrollTo().performClick()

        assertEquals(1, editCategoriesClicks)
    }

    @Test
    fun libraryDisplaySheet() {
        showSheet(
            LibraryDisplaySheetState(
                LibraryDisplaySettings(layout = LibraryLayout.COMPACT_GRID, isUniformGrid = false),
                LibraryBadgeSettings(),
            ),
        )

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryDisplaySheetBadgesDark() {
        showSheet(
            LibraryDisplaySheetState(LibraryDisplaySettings(), LibraryBadgeSettings(isDownloadBadgeShown = true)),
        )

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryDisplaySheetCategories() {
        showSheet(
            LibraryDisplaySheetState(LibraryDisplaySettings(isCollapsedDynamicAtBottom = true), LibraryBadgeSettings()),
        )

        composeRule.onRoot().captureRoboImage()
    }

    // Shows the sheet with its settings kept in state, as the screen does; [latest] follows them.
    private fun showSheet(initial: LibraryDisplaySheetState) {
        latest = initial

        composeRule.setContent {
            var state by remember { mutableStateOf(initial) }

            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    LibraryDisplaySheetContent(
                        state = state,
                        onDisplayChange = { display ->
                            state = state.copy(display = display)
                            latest = state
                        },
                        onBadgesChange = { badges ->
                            state = state.copy(badges = badges)
                            latest = state
                        },
                        onEditCategories = { editCategoriesClicks++ },
                    )
                }
            }
        }
    }
}
