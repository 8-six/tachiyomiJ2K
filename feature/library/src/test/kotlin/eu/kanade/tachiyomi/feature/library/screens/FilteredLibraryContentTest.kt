package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_DISPLAY_SHEET_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GROUPING_SHEET_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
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
class FilteredLibraryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<LibraryEvent>()
    private var isBack = false

    private val filtered =
        LibraryUiState(
            isLoading = false,
            scope = LibraryScope(tags = listOf("Drama")),
            scopeCounts = mapOf(MediaKind.MANGA to 3, MediaKind.NOVEL to 1),
            sections =
                listOf(
                    section(id = 4L, name = "Reading", titles = listOf("Blue Period", "Frieren")),
                    section(id = 5L, name = "Finished", titles = listOf("Dungeon Meshi")),
                ),
        )

    @Test
    fun `the title, back and the works are shown`() {
        show(filtered)

        composeRule.onNodeWithText("Drama").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Frieren", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertTrue(isBack)
    }

    @Test
    fun `the bar has group and display options but no filter or search`() {
        show(filtered)

        composeRule.onNodeWithContentDescription("Filter").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Search").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Group library by…").performClick()
        composeRule.onNodeWithTag(LIBRARY_GROUPING_SHEET_TAG).assertExists()
    }

    @Test
    fun `display options open their sheet`() {
        show(filtered)
        composeRule.onNodeWithContentDescription("Display options").performClick()

        composeRule.onNodeWithTag(LIBRARY_DISPLAY_SHEET_TAG).assertExists()
    }

    @Test
    fun `headers do not fold or refresh and a pull starts no update`() {
        show(filtered)
        composeRule.onNode(hasText("Reading") and isHeading()).assertHasNoClickAction()
        composeRule.onNodeWithContentDescription("Update Reading").assertDoesNotExist()
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertEquals(emptyList<LibraryEvent>(), events)
    }

    @Test
    fun `the switch changes between manga and novels`() {
        show(filtered)
        composeRule.onNodeWithText("Novels (1)").performClick()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.KindSelected(MediaKind.NOVEL)), events)
    }

    @Test
    fun `one kind needs no switch`() {
        show(filtered.copy(scopeCounts = mapOf(MediaKind.MANGA to 3)))

        composeRule.onNodeWithText("Manga (3)").assertDoesNotExist()
    }

    @Test
    fun `a scope without works says so and offers nothing to clear`() {
        show(filtered.copy(sections = emptyList(), scopeCounts = emptyMap()))

        composeRule.onNodeWithText("Nothing in your library matches").assertIsDisplayed()
        composeRule.onNodeWithText("Clear filters").assertDoesNotExist()
    }

    @Test
    fun filteredLight() {
        show(filtered)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun filteredDark() {
        show(filtered, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun filteredLargeFont() {
        show(filtered)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun filteredPortuguese() {
        show(filtered)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun filteredEmpty() {
        show(filtered.copy(sections = emptyList(), scopeCounts = emptyMap()))
        composeRule.onRoot().captureRoboImage()
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: LibraryUiState,
        darkTheme: Boolean = false,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    FilteredLibraryContent(
                        state = state,
                        title = "Drama",
                        onEvent = events::add,
                        onEntryClick = {},
                        onBack = { isBack = true },
                    )
                }
            }
        }
    }

    private fun section(
        id: Long,
        name: String,
        titles: List<String>,
    ): LibrarySection =
        LibrarySection(
            key = LibraryGroupKey.Category(LibraryCategory(id = id, name = name)),
            title = name,
            collapseKey = id.toString(),
            itemCount = titles.size,
            entries =
                titles.map { title ->
                    LibraryEntryItem(
                        id = title.hashCode().toLong(),
                        key = WorkKey(sourceId = 1L, path = "/$title"),
                        title = title,
                        kind = MediaKind.MANGA,
                        coverUrl = "cover://$title",
                    )
                },
        )

    private companion object {
        const val COVER_COLOR = 0xFF5B7DB1.toInt()
    }
}
