package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.domain.browse.SourceContentType
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_CATEGORY_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_GLOBAL_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_GROUPING_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_LOCAL_FOLDERS_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_MORE_TAG
import eu.kanade.tachiyomi.feature.browse.components.BROWSE_SEARCH_TAG
import eu.kanade.tachiyomi.feature.browse.components.BrowsePage
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageRequest
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_PIN_TAG
import eu.kanade.tachiyomi.feature.browse.components.SOURCE_MENU_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.browse.components.browseTabTag
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryState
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

    private val loaded =
        BrowseUiState(
            isLoading = false,
            groups =
                listOf(
                    BrowseSourceGroup(
                        section = BrowseSection.Pinned,
                        rows = listOf(BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = true)),
                    ),
                    BrowseSourceGroup(
                        section = BrowseSection.Language("en"),
                        rows =
                            listOf(
                                BrowseSourceRow(source = bato, isPinned = false, isShowingLanguage = false),
                                BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = false),
                            ),
                    ),
                    BrowseSourceGroup(
                        section = BrowseSection.Language("other"),
                        rows = listOf(BrowseSourceRow(source = local, isPinned = false, isShowingLanguage = false)),
                    ),
                ),
            enabledLanguages = setOf("en"),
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
    fun `sources are listed under their section headers`() {
        show(loaded)

        composeRule.onNodeWithText("Pinned").assertIsDisplayed()
        composeRule.onNodeWithText("English").assertIsDisplayed()
        composeRule.onNodeWithText("MangaDex (EN)").assertIsDisplayed()
        composeRule.onNodeWithText("Bato").assertIsDisplayed()
        composeRule.onNodeWithText("Other").assertExists()
        composeRule.onNodeWithText("Local source").assertExists()
    }

    @Test
    fun `the pin button toggles the pin of its source`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })

        composeRule.onAllNodesWithContentDescription("Pin").onFirst().performClick()

        assertEquals(listOf(BrowseEvent.PinToggled(bato.id)), events)
    }

    @Test
    fun `a source opens its catalogue and latest opens its latest updates`() {
        val events = mutableListOf<BrowseEvent>()
        val opened = mutableListOf<Pair<Long, Boolean>>()

        show(
            state = loaded,
            onEvent = { events += it },
            onSourceClick = { source, isLatest -> opened += source.id to isLatest },
        )

        composeRule.onNodeWithText("Bato").performClick()
        composeRule.onAllNodesWithText("Latest").onFirst().performClick()

        assertEquals(listOf(bato.id to false, mangaDex.id to true), opened)
        assertEquals(listOf(BrowseEvent.SourceOpened(bato), BrowseEvent.SourceOpened(mangaDex)), events)
    }

    @Test
    fun `the content type chips show only when the list mixes manga and novels`() {
        show(loaded)

        composeRule.onNodeWithText("Novel").assertDoesNotExist()
    }

    @Test
    fun `a content type chip selects its type`() {
        val events = mutableListOf<BrowseEvent>()
        val mixed =
            loaded.copy(
                isShowingContentTypeFilter = true,
                groups =
                    listOf(
                        BrowseSourceGroup(
                            section = BrowseSection.Language("en"),
                            rows =
                                listOf(
                                    BrowseSourceRow(source = mangaDex, isPinned = false, isShowingLanguage = false),
                                    BrowseSourceRow(source = royalRoad, isPinned = false, isShowingLanguage = false),
                                ),
                        ),
                    ),
            )

        show(mixed, onEvent = { events += it })

        composeRule.onNodeWithText("Manga").assertIsDisplayed()
        composeRule.onNodeWithText("Novel").performClick()

        assertEquals(listOf(BrowseEvent.ContentTypeSelected(SourceContentType.NOVEL)), events)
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

        assertEquals(listOf(BrowseEvent.SourceHidden(bato.id), BrowseEvent.SourceUnhidden(bato.id)), events)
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
    fun `the tabs are part of the screen, and a page is composed only once opened`() {
        val shown = mutableListOf<BrowsePage>()

        show(loaded, otherPage = { page -> SideEffect { shown += page } })

        for (page in BrowsePage.entries) {
            composeRule.onNodeWithTag(browseTabTag(page)).assertIsDisplayed()
        }

        composeRule.onNodeWithText("MangaDex (EN)").assertIsDisplayed()
        assertEquals(emptyList<BrowsePage>(), shown)

        composeRule.onNodeWithTag(browseTabTag(BrowsePage.MIGRATION)).performClick()
        composeRule.waitForIdle()

        assertEquals(BrowsePage.MIGRATION, shown.last())
        composeRule.onNodeWithTag(browseTabTag(BrowsePage.MIGRATION)).assertIsSelected()
        composeRule.onNodeWithText("MangaDex (EN)").assertIsNotDisplayed()
    }

    @Test
    fun `back on another tab returns to the sources`() {
        var backs: OnBackPressedDispatcher? = null

        show(loaded, otherPage = { backs = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher })
        composeRule.onNodeWithTag(browseTabTag(BrowsePage.EXTENSIONS)).performClick()
        composeRule.waitForIdle()
        composeRule.runOnUiThread { checkNotNull(backs).onBackPressed() }

        composeRule.onNodeWithTag(browseTabTag(BrowsePage.SOURCES)).assertIsSelected()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-xhdpi", fontScale = 1.3f)
    fun `a large font leaves the tab names whole`() {
        show(loaded, otherPage = {})

        val layouts = mutableListOf<TextLayoutResult>()

        composeRule
            .onNodeWithText("Repositórios", useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> assertTrue(read(layouts)) }

        assertFalse(layouts.single().isLineEllipsized(0))
    }

    @Test
    fun `asked for, the extensions open once`() {
        val shown = mutableListOf<BrowsePage>()
        var handled = 0

        composeRule.setContent {
            var asked by remember { mutableStateOf<BrowsePageRequest?>(BrowsePageRequest.EXTENSIONS) }

            TachiTheme(dynamicColor = false) {
                BrowseContent(
                    state = loaded,
                    onEvent = {},
                    onSourceClick = { _, _ -> },
                    onFilterClick = {},
                    otherPage = { page -> SideEffect { shown += page } },
                    pageRequest = asked,
                    onPageRequestHandle = {
                        asked = null
                        handled++
                    },
                )
            }
        }

        composeRule.waitForIdle()

        assertEquals(BrowsePage.EXTENSIONS, shown.first())
        assertEquals(1, handled)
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
        assertEquals(listOf(BrowseEvent.PinToggled(bato.id)), events)
    }

    @Test
    fun `a source without settings offers only the pin on a long press`() {
        show(loaded, onSourceSettingsClick = {})

        composeRule.onNodeWithText("MangaDex (EN)").performTouchInput { longClick() }

        composeRule.onNodeWithTag(SOURCE_MENU_PIN_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SOURCE_MENU_SETTINGS_TAG).assertDoesNotExist()
    }

    @Test
    fun `the menu opens the source category picker`() {
        val events = mutableListOf<BrowseEvent>()

        show(loaded, onEvent = { events += it })
        composeRule.onNodeWithTag(BROWSE_MORE_TAG).performClick()
        composeRule.onNodeWithTag(BROWSE_CATEGORY_TAG).performClick()

        assertEquals(listOf<BrowseEvent>(BrowseEvent.Category(SourceCategoryEvent.PickerOpened)), events)
    }

    @Test
    fun `an empty category says so`() {
        show(loaded.copy(groups = emptyList(), category = SourceCategoryState(names = listOf("Fast"), active = "Fast")))

        composeRule.onNodeWithText("No enabled source is in the category Fast.").assertIsDisplayed()
    }

    @Test
    fun `the filter action opens the sources filter`() {
        var isFilterOpened = false

        show(loaded, onFilterClick = { isFilterOpened = true })

        composeRule.onNodeWithTag(BROWSE_FILTER_TAG).performClick()

        assertTrue(isFilterOpened)
    }

    @Suppress("LongParameterList") // One default per way out of the screen, so each test sets only its own.
    private fun show(
        state: BrowseUiState,
        onEvent: (BrowseEvent) -> Unit = {},
        onSourceClick: (BrowseSource, Boolean) -> Unit = { _, _ -> },
        onFilterClick: () -> Unit = {},
        onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
        onGlobalSearch: ((String) -> Unit)? = null,
        otherPage: (@Composable (BrowsePage) -> Unit)? = null,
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
                    otherPage = otherPage,
                    overflowItems = overflowItems,
                )
            }
        }
    }

    // Past the 24dp icon: a text with no icon would start at the item's padding.
    private fun ComposeContentTestRule.iconEdge(tag: String) =
        onNodeWithTag(tag).getUnclippedBoundsInRoot().left + 24.dp
}
