package eu.kanade.tachiyomi.feature.library.screens

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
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
import eu.kanade.tachiyomi.core.ui.cover.CoverOrigins
import eu.kanade.tachiyomi.core.ui.cover.LocalSharedCoverSelection
import eu.kanade.tachiyomi.core.ui.cover.SharedCoverSelection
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
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_DISPLAY_SHEET_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_DRAWER_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_FILTER_TIP_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_GROUPING_SHEET_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SEARCH_BUILDER_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SEARCH_HISTORY_TAG
import eu.kanade.tachiyomi.feature.library.components.LIBRARY_SORT_SHEET_TAG
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibraryLoadError
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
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
    fun `a work in two sections has a cover of its own in each`() {
        val covers = SharedCoverSelection()
        val twice = entry(title = "Blue Period", unread = 12)
        val sections =
            listOf("Action", "Drama").map { name ->
                LibrarySection(key = LibraryGroupKey.Tag(name), entries = listOf(twice))
            }

        show(loaded.copy(sections = sections), covers = covers)

        val origins =
            (0..1).map { index ->
                composeRule
                    .onAllNodesWithContentDescription("Blue Period, Tsubasa Yamaguchi, 12 unread")[index]
                    .performTouchInput {
                        down(center)
                        up()
                    }

                composeRule.waitForIdle()
                covers.originOf(work = twice.key, fallback = "none")
            }

        assertEquals(2, origins.toSet().size)
        assertTrue("$origins", origins.all { origin -> origin.startsWith(CoverOrigins.LIBRARY) })
    }

    @Test
    fun `tapping a category header folds it`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNode(hasText("Reading") and isHeading()).performClick()

        assertEquals(listOf(LibraryEvent.CategoryCollapsedToggled(4L)), events)
    }

    @Test
    fun `long pressing a category header manages that category`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNode(hasText("Reading") and isHeading()).performTouchInput { longClick() }

        assertEquals(listOf<LibraryEvent>(LibraryEvent.EditCategoryClicked(4L)), events)
    }

    @Test
    fun `a folded section hides its entries`() {
        show(loaded.copy(sections = listOf(loaded.sections.first().copy(isCollapsed = true))))

        composeRule.onNode(isHeading()).assertExists()
        composeRule.onNodeWithContentDescription("Blue Period, Tsubasa Yamaguchi, 12 unread").assertDoesNotExist()
    }

    @Test
    fun `empty library offers browse`() {
        var browseClicks = 0

        show(LibraryUiState(isLoading = false), onBrowseClick = { browseClicks++ })

        composeRule
            .onNodeWithText("Your library is empty. Add series from Browse.")
            .assertExists()
        composeRule.onNodeWithText("Browse").performClick()

        assertEquals(1, browseClicks)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `empty library reads in brazilian portuguese`() {
        show(LibraryUiState(isLoading = false))

        composeRule
            .onNodeWithText("Sua biblioteca está vazia. Adicione séries pela aba Navegar.")
            .assertExists()
        composeRule.onNodeWithText("Navegar").assertExists()
    }

    @Test
    fun `search without matches does not blame filters that are off`() {
        val events = mutableListOf<LibraryEvent>()

        show(LibraryUiState(isLoading = false, searchQuery = "zzz"), onEvent = { events += it })
        composeRule.onNodeWithText("No matches found for your current filters").assertDoesNotExist()
        composeRule.onNodeWithText("No series match your search").assertExists()
        composeRule.onNodeWithText("Clear search").performClick()

        composeRule.waitForIdle()

        assertTrue(events.containsAll(listOf(LibraryEvent.SearchCleared, LibraryEvent.FilterReset)))
        composeRule.onNodeWithText("zzz").assertDoesNotExist()
    }

    @Test
    fun `search without matches offers the search across all sources`() {
        val queries = mutableListOf<String>()

        show(LibraryUiState(isLoading = false, searchQuery = "zzz"), onGlobalSearch = { queries += it })
        composeRule.onNodeWithText("Search all sources for “zzz”").performClick()

        assertEquals(listOf("zzz"), queries)
    }

    @Test
    fun `the search across all sources follows the typing without waiting for the results`() {
        // Nothing answers the events here, so the state never learns what was typed.
        show(loaded, onGlobalSearch = {})
        composeRule.onNodeWithText("Search title, tags, source").performTextInput("blue")

        composeRule.onNodeWithText("Search all sources for “blue”").assertExists()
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
        composeRule.onNodeWithTag(LIBRARY_SEARCH_HISTORY_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Search title, tags, source").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_SEARCH_HISTORY_TAG).assertExists()
        composeRule.onNodeWithText("Clear history").performClick()
        composeRule.onNodeWithText("frieren").performClick()
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.SearchHistoryCleared in events)
        assertTrue(LibraryEvent.SearchSubmitted("frieren") in events)
        composeRule.onNodeWithTag(LIBRARY_SEARCH_HISTORY_TAG).assertDoesNotExist()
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
        show(loaded.copy(display = loaded.display.copy(isCurrentCategoryShown = true)))

        composeRule.onNodeWithText("Search title, tags, source").assertExists()
        // The section's header, the line in the search card and J2K's card over the list.
        composeRule.onAllNodesWithText("Reading").assertCountEquals(3)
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
    fun `hopper menu jumps to a section`() {
        val long =
            loaded.copy(
                sections =
                    loaded.sections.map { section ->
                        section
                            .copy(
                                entries =
                                    (1..12).map { index ->
                                        entry(title = "${section.title ?: "Default"} $index", unread = 0)
                                    },
                            )
                    },
            )

        show(long)

        composeRule.onNodeWithContentDescription("Previous category").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Categories").performClick()
        composeRule.onAllNodesWithText("Default").onLast().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Previous category").assertIsEnabled()
    }

    @Test
    fun `a library with one section has no hopper`() {
        show(loaded.copy(sections = loaded.sections.take(1)))

        composeRule.onNodeWithContentDescription("Categories").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi") // The drawer's steps are measured on this height.
    fun `the filter button opens the filter drawer`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Filter").performClick()
        // The button steps the drawer: the chips first, then the actions.
        composeRule.onAllNodesWithContentDescription("Filter").onFirst().performClick()
        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertExists()
        composeRule.onNodeWithText("Collapse all categories").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Unread").assertIsDisplayed().performClick()

        assertTrue(LibraryEvent.FilterChanged(LibraryFilter(unread = UnreadFilter.INCLUDE)) in events)
        assertTrue(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = true) in events)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun `the category selector stays above the drawer as it opens further`() {
        show(loaded)
        composeRule.onNodeWithContentDescription("Filter").performClick()
        assertSelectorAboveDrawer()

        composeRule.onAllNodesWithContentDescription("Filter").onFirst().performClick()
        assertSelectorAboveDrawer()
    }

    private fun assertSelectorAboveDrawer() {
        composeRule.waitForIdle()

        val selector = composeRule.onNodeWithContentDescription("Categories").fetchSemanticsNode().boundsInRoot
        val drawer = composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).fetchSemanticsNode().boundsInRoot

        assertTrue("$selector over $drawer", selector.bottom <= drawer.top)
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
    fun `tapping the current page icon steps the filter drawer`() {
        val reselects = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        show(loaded, reselectEvents = reselects)
        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertDoesNotExist()

        reselects.tryEmit(Unit)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertExists()
        composeRule.onNodeWithText("Display options").assertDoesNotExist()

        reselects.tryEmit(Unit)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Display options").assertExists()

        reselects.tryEmit(Unit)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertDoesNotExist()
    }

    @Test
    fun `the filter tip appears once the drawer closes and hide retires it`() {
        val events = mutableListOf<LibraryEvent>()
        val reselects = MutableSharedFlow<Unit>(extraBufferCapacity = 3)

        show(loaded, onEvent = { events += it }, reselectEvents = reselects)
        repeat(3) {
            reselects.tryEmit(Unit)
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag(LIBRARY_FILTER_TIP_TAG).assertExists()
        composeRule.onNodeWithText("Hide").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<LibraryEvent>(LibraryEvent.FilterTutorialDismissed), events)
        composeRule.onNodeWithTag(LIBRARY_FILTER_TIP_TAG).assertDoesNotExist()
    }

    @Test
    fun `the filter tip stays away after it was shown`() {
        val reselects = MutableSharedFlow<Unit>(extraBufferCapacity = 3)

        show(loaded.copy(isFilterTutorialShown = true), reselectEvents = reselects)
        repeat(3) {
            reselects.tryEmit(Unit)
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag(LIBRARY_FILTER_TIP_TAG).assertDoesNotExist()
    }

    @Test
    fun `group by swaps the filter drawer for the grouping sheet`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Filter").performClick()
        // The button steps the drawer: the chips first, then the actions.
        composeRule.onAllNodesWithContentDescription("Filter").onFirst().performClick()
        composeRule.onNodeWithText("Group library by…").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(LIBRARY_GROUPING_SHEET_TAG).assertExists()
        composeRule.onNodeWithText("Tag").performClick()
        composeRule.waitForIdle()

        assertTrue(LibraryEvent.GroupingChanged(LibraryGrouping.TAG) in events)
        composeRule.onNodeWithTag(LIBRARY_GROUPING_SHEET_TAG).assertDoesNotExist()
    }

    @Test
    fun `display options open as a bottom sheet and close the filter drawer`() {
        val events = mutableListOf<LibraryEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Filter").performClick()
        // The button steps the drawer: the chips first, then the actions.
        composeRule.onAllNodesWithContentDescription("Filter").onFirst().performClick()
        composeRule.onNodeWithText("Display options").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(LIBRARY_FILTER_DRAWER_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(LIBRARY_DISPLAY_SHEET_TAG).assertExists()
        composeRule.onNodeWithText("List").performClick()

        assertTrue(events.any { it is LibraryEvent.DisplaySettingsChanged && it.settings.layout == LibraryLayout.LIST })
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
        composeRule.onNodeWithTag(LIBRARY_SORT_SHEET_TAG).assertExists()
        composeRule.onNodeWithText("Date added").performClick()

        assertTrue(
            LibraryEvent.CategorySortChanged(categoryId = 4L, sorting = LibrarySorting(sort = LibrarySort.DATE_ADDED))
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
    fun `import is disabled while an import runs`() {
        show(LibraryUiState(isLoading = false, importStatus = LibraryImportStatus.Running))

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Import backup").assertIsNotEnabled()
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
                        LibraryDisplaySettings(
                            layout = LibraryLayout.COMPACT_GRID,
                            isCategoryItemCountShown = true,
                        ),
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
        covers: SharedCoverSelection? = null,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalSharedCoverSelection provides covers,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false, amoled = amoled, density = density) {
                    LibraryContent(
                        state = state,
                        onEvent = onEvent,
                        onEntryClick = onEntryClick,
                        onImportClick = {},
                        onBrowseClick = onBrowseClick,
                        reselectEvents = reselectEvents,
                        onGlobalSearch = onGlobalSearch,
                    )
                }
            }
        }
    }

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
