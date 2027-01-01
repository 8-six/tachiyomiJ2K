package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.categories.CategoriesUiState
import eu.kanade.tachiyomi.feature.library.categories.CategoryRow
import eu.kanade.tachiyomi.feature.library.categories.CategoryRows
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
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
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibraryPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<LibraryEvent>()

    private val state = LibraryUiState(isLoading = false)

    private val categories =
        CategoriesUiState(
            categories =
                CategoryRows(
                    listOf(
                        CategoryRow(id = 1L, name = "Lendo", mangaCount = 58, novelCount = 4),
                        CategoryRow(id = 2L, name = "Para depois", mangaCount = 23),
                        CategoryRow(id = 3L, name = "Favoritas", mangaCount = 12),
                        CategoryRow(id = 4L, name = "Concluídas", mangaCount = 40),
                    ),
                ),
            isLoading = false,
            hiddenIds = setOf(4L),
        )

    @Test
    fun `each page changes its own settings`() {
        show(LibraryPanelPage.DISPLAY)

        composeRule.onNodeWithText("Compact").performClick()
        composeRule.onNodeWithText("Dot").performScrollTo().performClick()
        composeRule.onNodeWithText("Categories").performClick()
        composeRule.onNodeWithText("Button").performClick()

        assertEquals(
            LibraryLayout.COMPACT_GRID,
            (events[0] as LibraryEvent.DisplaySettingsChanged).settings.layout,
        )
        assertEquals(UnreadBadgeMode.DOT, (events[1] as LibraryEvent.BadgeSettingsChanged).settings.unreadMode)
        assertEquals(
            LibraryCategoryJump.BUTTON,
            (events[2] as LibraryEvent.DisplaySettingsChanged).settings.categoryJump,
        )
    }

    @Test
    fun `a swipe goes to the other page`() {
        show(LibraryPanelPage.DISPLAY)

        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Lendo").assertIsDisplayed()

        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).performTouchInput { swipeRight() }
        composeRule.onNodeWithText("Columns").assertIsDisplayed()
    }

    @Test
    fun `a slanted drag scrolls the page and does not turn it`() {
        show(LibraryPanelPage.DISPLAY)

        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).performTouchInput {
            val start = Offset(x = centerX, y = height * 0.9f)

            swipe(start = start, end = start + Offset(x = -width * 0.45f, y = -width * 0.3f), durationMillis = 400)
        }

        composeRule.onNodeWithText("Columns").assertExists()
        composeRule.onNodeWithText("Lendo").assertIsNotDisplayed()
    }

    @Test
    fun `the compact grid hides its titles and shows them again`() {
        var shown by mutableStateOf(state.copy(display = LibraryDisplaySettings(layout = LibraryLayout.COMPACT_GRID)))

        show(LibraryPanelPage.DISPLAY, shownState = { shown }) { event ->
            shown = shown.copy(display = (event as LibraryEvent.DisplaySettingsChanged).settings)
        }

        composeRule.onNodeWithText("Show titles").performScrollTo().performClick()
        assertEquals(LibraryLayout.COVER_ONLY_GRID, shown.display.layout)

        // It is the format in use, so it keeps its titles hidden.
        composeRule.onNodeWithText("Compact").performScrollTo().performClick()
        assertEquals(LibraryLayout.COVER_ONLY_GRID, shown.display.layout)

        composeRule.onNodeWithText("Show titles").performScrollTo().performClick()
        assertEquals(LibraryLayout.COMPACT_GRID, shown.display.layout)
    }

    @Test
    fun `a staggered grid waits for covers of their own shape`() {
        show(LibraryPanelPage.DISPLAY, state.copy(display = LibraryDisplaySettings(isUniformGrid = true)))

        composeRule.onNode(isToggleable() and hasText("Staggered grid")).assertIsNotEnabled()
    }

    @Test
    fun `a list asks nothing about the shape of a grid`() {
        show(LibraryPanelPage.DISPLAY, state.copy(display = LibraryDisplaySettings(layout = LibraryLayout.LIST)))

        composeRule.onNodeWithText("Staggered grid").assertDoesNotExist()
        composeRule.onNodeWithText("Uniform covers").assertDoesNotExist()
    }

    @Test
    fun panelDisplay() {
        capture(LibraryPanelPage.DISPLAY)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun panelDisplayDark() {
        show(
            page = LibraryPanelPage.DISPLAY,
            shown =
                state.copy(
                    badgeSettings = LibraryBadgeSettings(isLanguageBadgeShown = true, isDownloadBadgeShown = true),
                    display =
                        LibraryDisplaySettings(
                            layout = LibraryLayout.COMPACT_GRID,
                            gridSize = 1f,
                            isUniformGrid = false,
                            isStaggeredGrid = true,
                            isOutlineOnCovers = false,
                            isCompactGridAuthors = true,
                            isSourceBadgeShown = true,
                        ),
                ),
        )
        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun panelCategoriesPortuguese() {
        capture(LibraryPanelPage.CATEGORIES)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h740dp-450dpi", fontScale = 1.3f)
    fun panelDisplayLargeFont() {
        capture(LibraryPanelPage.DISPLAY)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h740dp-450dpi", fontScale = 1.3f)
    fun panelBadgesLargeFont() {
        show(LibraryPanelPage.DISPLAY)
        composeRule.onNodeWithText("Fonte").performScrollTo()
        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-night-450dpi", fontScale = 0.85f)
    fun panelCategoriesSelectionDark() {
        show(LibraryPanelPage.CATEGORIES)
        // Without a finger, whose ripple differs run to run.
        composeRule.onNodeWithText("Lendo").performSemanticsAction(SemanticsActions.OnLongClick)
        composeRule.onNodeWithText("Favoritas").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun panelCategoriesEmpty() {
        show(LibraryPanelPage.CATEGORIES, categories = CategoriesUiState(isLoading = false))

        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).captureRoboImage()
    }

    private fun capture(page: LibraryPanelPage) {
        show(page)
        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).captureRoboImage()
    }

    private fun show(
        page: LibraryPanelPage,
        shown: LibraryUiState = state,
        categories: CategoriesUiState = this.categories,
        shownState: () -> LibraryUiState = { shown },
        onEvent: (LibraryEvent) -> Unit = { event -> events += event },
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface {
                    LibraryPanelContent(
                        state = shownState(),
                        onEvent = onEvent,
                        editor = CategoriesEditor(state = categories),
                        initialPage = page,
                    )
                }
            }
        }
    }
}
