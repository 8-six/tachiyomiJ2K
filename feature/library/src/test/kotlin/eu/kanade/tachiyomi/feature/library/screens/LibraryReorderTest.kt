package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadge
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDownloadBadge
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.LibraryUnreadBadge
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryTab
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.undone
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
class LibraryReorderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryCategory(id = 4L, name = "Reading")
    private val titles = listOf("Blue Period", "Frieren", "Dandadan", "Sakamoto Days")

    private val manual = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP)

    // Only a category in manual order can be dragged.
    private val loaded =
        LibraryUiState(
            isLoading = false,
            grouping = LibraryGrouping.CATEGORY,
            // Small enough for both categories to be on screen.
            display = LibraryDisplaySettings(gridSize = 1f),
            sections =
                listOf(
                    LibrarySection(
                        key = LibraryGroupKey.Category(reading),
                        title = reading.name,
                        collapseKey = "4",
                        sorting = manual,
                        entries = titles.map(::entry),
                    ),
                    LibrarySection(
                        key = LibraryGroupKey.Category(null),
                        collapseKey = "0",
                        sorting = manual,
                        entries = listOf(entry("Dungeon Meshi")),
                    ),
                ),
        )

    @Test
    fun `dragging an entry onto another saves the new category order`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = loaded, onEvent = events::add, onEntryClick = opened::add)
        drag(from = "Blue Period", to = "Dandadan")

        assertEquals(
            listOf(
                LibraryEvent.CategoryRearranged(
                    categoryId = 4L,
                    keys = listOf("Frieren", "Dandadan", "Blue Period", "Sakamoto Days").map(::key),
                ),
            ),
            events,
        )
        assertEquals(emptyList<WorkKey>(), opened)
    }

    @Test
    fun `dragging works in the list layout too`() {
        val events = mutableListOf<LibraryEvent>()
        val list = loaded.copy(display = loaded.display.copy(layout = LibraryLayout.LIST))

        show(state = list, onEvent = events::add)
        drag(from = "Sakamoto Days", to = "Frieren")

        assertEquals(
            listOf(
                LibraryEvent.CategoryRearranged(
                    categoryId = 4L,
                    keys = listOf("Blue Period", "Sakamoto Days", "Frieren", "Dandadan").map(::key),
                ),
            ),
            events,
        )
    }

    @Test
    fun `a long press without moving picks the entry and saves no order`() {
        val events = mutableListOf<LibraryEvent>()
        val opened = mutableListOf<WorkKey>()

        show(state = loaded, onEvent = events::add, onEntryClick = opened::add)
        drag(from = "Frieren", to = "Frieren")

        assertEquals(listOf<LibraryEvent>(LibraryEvent.EntrySelectionToggled(key("Frieren"))), events)
        assertEquals(emptyList<WorkKey>(), opened)
    }

    @Test
    @Config(qualifiers = "w452dp-h968dp-450dpi", fontScale = 0.85f)
    fun `an entry dragged out of the default category moves to the other one, as in J2K`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = loaded, onEvent = events::add)
        drag(from = "Dungeon Meshi", to = "Blue Period")

        val moved = events.single() as LibraryEvent.EntryMovedToCategory

        assertEquals(0L, moved.fromCategoryId)
        assertEquals(4L, moved.toCategoryId)
    }

    @Test
    fun `a category sorted by itself keeps its order`() {
        val events = mutableListOf<LibraryEvent>()
        val sorted = loaded.sections.map { section -> section.copy(sorting = LibrarySorting()) }

        show(state = loaded.copy(sections = sorted), onEvent = events::add)
        drag(from = "Blue Period", to = "Dandadan")

        // The press picks the entry and drags nothing.
        assertEquals(listOf<LibraryEvent>(LibraryEvent.EntrySelectionToggled(key("Blue Period"))), events)
    }

    @Test
    fun `a filtered library keeps its order`() {
        val events = mutableListOf<LibraryEvent>()

        show(state = loaded.copy(filter = LibraryFilter(unread = UnreadFilter.INCLUDE)), onEvent = events::add)
        drag(from = "Blue Period", to = "Dandadan")

        // The press picks the entry and drags nothing.
        assertEquals(listOf<LibraryEvent>(LibraryEvent.EntrySelectionToggled(key("Blue Period"))), events)
    }

    @Test
    @Config(qualifiers = "w452dp-h1000dp-450dpi", fontScale = 0.85f)
    fun `dragging an entry into another category moves it there and undo puts it back`() {
        val events = mutableListOf<LibraryEvent>()
        val planned = LibraryCategory(id = 5L, name = "Planned")
        val twoCategories =
            loaded.copy(
                sections =
                    loaded.sections.take(1) +
                        LibrarySection(
                            key = LibraryGroupKey.Category(planned),
                            title = planned.name,
                            collapseKey = "5",
                            sorting = manual,
                            entries = listOf(entry("Dungeon Meshi"), entry("Kaiju No. 8")),
                        ),
                categories =
                    listOf(
                        LibraryCategoryTab(id = 4L, name = "Reading", order = 0),
                        LibraryCategoryTab(id = 5L, name = "Planned", order = 1),
                    ),
            )
        val moved =
            LibraryEvent.EntryMovedToCategory(
                key = key("Blue Period"),
                fromCategoryId = 4L,
                toCategoryId = 5L,
                keys = listOf("Blue Period", "Dungeon Meshi", "Kaiju No. 8").map(::key),
                fromKeys = titles.map(::key),
            )

        show(state = twoCategories, onEvent = events::add)
        drag(from = "Blue Period", to = "Dungeon Meshi")

        assertEquals(listOf<LibraryEvent>(moved), events)

        composeRule.onNodeWithText("Moved to Planned").assertExists()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(moved, moved.undone()), events)
    }

    @Test
    fun libraryDragging() {
        // The press ripple fades on its own clock, so the picture leaves it out to stay stable.
        show(state = loaded, isRippleShown = false)
        drag(from = "Blue Period", to = "Dandadan", isReleased = false)
        composeRule.onRoot().captureRoboImage()
    }

    private fun drag(
        from: String,
        to: String,
        isReleased: Boolean = true,
    ) {
        val bounds = composeRule.onNodeWithTag(LIBRARY_GRID_TAG).fetchSemanticsNode().boundsInRoot
        val grid = bounds.topLeft
        val start = center(from) - grid
        val end = center(to) - grid

        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { down(start) }
        composeRule.mainClock.advanceTimeBy(LONG_PRESS_MILLIS)

        for (step in 1..DRAG_STEPS) {
            val fraction = step.toFloat() / DRAG_STEPS

            composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { moveTo(start + (end - start) * fraction) }
            composeRule.waitForIdle()
        }

        if (isReleased) composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { up() }

        composeRule.waitForIdle()
    }

    private fun center(title: String): Offset =
        composeRule
            .onNodeWithContentDescription(title, substring = true)
            .fetchSemanticsNode()
            .boundsInRoot
            .center

    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: LibraryUiState,
        onEvent: (LibraryEvent) -> Unit = {},
        onEntryClick: (WorkKey) -> Unit = {},
        isRippleShown: Boolean = true,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = false, dynamicColor = false) {
                    val indication = if (isRippleShown) LocalIndication.current else NoRipple

                    CompositionLocalProvider(LocalIndication provides indication) {
                        LibraryContent(
                            state = state,
                            onEvent = onEvent,
                            onEntryClick = onEntryClick,
                            onImportClick = {},
                            onBrowseClick = {},
                        )
                    }
                }
            }
        }
    }

    private fun key(title: String): WorkKey = WorkKey(sourceId = 1L, path = "/$title")

    private fun entry(title: String): LibraryEntryItem =
        LibraryEntryItem(
            id = title.hashCode().toLong(),
            key = key(title),
            title = title,
            kind = MediaKind.MANGA,
            author = "Tsubasa Yamaguchi",
            coverUrl = "cover://$title",
            badge =
                LibraryBadge(
                    unread = LibraryUnreadBadge.Hidden,
                    download = LibraryDownloadBadge.Hidden,
                    languageTag = null,
                ),
        )

    private object NoRipple : IndicationNodeFactory {
        override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

        override fun equals(other: Any?): Boolean = other === this

        override fun hashCode(): Int = System.identityHashCode(this)
    }

    private companion object {
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
        const val LONG_PRESS_MILLIS = 1_000L
        const val DRAG_STEPS = 6
    }
}
