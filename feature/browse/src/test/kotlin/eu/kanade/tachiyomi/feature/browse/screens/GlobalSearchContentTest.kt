package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.components.GLOBAL_SEARCH_CATEGORY_TAG
import eu.kanade.tachiyomi.feature.browse.components.GLOBAL_SEARCH_FIELD_TAG
import eu.kanade.tachiyomi.feature.browse.components.GLOBAL_SEARCH_HAS_RESULTS_TAG
import eu.kanade.tachiyomi.feature.browse.components.GLOBAL_SEARCH_PINNED_TAG
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchPick
import eu.kanade.tachiyomi.feature.browse.components.globalSearchOpenTag
import eu.kanade.tachiyomi.feature.browse.components.globalSearchRetryTag
import eu.kanade.tachiyomi.feature.browse.components.globalSearchWebViewTag
import eu.kanade.tachiyomi.feature.browse.components.sourceEntryTag
import eu.kanade.tachiyomi.feature.browse.components.sourceHistoryTag
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRequest
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRow
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchUiState
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState
import eu.kanade.tachiyomi.feature.browse.state.SourceSearchLists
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
class GlobalSearchContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `each source shows its covers and a library work says so`() {
        show(RESULTS)

        composeRule.onNodeWithText("MangaDex").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Frieren, in library")).assertIsDisplayed()
        composeRule.onNodeWithText("ComicK").assertIsDisplayed()
    }

    @Test
    fun `a tap opens a cover and a long press adds or removes it`() {
        val events = mutableListOf<GlobalSearchEvent>()
        val item = MANGADEX_ENTRIES[1].item

        show(RESULTS, onEvent = { events += it })
        composeRule.onNodeWithTag(sourceEntryTag(item.key.path)).performClick()
        composeRule.onNodeWithTag(sourceEntryTag(item.key.path)).performTouchInput { longClick() }

        assertEquals(
            listOf(GlobalSearchEvent.EntryClicked(item), GlobalSearchEvent.EntryLongClicked(item)),
            events.filterIsInstance<GlobalSearchEvent.Entries>(),
        )
    }

    @Test
    fun `a search that picks says what is picked and what is merged already`() {
        show(RESULTS, pick = PICK)

        composeRule.onNodeWithTag(sourceEntryTag(MANGADEX_ENTRIES[1].item.key.path)).assertIsSelected()
        composeRule.onNodeWithTag(sourceEntryTag(MANGADEX_ENTRIES[2].item.key.path)).assertIsNotSelected()
        composeRule.onNodeWithText("Merged").assertExists()
        composeRule.onNodeWithText("Pick bar").assertIsDisplayed()
    }

    @Test
    fun `a source's title opens that source with the query`() {
        val events = mutableListOf<GlobalSearchEvent>()
        val opened = mutableListOf<Pair<BrowseSource, SearchHistoryEntry>>()

        show(RESULTS, onEvent = { events += it }, onSourceClick = { source, search -> opened += source to search })
        composeRule.onNodeWithTag(globalSearchOpenTag(COMICK.id)).performClick()

        assertEquals(listOf(GlobalSearchEvent.SourceOpened(COMICK.id)), events)
        assertEquals(listOf(COMICK to SearchHistoryEntry(id = 0L, query = "frieren")), opened)
    }

    @Test
    fun `a source that failed shows its error and retries`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(ERROR, onEvent = { events += it })
        composeRule.onNodeWithText("Search failed: HTTP 503").assertIsDisplayed()
        composeRule.onNodeWithTag(globalSearchRetryTag(COMICK.id)).performClick()

        assertEquals(listOf(GlobalSearchEvent.RetryRequested(COMICK.id)), events)
    }

    @Test
    fun `a failed source without a site offers no webview`() {
        show(ERROR)

        composeRule.onNodeWithTag(globalSearchWebViewTag(COMICK.id)).assertDoesNotExist()
    }

    @Test
    fun `a failed web source offers its site in the webview and says why`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(WEB_ERROR, onEvent = { events += it })
        composeRule
            .onNodeWithText("The site asks for a Cloudflare check. Open it in WebView to pass it.")
            .assertIsDisplayed()
        composeRule
            .onNodeWithTag(globalSearchWebViewTag(COMICK.id))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag(globalSearchRetryTag(COMICK.id)).performClick()

        assertEquals(
            listOf(GlobalSearchEvent.WebViewOpened(COMICK.id), GlobalSearchEvent.RetryRequested(COMICK.id)),
            events,
        )
    }

    @Test
    fun `an untyped failure of a web source still offers the webview`() {
        show(WEB_ERROR.copy(rows = ERROR.rows.map { row -> row.copy(webUrl = SITE) }))

        composeRule.onNodeWithText("Search failed: HTTP 503").assertIsDisplayed()
        composeRule.onNodeWithTag(globalSearchWebViewTag(COMICK.id)).assertIsDisplayed()
    }

    @Test
    fun `the chips toggle Pinned only and Has results`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(RESULTS, onEvent = { events += it })
        composeRule.onNodeWithTag(GLOBAL_SEARCH_PINNED_TAG).performClick()
        composeRule.onNodeWithTag(GLOBAL_SEARCH_HAS_RESULTS_TAG).performClick()

        assertEquals(
            listOf(GlobalSearchEvent.PinnedOnlyToggled, GlobalSearchEvent.OnlyWithResultsToggled),
            events,
        )
    }

    @Test
    fun `typing and the search key run a new search`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(NO_QUERY, onEvent = { events += it })
        composeRule.onNodeWithTag(GLOBAL_SEARCH_FIELD_TAG).performTextInput("dan")
        composeRule.onNodeWithTag(GLOBAL_SEARCH_FIELD_TAG).performImeAction()
        composeRule.waitForIdle()

        assertEquals(
            listOf(GlobalSearchEvent.SearchTextChanged("dan"), GlobalSearchEvent.SearchSubmitted),
            events,
        )
    }

    @Test
    fun `the history shows while the field is empty and a search runs again from it`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(HISTORY, onEvent = { events += it })
        composeRule.onNodeWithTag(sourceHistoryTag(HISTORY.history.recent.single())).performClick()

        assertEquals(listOf(GlobalSearchEvent.HistoryEntryClicked(HISTORY.history.recent.single())), events)
    }

    @Test
    fun `a search with no covers anywhere says so when only results show`() {
        show(EMPTY)

        composeRule.onNodeWithText("No results found").assertIsDisplayed()
    }

    @Test
    fun `the category chip opens the picker and replaces Pinned only`() {
        val events = mutableListOf<GlobalSearchEvent>()
        val category = SourceCategoryState(names = listOf("Fast"), active = "Fast")

        show(RESULTS.copy(category = category), onEvent = { events += it })
        composeRule.onNodeWithTag(GLOBAL_SEARCH_PINNED_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Fast").performClick()

        assertEquals(
            listOf<GlobalSearchEvent>(GlobalSearchEvent.Category(SourceCategoryEvent.PickerOpened)),
            events,
        )
    }

    @Test
    fun `an extension filter shows as a chip that clears it`() {
        val events = mutableListOf<GlobalSearchEvent>()

        show(RESULTS.copy(extensionName = "MangaDex"), onEvent = { events += it })
        composeRule.onNodeWithTag(GLOBAL_SEARCH_CATEGORY_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Only MangaDex").performClick()

        assertEquals(listOf<GlobalSearchEvent>(GlobalSearchEvent.ExtensionFilterCleared), events)
    }

    @Test
    fun `results arrive with the keyboard closed`() {
        var hides = 0
        val keyboard =
            object : SoftwareKeyboardController {
                override fun show() = Unit

                override fun hide() {
                    hides++
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                TachiTheme(dynamicColor = false) {
                    GlobalSearchContent(state = RESULTS, onEvent = {}, onBack = {}, onSourceClick = { _, _ -> })
                }
            }
        }

        composeRule.waitForIdle()

        assertEquals(1, hides)
    }

    private fun show(
        state: GlobalSearchUiState,
        onEvent: (GlobalSearchEvent) -> Unit = {},
        onSourceClick: (BrowseSource, SearchHistoryEntry) -> Unit = { _, _ -> },
        pick: GlobalSearchPick? = null,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                GlobalSearchContent(
                    state = state,
                    onEvent = onEvent,
                    onBack = {},
                    onSourceClick = onSourceClick,
                    pick = pick,
                )
            }
        }
    }

    companion object {
        val MANGADEX = BrowseSource(id = 1L, name = "MangaDex", language = "en")
        val COMICK = BrowseSource(id = 2L, name = "ComicK", language = "en")
        private val BATO = BrowseSource(id = 3L, name = "Bato", language = "pt-BR")

        val MANGADEX_ENTRIES = entries(sourceId = MANGADEX.id, "Frieren", "Frieren: Beyond Journey's End", "Sousou")
        private val COMICK_ENTRIES = entries(sourceId = COMICK.id, "Frieren (Official)", "Frieren Anthology")
        private val QUERY = GlobalSearchRequest(query = "frieren")

        val RESULTS =
            GlobalSearchUiState(
                request = QUERY,
                searchText = "frieren",
                isLoadingSources = false,
                rows =
                    listOf(
                        GlobalSearchRow(
                            source = MANGADEX,
                            isPinned = true,
                            status = GlobalSearchRowStatus.Results(entries = MANGADEX_ENTRIES, arrival = 1),
                        ),
                        GlobalSearchRow(
                            source = COMICK,
                            isPinned = false,
                            status = GlobalSearchRowStatus.Results(entries = COMICK_ENTRIES, arrival = 2),
                        ),
                        GlobalSearchRow(source = BATO, isPinned = false, status = GlobalSearchRowStatus.Empty),
                    ),
            )

        val PICK =
            GlobalSearchPick(
                picked = setOf(MANGADEX_ENTRIES[1].item.key),
                merged = setOf(MANGADEX_ENTRIES[0].item.key),
            ) { Text(text = "Pick bar") }

        val PARTIAL =
            RESULTS.copy(
                rows =
                    listOf(
                        RESULTS.rows[0],
                        GlobalSearchRow(source = COMICK, isPinned = false),
                        GlobalSearchRow(source = BATO, isPinned = false),
                    ),
            )

        val ERROR =
            RESULTS.copy(
                rows =
                    listOf(
                        RESULTS.rows[0],
                        GlobalSearchRow(
                            source = COMICK,
                            isPinned = false,
                            status = GlobalSearchRowStatus.Failed("HTTP 503"),
                        ),
                        RESULTS.rows[2],
                    ),
            )

        const val SITE = "https://comick.example"

        val WEB_ERROR =
            RESULTS.copy(
                rows =
                    listOf(
                        RESULTS.rows[0],
                        GlobalSearchRow(
                            source = COMICK,
                            isPinned = false,
                            status = GlobalSearchRowStatus.Failed(message = "", webIssue = CatalogWebIssue.CLOUDFLARE),
                            webUrl = SITE,
                        ),
                        RESULTS.rows[2],
                    ),
            )

        val EMPTY =
            RESULTS.copy(
                isOnlyWithResults = true,
                rows = RESULTS.rows.map { row -> row.copy(status = GlobalSearchRowStatus.Empty) },
            )

        val NO_QUERY = GlobalSearchUiState(isLoadingSources = false, isHistoryOpen = true)

        val HISTORY =
            NO_QUERY.copy(
                history = SourceSearchLists(recent = listOf(SearchHistoryEntry(id = 1L, query = "dandadan"))),
            )

        private fun entries(
            sourceId: Long,
            vararg titles: String,
        ): List<CatalogEntry> =
            titles.mapIndexed { index, title ->
                CatalogEntry(
                    item =
                        CatalogItem(
                            key = WorkKey(sourceId = sourceId, path = "/$title"),
                            title = title,
                            kind = MediaKind.MANGA,
                        ),
                    isInLibrary = sourceId == 1L && index == 0,
                )
            }
    }
}
