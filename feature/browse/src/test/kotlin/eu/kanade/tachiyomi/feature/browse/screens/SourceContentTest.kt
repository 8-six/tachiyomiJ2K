package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogRequest
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_ERROR_WEBVIEW_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_FILTER_APPLY_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_FILTER_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_LATEST_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_LAYOUT_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_PAGE_RETRY_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_POPULAR_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_REMOVE_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SAVED_SEARCHES_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SAVE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SELECTION_REMOVE_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SELECTION_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_SELECT_NEW_TAG
import eu.kanade.tachiyomi.feature.browse.components.sourceEntryTag
import eu.kanade.tachiyomi.feature.browse.components.sourceHistoryTag
import eu.kanade.tachiyomi.feature.browse.components.sourceLayoutTag
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.SourceFilterPath
import eu.kanade.tachiyomi.feature.browse.state.SourceLayout
import eu.kanade.tachiyomi.feature.browse.state.SourceSearchLists
import eu.kanade.tachiyomi.feature.browse.state.SourceSelection
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue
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
class SourceContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `results show their titles and a library work says so`() {
        show(LOADED)

        composeRule.onNodeWithContentDescription("Blue Period").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Frieren, in library")).assertIsDisplayed()
    }

    @Test
    fun `a tap opens a result and a long press picks it`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(sourceEntryTag("/Blue Period")).performClick()
        composeRule.onNodeWithTag(sourceEntryTag("/Blue Period")).performTouchInput { longClick() }

        assertEquals(
            listOf(SourceEvent.EntryClicked(ENTRIES[0].item), SourceEvent.EntryLongClicked(ENTRIES[0].item)),
            events.filterIsInstance<SourceEvent.Entries>(),
        )
    }

    @Test
    fun `the floating buttons switch to Latest and open the filters`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_LATEST_TAG).performClick()
        composeRule.onNodeWithTag(SOURCE_FILTER_TAG).performClick()

        assertEquals(listOf(SourceEvent.LatestSelected, SourceEvent.FilterSheetOpened), events)
    }

    @Test
    fun `the keyboard's search key runs the search`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performTextInput("blue")
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performImeAction()

        assertTrue(SourceEvent.SearchTextChanged("blue") in events)
        assertEquals(SourceEvent.SearchSubmitted, events.last())
    }

    @Test
    fun `the clear button empties the field and leaves the page`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED.copy(query = "Drama", searchText = "Drama"), onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Clear search").performClick()

        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).assert(hasText(""))
        assertTrue(SourceEvent.SearchTextChanged("") in events)
        composeRule.onNodeWithText("MangaDex").assertExists()
    }

    @Test
    fun `the search stays unfocused until it is tapped, and then offers the history`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED, onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).assertIsNotFocused()
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.SearchFocused), events)
    }

    @Test
    fun `a search run from the history replaces the text of the field`() {
        var state by mutableStateOf(LOADED)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SourceContent(state = state, onEvent = {}, onBack = {}, onSettingsClick = {})
            }
        }

        composeRule.runOnIdle { state = LOADED.copy(query = "blue", searchText = "blue", searchTextSets = 1) }

        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).assert(hasText("blue"))
    }

    @Test
    fun `the history runs a saved search`() {
        val events = mutableListOf<SourceEvent>()

        show(HISTORY, onEvent = { events += it })
        composeRule.onNodeWithText("Saved searches").assertIsDisplayed()
        composeRule.onNodeWithTag(sourceHistoryTag(SAVED)).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.HistoryEntryClicked(SAVED)), events)
    }

    @Test
    fun `a filter row changes its filter and Filter applies the sheet`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED.copy(draftFilters = FILTERS), onEvent = { events += it })
        composeRule.onNodeWithText("Completed").performClick()
        composeRule.onNodeWithContentDescription("Action").performClick()
        composeRule.onNodeWithTag(SOURCE_FILTER_APPLY_TAG).performClick()

        assertEquals(
            listOf(
                SourceEvent.FilterChanged(SourceFilterPath(index = 1), SourceFilter.CheckBox("Completed", true)),
                SourceEvent
                    .FilterChanged(SourceFilterPath(index = 2), SourceFilter.TriState("Action", TriStateValue.INCLUDE)),
                SourceEvent.FiltersApplied,
            ),
            events,
        )
    }

    @Test
    fun `a failed first page offers retry`() {
        val events = mutableListOf<SourceEvent>()

        show(ERROR, onEvent = { events += it })
        composeRule.onNodeWithText("This source could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.RetryRequested), events)
    }

    @Test
    fun `a cloudflare failure explains it and opens the webview`() {
        val events = mutableListOf<SourceEvent>()

        show(WEB_ERROR, onEvent = { events += it })
        composeRule
            .onNodeWithText("The site asks for a Cloudflare check. Open it in WebView to pass it.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_ERROR_WEBVIEW_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.WebViewOpened), events)
    }

    @Test
    fun `a page without a connection says so instead of the address that failed`() {
        val load =
            CatalogLoad.Failed(
                page = 1,
                message = "Failed to connect to example.org/203.0.113.7:443",
                webIssue = CatalogWebIssue.NETWORK,
            )

        show(ERROR.copy(catalog = CatalogState(request = REQUEST, load = load)))

        composeRule
            .onNodeWithText("Could not connect to the site. Check the internet connection and try again.")
            .assertIsDisplayed()
    }

    @Test
    @OptIn(ExperimentalTestApi::class)
    fun `a search sent by a real keyboard does not move the focus to the back button`() {
        val state = LOADED
        var inputMode: InputModeManager? = null

        composeRule.setContent {
            inputMode = LocalInputModeManager.current
            TachiTheme(dynamicColor = false) {
                SourceContent(state = state, onEvent = {}, onBack = {}, onSettingsClick = {})
            }
        }

        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performClick()
        composeRule.runOnIdle { assertTrue(checkNotNull(inputMode).requestInputMode(InputMode.Keyboard)) }
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performTextInput("blue")
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).performKeyInput { pressKey(Key.Enter) }

        composeRule.onNodeWithContentDescription("Back").assertIsNotFocused()
    }

    @Test
    fun `any failure of a web source offers the webview as j2k does`() {
        val events = mutableListOf<SourceEvent>()

        show(ERROR.copy(webUrl = "https://mangadex.example"), onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_ERROR_WEBVIEW_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.WebViewOpened), events)
    }

    @Test
    fun `a failure of a source without a site offers only retry`() {
        show(ERROR)

        composeRule.onNodeWithTag(SOURCE_ERROR_WEBVIEW_TAG).assertDoesNotExist()
    }

    @Test
    fun `the top bar opens an http source's site in the webview`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED.copy(webUrl = "https://mangadex.example"), onEvent = { events += it })
        composeRule.onNodeWithContentDescription("Open in WebView").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.WebViewOpened), events)
    }

    @Test
    fun `a later page that failed shows a retry row under the results`() {
        val events = mutableListOf<SourceEvent>()
        val failed = LOADED.copy(catalog = LOADED.catalog?.copy(load = CatalogLoad.Failed(page = 2, message = "")))

        show(failed.copy(display = SourceDisplay(layout = SourceLayout.LIST)), onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_PAGE_RETRY_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.RetryRequested), events)
    }

    @Test
    fun `an empty source says there are no results and actions have descriptions`() {
        show(EMPTY)

        composeRule.onNodeWithText("No results found").assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()
    }

    @Test
    fun `the overflow menu leads to the saved searches only when there are any`() {
        val events = mutableListOf<SourceEvent>()

        show(HISTORY.copy(isHistoryOpen = false), onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(SOURCE_SAVED_SEARCHES_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.SavedSearchesOpened), events)
    }

    @Test
    fun `the overflow menu has nothing to save or to run on the source's own list`() {
        show(LOADED)
        composeRule.onNodeWithTag(SOURCE_MORE_TAG).performClick()

        composeRule.onNodeWithText("Format").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_SAVE_SEARCH_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(SOURCE_SAVED_SEARCHES_TAG).assertDoesNotExist()
    }

    @Test
    fun `a search that runs can be saved from the overflow menu`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED.copy(query = "Drama", searchText = "Drama"), onEvent = { events += it })
        composeRule.onNodeWithTag(SOURCE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(SOURCE_SAVE_SEARCH_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.SaveSearchOpened), events)
    }

    @Test
    fun `the menu picks a layout for the source and goes back to the library's`() {
        val events = mutableListOf<SourceEvent>()

        show(LOADED.copy(display = SourceDisplay(ownLayout = SourceLayout.COMPACT)), onEvent = { events += it })

        listOf(SourceLayout.LIST, null).forEach { layout ->
            composeRule.onNodeWithTag(SOURCE_MORE_TAG).performClick()
            composeRule.onNodeWithTag(SOURCE_LAYOUT_TAG).performClick()
            composeRule.onNodeWithTag(sourceLayoutTag(SourceLayout.COMPACT)).assertIsSelected()
            composeRule.onNodeWithTag(sourceLayoutTag(layout)).performClick()
        }

        assertEquals(
            listOf<SourceEvent>(SourceEvent.LayoutPicked(SourceLayout.LIST), SourceEvent.LayoutPicked(null)),
            events,
        )
    }

    @Test
    fun `a source with one list and no filters shows neither the switch nor the filter button`() {
        show(LOADED.copy(hasLatest = false, defaultFilters = emptyList(), appliedFilters = emptyList()))

        composeRule.onNodeWithTag(SOURCE_POPULAR_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(SOURCE_FILTER_TAG).assertDoesNotExist()
    }

    @Test
    fun `a search marks neither of the source's own lists`() {
        show(LOADED.copy(query = "Drama", searchText = "Drama"))

        composeRule.onNodeWithTag(SOURCE_POPULAR_TAG).assertIsNotSelected()
        composeRule.onNodeWithTag(SOURCE_LATEST_TAG).assertIsNotSelected()
    }

    @Test
    fun `an opening source shows its loader from the first frame`() {
        composeRule.mainClock.autoAdvance = false

        show(SourceUiState(title = "Source"))

        composeRule.onNodeWithContentDescription("Loading").assertExists()
    }

    @Test
    fun `picks are marked and counted in the search's place, and the lists' buttons make room for the actions`() {
        val events = mutableListOf<SourceEvent>()

        show(SELECTED, onEvent = { events += it })

        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithTag(sourceEntryTag("/Blue Period")).assertIsSelected()
        composeRule.onNodeWithTag(sourceEntryTag("/Dandadan")).assertIsNotSelected()
        composeRule.onNodeWithTag(SOURCE_SEARCH_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(SOURCE_LATEST_TAG).assertDoesNotExist()

        composeRule.onNodeWithContentDescription("Add to library").performClick()
        composeRule.onNodeWithContentDescription("Move to categories").performClick()
        composeRule.onNodeWithText("Share").performClick()

        assertEquals(
            listOf<SourceEvent>(
                SourceEvent.SelectionAdded,
                SourceEvent.SelectionCategoriesOpened,
                SourceEvent.SelectionShared,
            ),
            events,
        )
    }

    @Test
    fun `picks that are all in the library trade the first action for the removal`() {
        val events = mutableListOf<SourceEvent>()

        show(
            LOADED.copy(selection = SourceSelection(keys = setOf(ENTRIES[1].item.key)), hasWorkUrls = false),
            onEvent = { events += it },
        )
        composeRule.onNodeWithText("Share").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Remove from library").performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.SelectionRemovalAsked), events)
    }

    @Test
    fun `the selection's menu picks the new results and removes the library ones of a mixed selection`() {
        val events = mutableListOf<SourceEvent>()

        show(SELECTED, onEvent = { events += it })

        listOf(SOURCE_SELECT_NEW_TAG, SOURCE_SELECTION_REMOVE_TAG).forEach { action ->
            composeRule
                .onNode(hasContentDescription("More options") and hasAnyAncestor(hasTestTag(SOURCE_SELECTION_TAG)))
                .performClick()
            composeRule.onNodeWithTag(action).performClick()
        }

        assertEquals(listOf<SourceEvent>(SourceEvent.NewSelected, SourceEvent.SelectionRemovalAsked), events)
    }

    @Test
    fun `removing several works asks once for all of them`() {
        val events = mutableListOf<SourceEvent>()

        show(SELECTED.copy(removal = ENTRIES.take(2).map { entry -> entry.item }), onEvent = { events += it })
        composeRule.onNodeWithText("Remove 2 series?").assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_REMOVE_CONFIRM_TAG).performClick()

        assertEquals(listOf<SourceEvent>(SourceEvent.RemovalConfirmed), events)
    }

    private fun show(
        state: SourceUiState,
        onEvent: (SourceEvent) -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SourceContent(state = state, onEvent = onEvent, onBack = {}, onSettingsClick = {})
            }
        }
    }

    companion object {
        private val REQUEST = CatalogRequest(sourceId = 7L, kind = MediaKind.MANGA)

        val ENTRIES =
            listOf("Blue Period", "Frieren", "Dandadan", "Kaiju No. 8", "Sakamoto Days", "Witch Hat Atelier")
                .mapIndexed { index, title ->
                    CatalogEntry(
                        item =
                            CatalogItem(
                                key = WorkKey(sourceId = 7L, path = "/$title"),
                                title = title,
                                kind = MediaKind.MANGA,
                                author = "Author $index",
                            ),
                        isInLibrary = index == 1,
                    )
                }

        val FILTERS =
            listOf(
                SourceFilter.Header(name = "Status"),
                SourceFilter.CheckBox(name = "Completed"),
                SourceFilter.TriState(name = "Action"),
                SourceFilter.Select(name = "Type", options = listOf("Manga", "Manhwa")),
                SourceFilter.Sort(name = "Sort", options = listOf("Popular", "Latest")),
                SourceFilter.Group(name = "Genres", children = listOf(SourceFilter.TriState(name = "Drama"))),
            )

        val LOADED =
            SourceUiState(
                title = "MangaDex",
                isOpening = false,
                hasLatest = true,
                isConfigurable = true,
                defaultFilters = FILTERS,
                appliedFilters = FILTERS,
                // The last page, so the short list asks for no more.
                catalog = CatalogState(request = REQUEST, entries = ENTRIES, loadedPage = 1, hasMore = false),
            )

        /** One new result and one of the library. */
        val SELECTED =
            LOADED.copy(
                selection = SourceSelection(keys = ENTRIES.take(2).mapTo(mutableSetOf()) { entry -> entry.item.key }),
                hasWorkUrls = true,
            )

        val EMPTY =
            LOADED.copy(catalog = CatalogState(request = REQUEST, loadedPage = 1, hasMore = false))

        val ERROR =
            LOADED.copy(
                catalog = CatalogState(request = REQUEST, load = CatalogLoad.Failed(page = 1, message = "HTTP 503")),
            )

        val WEB_ERROR =
            ERROR.copy(
                webUrl = "https://mangadex.example",
                catalog =
                    CatalogState(
                        request = REQUEST,
                        load = CatalogLoad.Failed(page = 1, message = "", webIssue = CatalogWebIssue.CLOUDFLARE),
                    ),
            )

        val SAVED = SearchHistoryEntry(id = 2L, query = "blue", sourceId = 7L, name = "Blue ones")

        val HISTORY =
            LOADED.copy(
                isHistoryOpen = true,
                history =
                    SourceSearchLists(
                        saved = listOf(SAVED),
                        recent = listOf(SearchHistoryEntry(id = 1L, query = "frieren", sourceId = 7L)),
                    ),
            )
    }
}
