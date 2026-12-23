package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.feature.library.state.HopperHiding
import eu.kanade.tachiyomi.feature.library.state.LibraryContentData
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val LONG_PRESS_TIP = "Press and hold to edit a category"

/** "Show all categories" off, driven through the reducer: the selector swaps the category and a search widens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class LibrarySingleCategoryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryCategory(id = 1L, name = "Reading", order = 0)
    private val later = LibraryCategory(id = 2L, name = "Later", order = 1)
    private var state by mutableStateOf(initialState())

    @Test
    fun `the selector swaps the shown category`() {
        show()
        assertTrue(isShown("Vagabond"))

        composeRule.onNodeWithContentDescription("Categories").performClick()
        composeRule.onAllNodesWithText("Later", substring = true).onLast().performClick()
        composeRule.waitForIdle()

        assertTrue(isShown("Monster"))
        assertFalse(isShown("Vagabond"))
    }

    @Test
    fun `the header picks a category where the selector is hidden, and folds nothing`() {
        state = state.copy(display = state.display.copy(hopperHiding = HopperHiding.ALWAYS))
        show()
        composeRule.onNodeWithContentDescription("Categories").assertDoesNotExist()

        composeRule.onNode(isHeading() and hasText("Reading", substring = true)).performClick()
        composeRule.waitForIdle()
        assertTrue(isShown("Vagabond"))

        composeRule.onNodeWithText("Later").performClick()
        composeRule.waitForIdle()

        assertTrue(isShown("Monster"))
        assertFalse(isShown("Vagabond"))
    }

    @Test
    fun `a swipe over the list brings the next category and the one back`() {
        show()

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertTrue(isShown("Monster"))

        composeRule.onRoot().performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertTrue(isShown("Vagabond"))
    }

    @Test
    fun `dragging the selector moves it to that side`() {
        show()

        composeRule.onNodeWithContentDescription("Categories").performTouchInput { swipeRight(endX = right * 3) }
        composeRule.waitForIdle()

        assertEquals(2, state.display.hopperGravity)
    }

    @Test
    fun `the first fold tells about the long press, once`() {
        state =
            state
                .copy(display = state.display.copy(isAllCategoriesShown = true, isLongPressTipPending = true))
                .reduce(LibraryEvent.KindSelected(MediaKind.MANGA))
        show()
        composeRule.onNodeWithText(LONG_PRESS_TIP).assertDoesNotExist()

        composeRule.onNode(isHeading() and hasText("Reading", substring = true)).performClick()

        composeRule.onNodeWithText(LONG_PRESS_TIP).assertExists()
        assertFalse(state.display.isLongPressTipPending)

        composeRule.mainClock.advanceTimeBy(6_000L)

        composeRule.onNodeWithText(LONG_PRESS_TIP).assertDoesNotExist()
    }

    @Test
    fun `the first drag ends the selector's tip and keeps the side it was dragged to`() {
        state = state.copy(display = state.display.copy(isHopperTipPending = true))
        show()

        composeRule.onNodeWithContentDescription("Categories").performTouchInput { swipeRight(endX = right * 3) }
        composeRule.waitForIdle()

        assertFalse(state.display.isHopperTipPending)
    }

    @Test
    fun `the search field's button widens a search to every category`() {
        show()
        composeRule.onNodeWithContentDescription("Search all categories").assertDoesNotExist()
        composeRule.onNode(hasSetTextAction()).performTextInput("monster")
        assertFalse(isShown("Monster"))

        composeRule.onNodeWithContentDescription("Search all categories").performClick()

        assertTrue(isShown("Monster"))
    }

    @Test
    fun librarySingleCategorySearch() {
        search()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun librarySearchAllCategoriesDark() {
        state = state.copy(display = state.display.copy(isSearchAcrossCategories = true))
        search(darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h720dp-xhdpi", fontScale = 1.3f)
    fun librarySingleCategorySearchPtBrFontScale() {
        search()
        composeRule.onRoot().captureRoboImage()
    }

    // A grid cell describes itself as a whole, so its title is only in the unmerged tree.
    // A grid cell describes itself as a whole and draws its title twice, so it is counted in the unmerged tree.
    private fun isShown(title: String): Boolean =
        composeRule
            .onAllNodes(hasText(title) and !hasSetTextAction(), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun search(darkTheme: Boolean = false) {
        show(darkTheme)
        composeRule.onNode(hasSetTextAction()).performTextInput("n")
        composeRule.waitForIdle()
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(darkTheme: Boolean = false) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    LibraryContent(
                        state = state,
                        onEvent = { event: LibraryEvent -> state = state.reduce(event) },
                        onEntryClick = {},
                        onImportClick = {},
                    )
                }
            }
        }
    }

    private fun initialState(): LibraryUiState {
        val entries =
            listOf(entry("Vagabond", reading), entry("Gintama", reading), entry("Monster", later))
        val library =
            LibraryUiState(
                isLoading = false,
                content =
                    LibraryContentData(
                        entries = entries,
                        mangaCategories = listOf(reading, later),
                        novelCategories = emptyList(),
                    ),
            )

        return library
            .copy(display = library.display.copy(isAllCategoriesShown = false))
            .reduce(LibraryEvent.KindSelected(MediaKind.MANGA))
    }

    private fun entry(
        title: String,
        category: LibraryCategory,
    ): LibraryEntry =
        LibraryEntry(
            work =
                Work(
                    key = WorkKey(sourceId = 1L, path = "/$title"),
                    title = title,
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
            chapters = emptyList(),
            details = LibraryDetails(category = category),
            id = title.hashCode().toLong(),
        )

    private companion object {
        const val COVER_COLOR = 0xFF5B6CB0.toInt()
    }
}
