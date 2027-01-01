package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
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
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_CATEGORY_CHIPS_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_MENU_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_ROW_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GRID_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_PANEL_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SEARCH_BUILDER_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SEARCH_START_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SORT_MENU_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryTab
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibraryLoadError
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.reduce
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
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
class LibraryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading = LibraryCategory(id = 4L, name = "Reading")

    private val inFilterMenu = hasAnyAncestor(hasTestTag(LIBRARY_FILTER_MENU_TAG))

    private val loaded =
        LibraryUiState(
            isLoading = false,
            sections =
                listOf(
                    LibrarySection(
                        key = LibraryGroupKey.Category(reading),
                        title = reading.name,
                        collapseKey = "4",
                        entries =
                            listOf(
                                entry(title = "Blue Period", unread = 12, downloads = 3, cover = "cover://blue"),
                                entry(title = "Frieren", unread = 0, cover = "cover://frieren"),
                                entry(title = "A Will Eternal", unread = 1, kind = MediaKind.NOVEL),
                            ),
                    ),
                    LibrarySection(
                        key = LibraryGroupKey.Category(null),
                        collapseKey = "0",
                        entries = listOf(entry(title = "Dungeon Meshi", unread = 4, cover = "cover://meshi")),
                    ),
                ),
        )

    @Test
    fun `sections show their headers and entries open on click`() {
        val clicked = mutableListOf<WorkKey>()

        show(loaded, onEntryClick = { clicked += it })

        composeRule.onNode(hasText("Reading") and isHeading()).assertExists()
        composeRule.onNodeWithText("Default").assertExists()
        composeRule.onNodeWithContentDescription("Blue Period, Tsubasa Yamaguchi, 12 unread").performClick()

        assertEquals(listOf(WorkKey(sourceId = 1L, path = "/Blue Period")), clicked)
    }

    @Test
    fun `tapping a category header folds it`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNode(hasText("Reading") and isHeading()).performClick()

        assertEquals(listOf(LibraryEvent.CategoryCollapsedToggled(4L)), events)
    }

    @Test
    fun `a folded section shows its header alone`() {
        show(loaded.copy(sections = listOf(loaded.sections.first().copy(isCollapsed = true))))

        composeRule.onNode(isHeading()).assertExists()
        composeRule.onNodeWithContentDescription("Blue Period", substring = true).assertDoesNotExist()
    }

    @Test
    fun `empty library offers browse`() {
        var browseClicks = 0

        show(LibraryUiState(isLoading = false), onBrowseClick = { browseClicks++ })

        composeRule
            .onNodeWithText("Your library is empty")
            .assertExists()
        composeRule.onNodeWithText("Browse").performClick()

        assertEquals(1, browseClicks)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `empty library reads in brazilian portuguese`() {
        show(LibraryUiState(isLoading = false))

        composeRule
            .onNodeWithText("Sua biblioteca está vazia")
            .assertExists()
        composeRule.onNodeWithText("Explorar").assertExists()
    }

    @Test
    fun `search without matches offers the search in Browse`() {
        val queries = mutableListOf<String>()

        show(LibraryUiState(isLoading = false, searchQuery = "zzz"), onGlobalSearch = { queries += it })
        composeRule.onNodeWithText("Search “zzz” in Browse").performClick()

        assertEquals(listOf("zzz"), queries)
    }

    @Test
    fun `the search in Browse follows the typing without waiting for the results`() {
        // Nothing answers the events here, so the state never learns what was typed.
        show(loaded.copy(display = LibraryDisplaySettings(gridSize = 1f)), onGlobalSearch = {})
        composeRule.onNodeWithText("Search title, tags, source").performTextInput("blue")

        composeRule.onNodeWithText("Search “blue” in Browse").assertExists()
    }

    @Test
    fun `typing in the search card searches the library and the keyboard action saves it`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithText("Search title, tags, source").performTextInput("blue")
        composeRule.onNodeWithText("blue").performImeAction()
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.SearchQueryChanged("blue") in events)
        assertTrue(LibraryEvent.SearchSubmitted("blue") in events)
    }

    @Test
    fun `the search hint shows the library suggestion and a long press searches it`() {
        val events = mutableListOf<LibraryEvent>()
        val suggested =
            loaded.copy(searchSuggestion = "Drama", display = LibraryDisplaySettings(isShowingSearchSuggestions = true))

        show(suggested, onEvent = { events += it })
        composeRule.onNodeWithText("Search “Drama”").assertExists()
        composeRule.onNodeWithContentDescription("Search").performTouchInput { longClick() }
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.SearchSubmitted("Drama") in events)
    }

    @Test
    fun `the open search card offers this session's searches`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded.copy(searchHistory = listOf("blue", "frieren")), onEvent = { events += it })
        composeRule.onNodeWithTag(LIBRARY_SEARCH_START_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Search title, tags, source").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_SEARCH_START_TAG).assertExists()
        composeRule.onNodeWithText("Clear").performClick()
        composeRule.onNodeWithText("frieren").performClick()
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.SearchHistoryCleared in events)
        assertTrue(LibraryEvent.SearchSubmitted("frieren") in events)
        composeRule.onNodeWithTag(LIBRARY_SEARCH_START_TAG).assertDoesNotExist()
    }

    @Test
    fun librarySearchHistory() {
        show(loaded.copy(searchHistory = listOf("blue period", "isekai, -harem", "Frieren")))
        // A click without a touch: the ripple would be drawn at a random moment of the capture.
        composeRule.onNodeWithText("Search title, tags, source").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `search card shows the section on screen`() {
        show(loaded)

        composeRule.onNodeWithText("Search title, tags, source").assertExists()
        // The section's header and the line in the search card.
        composeRule.onAllNodesWithText("Reading").assertCountEquals(2)
    }

    @Test
    fun `the search builder types its term into the search`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Search filters").assertDoesNotExist()
        composeRule.onNode(hasSetTextAction()).performTextInput("slime")
        composeRule.onNodeWithContentDescription("Search filters").performClick()
        composeRule.onNode(hasText("Author") and hasAnyAncestor(hasTestTag(LIBRARY_SEARCH_BUILDER_TAG))).performClick()
        composeRule.waitForIdle()

        composeRule.onNode(hasSetTextAction()).assertTextContains("slime, author:\"\"")
        composeRule.onNodeWithTag(LIBRARY_SEARCH_BUILDER_TAG).assertDoesNotExist()
        assertEquals(LibraryEvent.SearchQueryChanged("slime, author:\"\""), events.last())
    }

    @Test
    fun `a backspace right after the builder drops the whole term`() {
        show(loaded)
        composeRule.onNode(hasSetTextAction()).performTextInput("slime")
        composeRule.onNodeWithContentDescription("Search filters").performClick()
        composeRule.onNode(hasText("Author") and hasAnyAncestor(hasTestTag(LIBRARY_SEARCH_BUILDER_TAG))).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Backspace) }

        composeRule.onNode(hasSetTextAction()).assertTextContains("slime")
    }

    @Test
    fun `long pressing an active filter button clears the filters`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded.copy(filter = LibraryFilter(unread = UnreadFilter.INCLUDE)), onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Filter").performTouchInput { longClick() }

        assertEquals(listOf<LibraryEvent>(LibraryEvent.FilterReset), events)
    }

    @Test
    fun `long pressing the filter button without a filter does nothing`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Filter").performTouchInput { longClick() }

        assertTrue(events.isEmpty())
    }

    @Test
    fun `a category header sorts that category and the default one sorts the library`() {
        val events = mutableListOf<LibraryEvent>()
        val sorted =
            loaded.copy(
                sections =
                    loaded.sections.mapIndexed { index, section ->
                        if (index == 0) section.copy(sorting = LibrarySorting(sort = LibrarySort.UNREAD)) else section
                    },
            )

        show(sorted, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Unread, Ascending").performClick()
        composeRule.onNodeWithTag(LIBRARY_SORT_MENU_TAG).assertExists()
        composeRule.onNodeWithText("More").performClick()
        composeRule.onNodeWithText("Date fetched").performClick()

        assertTrue(
            LibraryEvent.CategorySortChanged(categoryId = 4L, sorting = LibrarySorting(sort = LibrarySort.DATE_FETCHED))
                in events,
        )
    }

    @Test
    fun `load error retries`() {
        val events = mutableListOf<LibraryEvent>()

        show(LibraryUiState(isLoading = false, error = LibraryLoadError.LIBRARY), onEvent = { events += it })
        composeRule.onNodeWithText("Could not load the library").assertExists()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(LibraryEvent.RetryRequested), events)
    }

    @Test
    fun `import result can be dismissed`() {
        val events = mutableListOf<LibraryEvent>()

        show(
            loaded.copy(importStatus = LibraryImportStatus.Done(works = 2, chapters = 61, skipped = 0)),
            onEvent = { events += it },
        )
        composeRule.onNodeWithText("Restored 2 entries and 61 chapters. Skipped items: 0.").assertExists()
        composeRule.onNodeWithText("Dismiss").performClick()

        assertEquals(listOf(LibraryEvent.ImportStatusDismissed), events)
    }

    @Test
    fun `the filter button opens a row of chips, whose menus pick and clear`() {
        val events = mutableListOf<LibraryEvent>()
        var state by mutableStateOf(loaded)

        show({ state }, onEvent = { event ->
            events += event
            state = state.reduce(event).copy(sections = loaded.sections)
        })
        composeRule.onNodeWithTag(LIBRARY_FILTER_ROW_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Filter").performClick()

        composeRule.onNodeWithText("Reading status").performClick()
        composeRule.onNode(hasText("Unread") and inFilterMenu).performClick()
        // The chip has the name of what was picked.
        composeRule.onNode(hasText("Unread") and hasClickAction()).performClick()
        composeRule.onNode(hasText("In progress") and inFilterMenu).performClick()
        composeRule.onNode(hasText("In progress") and hasClickAction()).performClick()
        composeRule.onNode(hasText("Any") and inFilterMenu).performClick()
        composeRule.onNodeWithText("Downloads").performClick()
        composeRule.onNode(hasText("Downloaded") and inFilterMenu).performClick()
        composeRule.onNodeWithContentDescription("Clear filters").assertIsDisplayed().performClick()

        assertEquals(
            listOf(UnreadFilter.INCLUDE, UnreadFilter.UNREAD_AND_STARTED, UnreadFilter.IGNORE, UnreadFilter.IGNORE),
            events.filterIsInstance<LibraryEvent.FilterChanged>().map { event -> event.filter.unread },
        )
        assertEquals(LibraryEvent.FilterReset, events.last())
    }

    @Test
    fun `every group of another kind shows with one category at a time picked`() {
        val groups =
            listOf("Action", "Drama").map { tag ->
                LibrarySection(key = LibraryGroupKey.Tag(tag), entries = listOf(entry("$tag work", unread = 1)))
            }

        show(
            loaded.copy(
                sections = groups,
                grouping = LibraryGrouping.TAG,
                display =
                    LibraryDisplaySettings(isAllCategoriesShown = false, categoryJump = LibraryCategoryJump.NONE),
            ),
        )

        composeRule.onNode(hasText("Action") and isHeading()).assertExists()
        composeRule.onNode(hasText("Drama") and isHeading()).assertExists()
    }

    @Test
    fun `an ungrouped library keeps the header with its sort`() {
        show(
            loaded.copy(
                sections = listOf(LibrarySection(key = LibraryGroupKey.All, entries = loaded.sections[0].entries)),
                grouping = LibraryGrouping.UNGROUPED,
            ),
        )

        composeRule.onNodeWithContentDescription("Title, Ascending").performClick()
        composeRule.onNodeWithTag(LIBRARY_SORT_MENU_TAG).assertExists()
    }

    @Test
    fun `the update of a group shows its name`() {
        val entries = listOf(entry("Work", unread = 1))

        show(
            loaded.copy(
                sections = listOf(LibrarySection(key = LibraryGroupKey.Tag("Action"), entries = entries)),
                grouping = LibraryGrouping.TAG,
                runningUpdate = LibraryUpdateRequest(keys = entries.mapTo(mutableSetOf()) { it.key }),
            ),
        )

        composeRule.onNodeWithText("Updating Action").assertExists()
    }

    @Test
    fun `tapping the tab again opens the panel, which changes the layout`() {
        val events = mutableListOf<LibraryEvent>()
        val reselects = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        show(loaded, onEvent = { events += it }, reselectEvents = reselects)
        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).assertDoesNotExist()
        reselects.tryEmit(Unit)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_PANEL_TAG).assertExists()
        composeRule.onNodeWithText("Row").performClick()

        assertTrue(events.any { it is LibraryEvent.DisplaySettingsChanged && it.settings.layout == LibraryLayout.ROW })
    }

    @Test
    fun `a row of chips and a button go to another category when the panel asks for them`() {
        val long =
            loaded.copy(
                display = loaded.display.copy(categoryJump = LibraryCategoryJump.ROW),
                sections =
                    loaded.sections.map { section ->
                        section.copy(
                            entries =
                                (1..12).map { index ->
                                    entry("${section.title ?: "Default"} $index", unread = 0)
                                },
                        )
                    },
            )
        var state by mutableStateOf(long)

        show({ state })
        composeRule.onNodeWithTag(LIBRARY_CATEGORY_CHIPS_TAG).assertExists()
        composeRule
            .onNode(hasText("Default") and hasAnyAncestor(hasTestTag(LIBRARY_CATEGORY_CHIPS_TAG)))
            .performClick()
            .assertIsSelected()

        state = long.copy(display = long.display.copy(categoryJump = LibraryCategoryJump.BUTTON))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_CATEGORY_CHIPS_TAG).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Categories").assertExists()

        state = loaded
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Categories").assertDoesNotExist()
    }

    @Test
    fun `a list at its top stays there when a category comes back over it`() {
        val reading = loaded.sections.first()
        val others = loaded.sections.drop(1).map { section -> section.copy(entries = titled("Default")) }
        var state by mutableStateOf(loaded.copy(sections = others))

        show({ state })
        state = loaded.copy(sections = listOf(reading) + others)
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Reading") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun `a list of other sections starts at its top`() {
        val sections = loaded.sections.map { section -> section.copy(entries = titled(section.title ?: "D")) }
        val works = LibrarySection(key = LibraryGroupKey.Kind(MediaKind.MANGA), entries = titled("Work"))
        var state by mutableStateOf(loaded.copy(sections = sections))

        show({ state })
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performScrollToIndex(14)
        state = loaded.copy(sections = listOf(works), grouping = LibraryGrouping.MEDIA_KIND)
        composeRule.waitForIdle()

        composeRule.onAllNodesWithContentDescription("Work 1", substring = true).onFirst().assertIsDisplayed()
    }

    @Test
    fun `a swipe goes on to the page after the library`() {
        var swipes = 0

        show(loaded, onSwipeToNext = { swipes++ })
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeRight() }
        composeRule.onNodeWithTag(LIBRARY_GRID_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(1, swipes)
    }

    @Test
    fun `the update shows its category over the bar and stops there`() {
        val events = mutableListOf<LibraryEvent>()

        show(
            loaded.copy(
                categories = listOf(LibraryCategoryTab(id = 4L, name = "Reading", order = 0)),
                runningUpdate = LibraryUpdateRequest(categoryIds = setOf(4L)),
            ),
            onEvent = { events += it },
        )
        composeRule.onNodeWithText("Updating Reading").assertExists()
        composeRule.onNodeWithText("Stop").performClick()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.UpdateStopped), events)
    }

    @Test
    fun libraryEmpty() {
        show(LibraryUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryNoResults() {
        show(LibraryUiState(isLoading = false, searchQuery = "zzz"), onGlobalSearch = {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryUpdating() {
        show(loaded.copy(runningUpdate = LibraryUpdateRequest()))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryRow() {
        val sections = loaded.sections.map { section -> section.copy(entries = section.entries + manyEntries(section)) }

        show(loaded.copy(sections = sections, display = LibraryDisplaySettings(layout = LibraryLayout.ROW)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryFolded() {
        val folded = loaded.sections.map { section -> section.copy(isCollapsed = section.collapseKey == "4") }

        show(loaded.copy(sections = folded))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryFilterRow() {
        show(
            loaded.copy(
                filter = LibraryFilter(unread = UnreadFilter.INCLUDE),
                display = LibraryDisplaySettings(categoryJump = LibraryCategoryJump.ROW),
            ),
        )
        composeRule.onNodeWithContentDescription("Filter").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun libraryGroupedByTag() {
        val works = loaded.sections.flatMap { section -> section.entries }
        val groups =
            listOf("Ação" to works.take(2), "Drama" to works.drop(2), null to works.take(1)).map { (tag, entries) ->
                LibrarySection(key = LibraryGroupKey.Tag(tag), entries = entries, collapseKey = "tag-${tag.orEmpty()}")
            }

        show(loaded.copy(sections = groups, grouping = LibraryGrouping.TAG))
        composeRule.onNodeWithContentDescription("Filtrar").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryUngrouped() {
        val all = LibrarySection(key = LibraryGroupKey.All, entries = loaded.sections.flatMap { it.entries })

        show(loaded.copy(sections = listOf(all), grouping = LibraryGrouping.UNGROUPED))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryCategoryChips() {
        show(loaded.copy(display = LibraryDisplaySettings(categoryJump = LibraryCategoryJump.ROW)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryCategoryButton() {
        show(loaded.copy(display = LibraryDisplaySettings(categoryJump = LibraryCategoryJump.BUTTON)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryCompactDensity() {
        show(loaded, density = ThemeDensity.COMPACT)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun librarySpaciousDensity() {
        show(loaded, density = ThemeDensity.SPACIOUS)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun libraryAmoled() {
        show(loaded, darkTheme = true, amoled = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun libraryFontScale13() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 2f)
    fun libraryFontScale20() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun libraryPortuguese() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryCompactGrid() {
        show(
            loaded
                .copy(
                    display =
                        LibraryDisplaySettings(layout = LibraryLayout.COMPACT_GRID),
                ),
        )
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryList() {
        show(loaded.copy(display = LibraryDisplaySettings(layout = LibraryLayout.LIST)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun libraryLoading() {
        show(LibraryUiState())
        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS + 1)
        composeRule.onRoot().captureRoboImage()
    }

    @Suppress("LongParameterList") // The state, two theme switches and the three callbacks the screen takes.
    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: LibraryUiState,
        darkTheme: Boolean = false,
        amoled: Boolean = false,
        onEvent: (LibraryEvent) -> Unit = {},
        onEntryClick: (WorkKey) -> Unit = {},
        onBrowseClick: () -> Unit = {},
        reselectEvents: Flow<Unit> = emptyFlow(),
        onGlobalSearch: ((String) -> Unit)? = null,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
        onSwipeToNext: () -> Unit = {},
    ) = show(
        state = { state },
        darkTheme = darkTheme,
        amoled = amoled,
        onEvent = onEvent,
        onEntryClick = onEntryClick,
        onBrowseClick = onBrowseClick,
        reselectEvents = reselectEvents,
        onGlobalSearch = onGlobalSearch,
        density = density,
        onSwipeToNext = onSwipeToNext,
    )

    @Suppress("LongParameterList") // The same, with a state that changes.
    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: () -> LibraryUiState,
        darkTheme: Boolean = false,
        amoled: Boolean = false,
        onEvent: (LibraryEvent) -> Unit = {},
        onEntryClick: (WorkKey) -> Unit = {},
        onBrowseClick: () -> Unit = {},
        reselectEvents: Flow<Unit> = emptyFlow(),
        onGlobalSearch: ((String) -> Unit)? = null,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
        onSwipeToNext: () -> Unit = {},
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false, amoled = amoled, density = density) {
                    LibraryContent(
                        state = state(),
                        onEvent = onEvent,
                        onEntryClick = onEntryClick,
                        onImportClick = {},
                        onBrowseClick = onBrowseClick,
                        reselectEvents = reselectEvents,
                        onGlobalSearch = onGlobalSearch,
                        onSwipeToNext = onSwipeToNext,
                    )
                }
            }
        }
    }

    private fun manyEntries(section: LibrarySection): List<LibraryEntryItem> =
        (1..4).map { index ->
            entry(title = "${section.collapseKey.orEmpty()} work $index", unread = index, cover = "cover://$index")
        }

    private fun titled(name: String) = (1..24).map { index -> entry("$name $index", unread = 0) }

    private fun entry(
        title: String,
        unread: Int,
        downloads: Int = 0,
        cover: String? = null,
        kind: MediaKind = MediaKind.MANGA,
    ): LibraryEntryItem =
        LibraryEntryItem(
            id = title.hashCode().toLong(),
            key = WorkKey(sourceId = 1L, path = "/$title"),
            title = title,
            kind = kind,
            author = "Tsubasa Yamaguchi",
            coverUrl = cover,
            unreadCount = unread,
            badge =
                LibraryBadge(
                    unread = if (unread > 0) LibraryUnreadBadge.Count(unread) else LibraryUnreadBadge.Hidden,
                    download =
                        if (downloads >
                            0
                        ) {
                            LibraryDownloadBadge.Count(downloads)
                        } else {
                            LibraryDownloadBadge.Hidden
                        },
                    languageTag = null,
                ),
        )

    private companion object {
        const val COVER_COLOR = 0xFF3F6FB5.toInt()
    }
}
