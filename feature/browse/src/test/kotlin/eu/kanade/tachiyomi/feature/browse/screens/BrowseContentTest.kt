package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_CATEGORY_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_GLOBAL_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_GROUPING_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_LOCAL_FOLDERS_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_HIDE_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_LATEST_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_PIN_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.browse.components.shelfRetryTag
import eu.kanade.tachiyomi.feature.browse.components.shelfWebViewTag
import eu.kanade.tachiyomi.feature.browse.components.sourceEntryTag
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseShelf
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState
import eu.kanade.tachiyomi.feature.browse.state.WorkEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val APP_ITEM_TAG = "app_overflow_item"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class BrowseContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en", isLatestSupported = true)
    private val bato = BrowseSource(id = 2L, name = "Bato", language = "en", isConfigurable = true)
    private val royalRoad = BrowseSource(id = 3L, name = "Royal Road", language = "en", kind = MediaKind.NOVEL)
    private val local = BrowseSource(id = 0L, name = "Local source", language = "other", isLocal = true)

    private val work =
        CatalogItem(
            key = WorkKey(sourceId = mangaDex.id, path = "/frieren"),
            title = "Frieren",
            kind = MediaKind.MANGA,
        )

    private val loaded =
        BrowseUiState(
            isLoading = false,
            pinned = listOf(BrowseSourceRow(source = mangaDex, isPinned = true)),
            others =
                listOf(
                    BrowseSourceGroup(
                        section = BrowseSection.All,
                        rows =
                            listOf(
                                BrowseSourceRow(source = bato, isLastUsed = true),
                                BrowseSourceRow(source = royalRoad),
                                BrowseSourceRow(source = local),
                            ),
                    ),
                ),
            shelves =
                mapOf(mangaDex.id to BrowseShelf(entries = listOf(CatalogEntry(item = work, isInLibrary = true)))),
        )

    @Test
    fun `a row at rest draws nothing behind it until it is swiped`() {
        show(loaded)

        composeRule.onNodeWithTag(BROWSE_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag(browseSourceTag(bato.id)).performTouchInput {
            down(center)
            moveBy(Offset(x = -width / 3f, y = 0f))
        }

        composeRule.onAllNodesWithTag(BROWSE_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).onFirst().assertExists()
    }

    @Test
    fun `pinned sources show their covers and the others a line each`() {
        show(loaded)

        composeRule.onNodeWithText("MangaDex").assertIsDisplayed()
        composeRule.onNodeWithText("Latest").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Frieren, in library").assertIsDisplayed()
        composeRule.onNodeWithText("Other sources").assertIsDisplayed()
        composeRule.onNodeWithText("English • last used").assertIsDisplayed()
        composeRule.onNodeWithText("English • novels").assertIsDisplayed()
        composeRule.onNodeWithText("On this device").assertIsDisplayed()
    }

    @Test
    fun `without a pinned source the page says how to get covers`() {
        show(loaded.copy(pinned = emptyList()))

        composeRule.onNodeWithText("Pin a source to see", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Sources").assertIsDisplayed()
    }

    @Test
    fun `the title over the covers opens the works shown and a row the popular ones`() {
        val opened = mutableListOf<Pair<Long, Boolean>>()
        val events = mutableListOf<BrowseEvent>()

        show(
            state = loaded,
            onEvent = { events += it },
            onSourceClick = { source, isLatest -> opened += source.id to isLatest },
        )

        composeRule.onNodeWithText("Bato").performClick()
        composeRule.onNodeWithText("MangaDex").performClick()

        assertEquals(listOf(bato.id to false, mangaDex.id to true), opened)
        assertEquals(
            listOf(
                BrowseEvent.ShelfShown(mangaDex.id),
                BrowseEvent.SourceOpened(bato),
                BrowseEvent.SourceOpened(mangaDex),
            ),
            events,
        )
    }

    @Test
    fun `a cover opens on a press and asks for the library on a long one`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onNodeWithTag(sourceEntryTag(work.key.path)).performClick()
        composeRule.onNodeWithTag(sourceEntryTag(work.key.path)).performTouchInput { longClick() }

        assertEquals(
            listOf<BrowseEvent>(
                BrowseEvent.Works(WorkEvent.Clicked(work)),
                BrowseEvent.Works(WorkEvent.LongClicked(work)),
            ),
            events.drop(1),
        )
    }

    @Test
    fun `a source that failed can be asked again or opened in the WebView`() {
        val events = mutableListOf<BrowseEvent>()
        val sites = mutableListOf<String>()
        val failed =
            BrowseShelf(
                failure = CatalogLoad.Failed(page = 1, message = "HTTP 503"),
                webUrl = "https://mangadex.example",
            )

        show(
            loaded.copy(shelves = mapOf(mangaDex.id to failed)),
            onEvent = { events += it },
            onWebViewClick = { _, url -> sites += url },
        )

        composeRule.onNodeWithText("HTTP 503").assertIsDisplayed()
        composeRule.onNodeWithTag(shelfRetryTag(mangaDex.id)).performClick()
        composeRule.onNodeWithTag(shelfWebViewTag(mangaDex.id)).performClick()

        assertEquals(
            listOf<BrowseEvent>(BrowseEvent.ShelfRetried(mangaDex.id), BrowseEvent.ShelfWebViewOpened(mangaDex.id)),
            events.drop(1),
        )
        assertEquals(listOf("https://mangadex.example"), sites)
    }

    @Test
    fun `the menu has the content types only when the list mixes manga and novels`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded.copy(isShowingContentTypeFilter = true), onEvent = { events += it })

        composeRule.onNodeWithTag(BROWSE_MORE_TAG).performClick()
        composeRule.onNodeWithText("Manga").assertIsDisplayed()
        composeRule.onNodeWithText("Novel").performClick()

        assertEquals(BrowseEvent.ContentTypeSelected(SourceContentType.NOVEL), events.last())
    }

    @Test
    fun `a type and a category in use show as chips that lift them`() {
        val events = mutableListOf<BrowseEvent>()

        show(
            loaded.copy(
                isShowingContentTypeFilter = true,
                contentType = SourceContentType.NOVEL,
                category = SourceCategoryState(names = listOf("Fast"), active = "Fast"),
            ),
            onEvent = { events += it },
        )

        composeRule.onNodeWithText("Novel").performClick()
        composeRule.onNodeWithText("Fast").performClick()

        assertEquals(
            listOf(
                BrowseEvent.ContentTypeSelected(SourceContentType.ALL),
                BrowseEvent.Category(SourceCategoryEvent.Picked(name = "")),
            ),
            events.drop(1),
        )
    }

    @Test
    fun `swiping a source hides it and undo brings it back`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onNodeWithTag(browseSourceTag(bato.id)).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Source hidden").assertExists()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(BrowseEvent.SourceHidden(bato.id), BrowseEvent.SourceUnhidden(bato.id)), events.drop(1))
    }

    @Test
    fun `typing in the search pill sends the query`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onNodeWithTag(BROWSE_SEARCH_TAG).performTextInput("bat")
        composeRule.waitForIdle()

        assertEquals(BrowseEvent.QueryChanged("bat"), events.last())
    }

    @Test
    fun `the search key and the arrow open global search with the typed query`() {
        val searches = mutableListOf<String>()

        show(loaded, onGlobalSearch = { query -> searches += query })

        composeRule.onNodeWithTag(BROWSE_SEARCH_TAG).performTextInput(" frieren ")
        composeRule.onNodeWithTag(BROWSE_SEARCH_TAG).performImeAction()
        composeRule.onNodeWithTag(BROWSE_GLOBAL_SEARCH_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("frieren", "frieren"), searches)
    }

    @Test
    fun `no sources shows the empty state`() {
        show(BrowseUiState(isLoading = false))

        composeRule.onNodeWithText("No sources").assertIsDisplayed()
    }

    @Test
    fun `a search with no match says so`() {
        show(BrowseUiState(isLoading = false, query = "zzz"))

        composeRule.onNodeWithText("No sources match your search").assertIsDisplayed()
    }

    @Test
    fun `a search with no match among the sources is offered in all of them`() {
        val searches = mutableListOf<String>()

        show(BrowseUiState(isLoading = false, query = "zzz "), onGlobalSearch = { query -> searches += query })

        composeRule.onNodeWithText("Search all sources for “zzz”").performClick()

        assertEquals(listOf("zzz"), searches)
    }

    @Test
    fun `pulling down brings the title back before it loads the covers again`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })

        val top = composeRule.onNodeWithTag(BROWSE_LIST_TAG).getUnclippedBoundsInRoot().top

        dragList(-600f)
        dragList(700f)

        assertEquals(top, composeRule.onNodeWithTag(BROWSE_LIST_TAG).getUnclippedBoundsInRoot().top)
        assertFalse(BrowseEvent.ShelvesRefreshed in events)

        dragList(900f)

        assertTrue(BrowseEvent.ShelvesRefreshed in events)
    }

    @Test
    fun `a failed load offers a retry`() {
        val events = mutableListOf<BrowseEvent>()

        show(BrowseUiState(isLoading = false, hasError = true), onEvent = { events += it })

        composeRule.onNodeWithText("Sources could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(BrowseEvent.Retried), events)
    }

    @Test
    fun `the overflow menu puts the app's items after Browse's own and hides local folders without a callback`() {
        var isAppItemClicked = false

        show(
            loaded,
            overflowItems = { onDismiss ->
                DropdownMenuItem(
                    text = { Text("Settings") },
                    onClick = {
                        onDismiss()
                        isAppItemClicked = true
                    },
                    modifier = Modifier.testTag(APP_ITEM_TAG),
                )
            },
        )

        composeRule.onNodeWithTag(BROWSE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(BROWSE_LOCAL_FOLDERS_TAG).assertDoesNotExist()

        val groupingTop = composeRule.onNodeWithTag(BROWSE_GROUPING_TAG).getUnclippedBoundsInRoot().top
        val appItemTop = composeRule.onNodeWithTag(APP_ITEM_TAG).getUnclippedBoundsInRoot().top

        assertTrue(appItemTop > groupingTop)

        // Every entry has an icon, as the app's own entries under them do, so their texts share one edge.
        val grouping = composeRule.onNodeWithText("Group by repository", useUnmergedTree = true)
        val categories = composeRule.onNodeWithText("Source categories", useUnmergedTree = true)

        assertEquals(grouping.getUnclippedBoundsInRoot().left, categories.getUnclippedBoundsInRoot().left)
        assertTrue(grouping.getUnclippedBoundsInRoot().left > composeRule.iconEdge(BROWSE_GROUPING_TAG))

        composeRule.onNodeWithTag(APP_ITEM_TAG).performClick()

        assertTrue(isAppItemClicked)
        composeRule.onNodeWithTag(APP_ITEM_TAG).assertDoesNotExist()
    }

    @Test
    fun `a long press offers the pin and the settings of a configurable source`() {
        val events = mutableListOf<BrowseEvent>()
        val configured = mutableListOf<Long>()

        show(loaded, onEvent = { events += it }, onSourceSettingsClick = { source -> configured += source.id })

        composeRule.onNodeWithText("Bato").performTouchInput { longClick() }
        composeRule.onNodeWithTag(SOURCE_MENU_SETTINGS_TAG).performClick()
        composeRule.onNodeWithText("Bato").performTouchInput { longClick() }
        composeRule.onNodeWithTag(SOURCE_MENU_PIN_TAG).performClick()

        assertEquals(listOf(bato.id), configured)
        assertEquals(listOf(BrowseEvent.PinToggled(bato.id)), events.drop(1))
    }

    @Test
    fun `a pinned source offers its latest works and hiding on a long press`() {
        show(loaded, onSourceSettingsClick = {})

        composeRule.onNodeWithText("MangaDex").performTouchInput { longClick() }

        composeRule.onNodeWithTag(SOURCE_MENU_LATEST_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_MENU_HIDE_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_MENU_PIN_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_MENU_SETTINGS_TAG).assertDoesNotExist()
    }

    @Test
    fun `the menu opens the source category picker`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithTag(BROWSE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(BROWSE_CATEGORY_TAG).performClick()

        assertEquals(listOf<BrowseEvent>(BrowseEvent.Category(SourceCategoryEvent.PickerOpened)), events.drop(1))
    }

    @Test
    fun `an empty category says so`() {
        show(
            BrowseUiState(
                isLoading = false,
                category = SourceCategoryState(names = listOf("Fast"), active = "Fast"),
            ),
        )

        composeRule.onNodeWithText("No enabled source is in the category Fast.").assertIsDisplayed()
    }

    @Test
    fun `the filter action and the languages button open the languages and sources`() {
        var opened = 0

        show(loaded, onFilterClick = { opened++ })

        composeRule.onNodeWithTag(BROWSE_FILTER_TAG).performClick()
        composeRule.onNodeWithTag(BROWSE_LANGUAGES_TAG).performClick()

        assertEquals(2, opened)
    }

    // A finger that moves slowly and stops, so the list does not fly on when it lifts.
    private fun dragList(distance: Float) {
        composeRule.onNodeWithTag(BROWSE_LIST_TAG).performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(delta = Offset(x = 0f, y = distance / DRAG_STEPS), delayMillis = 32) }
            advanceEventTime(200)
            up()
        }

        composeRule.waitForIdle()
    }

    @Suppress("LongParameterList") // One default per way out of the screen, so each test sets only its own.
    private fun show(
        state: BrowseUiState,
        onEvent: (BrowseEvent) -> Unit = {},
        onSourceClick: (BrowseSource, Boolean) -> Unit = { _, _ -> },
        onFilterClick: () -> Unit = {},
        onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
        onGlobalSearch: ((String) -> Unit)? = null,
        onWebViewClick: (BrowseSource, String) -> Unit = { _, _ -> },
        overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                BrowseContent(
                    state = state,
                    onEvent = onEvent,
                    onSourceClick = onSourceClick,
                    onFilterClick = onFilterClick,
                    onSourceSettingsClick = onSourceSettingsClick,
                    onGlobalSearch = onGlobalSearch,
                    onWebViewClick = onWebViewClick,
                    overflowItems = overflowItems,
                )
            }
        }
    }

    // Past the 24dp icon: a text with no icon would start at the item's padding.
    private fun ComposeContentTestRule.iconEdge(tag: String) =
        onNodeWithTag(tag).getUnclippedBoundsInRoot().left + 24.dp

    private companion object {
        const val DRAG_STEPS = 40
    }
}
