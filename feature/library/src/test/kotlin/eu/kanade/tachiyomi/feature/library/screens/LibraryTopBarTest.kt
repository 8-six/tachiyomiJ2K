package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_LARGE_TITLE_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_TOP_BAR_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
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
class LibraryTopBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryCategory(id = 4L, name = "Reading")

    private val library =
        LibraryUiState(
            isLoading = false,
            display = LibraryDisplaySettings(layout = LibraryLayout.LIST),
            sections =
                listOf(
                    LibrarySection(
                        key = LibraryGroupKey.Category(reading),
                        title = reading.name,
                        collapseKey = "4",
                        entries = (1..30).map { number -> entry("Entry $number") },
                    ),
                ),
        )

    private val smallToolbar = library.copy(display = library.display.copy(isLargeToolbar = false))

    @Test
    fun `the large toolbar shows the big title above the search card`() {
        show(library)

        assertTrue(titleHeight() > 0f)
        composeRule.onNodeWithText("Library").assertExists()
        composeRule.onNodeWithText(SEARCH_HINT).assertExists()
    }

    @Test
    fun `scrolling folds the big title and keeps the search card`() {
        show(library)

        scrollDown()

        assertEquals(0f, titleHeight())
        composeRule.onNodeWithText(SEARCH_HINT).assertExists()
        assertTrue(barHeight() > 0f)
    }

    @Test
    fun `the small toolbar has no big title and leaves with the scroll then comes back`() {
        show(smallToolbar)

        composeRule.onNodeWithTag(LIBRARY_LARGE_TITLE_TAG).assertDoesNotExist()
        val shown = barHeight()

        scrollDown()
        assertEquals(0f, barHeight())

        composeRule.onRoot().performTouchInput { swipeDown(startY = centerY, endY = centerY + SMALL_SWIPE) }
        composeRule.waitForIdle()
        assertTrue(barHeight() > 0f)
        assertTrue(barHeight() <= shown)
    }

    @Test
    fun libraryHeaderExpanded() {
        show(library)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryHeaderExpandedDark() {
        show(library, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryHeaderCollapsed() {
        show(library)
        scrollDown()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryHeaderCollapsedDark() {
        show(library, darkTheme = true)
        scrollDown()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun libraryHeaderFontScale13() {
        show(library)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun libraryHeaderCollapsedFontScale13() {
        show(library)
        scrollDown()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun libraryHeaderPortuguese() {
        show(library)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun libraryHeaderCollapsedPortuguese() {
        show(library)
        scrollDown()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryHeaderSmallToolbar() {
        show(smallToolbar)
        composeRule.onRoot().captureRoboImage()
    }

    private fun scrollDown() {
        composeRule.onRoot().performTouchInput { swipeUp(startY = bottom - EDGE, endY = top + EDGE) }
        composeRule.waitForIdle()
    }

    private fun titleHeight(): Float =
        composeRule
            .onNodeWithTag(LIBRARY_LARGE_TITLE_TAG)
            .getBoundsInRoot()
            .let { bounds -> (bounds.bottom - bounds.top).value }

    private fun barHeight(): Float =
        composeRule
            .onNodeWithTag(LIBRARY_TOP_BAR_TAG)
            .getBoundsInRoot()
            .let { bounds -> (bounds.bottom - bounds.top).value }

    private fun show(
        state: LibraryUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            CompositionLocalProvider(LocalInspectionMode provides true) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    LibraryContent(state = state, onEvent = {}, onEntryClick = {}, onImportClick = {})
                }
            }
        }
    }

    private fun entry(title: String): LibraryEntryItem =
        LibraryEntryItem(
            id = title.hashCode().toLong(),
            key = WorkKey(sourceId = 1L, path = "/$title"),
            title = title,
            kind = MediaKind.MANGA,
            author = "Tsubasa Yamaguchi",
            coverUrl = null,
            unreadCount = 0,
            badge =
                LibraryBadge(
                    unread = LibraryUnreadBadge.Hidden,
                    download = LibraryDownloadBadge.Hidden,
                    languageTag = null,
                ),
        )

    private companion object {
        const val SEARCH_HINT = "Search title, tags, source"
        const val EDGE = 40f
        const val SMALL_SWIPE = 200f
    }
}
