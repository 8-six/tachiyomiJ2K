package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseContentTypeChips
import eu.kanade.tachiyomi.feature.browse.components.BrowseHeader
import eu.kanade.tachiyomi.feature.browse.components.BrowseOverflowMenu
import eu.kanade.tachiyomi.feature.browse.components.BrowsePage
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageChangeEffect
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageRequest
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageRequestEffect
import eu.kanade.tachiyomi.feature.browse.components.BrowseSearchBar
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.components.rememberBrowseSearchField
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.SourceCategoryEvent
import kotlinx.coroutines.launch

const val BROWSE_SCREEN_TAG = "browse_screen"
const val BROWSE_FILTER_TAG = "browse_filter_action"

/**
 * What leaving Browse can lead to: a source, its latest titles, the filter screen, local folders, a source's own
 * settings, a global search, the pages of the other tabs or the app's main overflow (Settings among it).
 */
@Suppress("LongParameterList") // The ViewModel and the ways out of the screen.
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    otherPage: (@Composable (BrowsePage) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    pageRequest: BrowsePageRequest? = null,
    onPageRequestHandle: () -> Unit = {},
    onPageChange: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BrowseContent(
        state = state,
        onEvent = viewModel::onEvent,
        onSourceClick = onSourceClick,
        onFilterClick = onFilterClick,
        modifier = modifier,
        onLocalFoldersClick = onLocalFoldersClick,
        onSourceSettingsClick = onSourceSettingsClick,
        onGlobalSearch = onGlobalSearch,
        otherPage = otherPage,
        overflowItems = overflowItems,
        pageRequest = pageRequest,
        onPageRequestHandle = onPageRequestHandle,
        onPageChange = onPageChange,
    )
}

@Suppress("LongParameterList") // The state, its events and the ways out of the screen.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseContent(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    otherPage: (@Composable (BrowsePage) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    pageRequest: BrowsePageRequest? = null,
    onPageRequestHandle: () -> Unit = {},
    onPageChange: () -> Unit = {},
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbar = remember { SnackbarHostState() }
    val actions =
        rememberBrowseActions(
            onEvent = onEvent,
            onSourceClick = onSourceClick,
            onHide = rememberBrowseSourceHiding(host = snackbar, onEvent = onEvent),
            onSettings = onSourceSettingsClick,
        )

    val pages = if (otherPage == null) listOf(BrowsePage.SOURCES) else BrowsePage.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()

    BrowsePageRequestEffect(request = pageRequest, pager = pager, onHandle = onPageRequestHandle)
    BrowsePageChangeEffect(pager = pager, onChange = onPageChange)
    BackHandler(enabled = pager.targetPage != BrowsePage.SOURCES.ordinal) {
        scope.launch { pager.animateScrollToPage(BrowsePage.SOURCES.ordinal) }
    }

    TachiScaffold(
        modifier = modifier.testTag(BROWSE_SCREEN_TAG),
        topBar = {
            BrowseHeader(
                current = pages[pager.targetPage],
                hasTabs = otherPage != null,
                onSelect = { page -> scope.launch { pager.animateScrollToPage(page.ordinal) } },
                scrollBehavior = topBarScroll,
            )
        },
        snackbarHost = { TachiSnackbarHost(hostState = snackbar, modifier = Modifier.bottomBarPadding()) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        BrowsePages(
            pages = pages,
            pager = pager,
            otherPage = otherPage,
            modifier = Modifier.padding(padding).nestedScroll(topBarScroll.nestedScrollConnection),
        ) {
            BrowseSourcesPage(state = state, actions = actions, onEvent = onEvent, onGlobalSearch = onGlobalSearch) {
                BrowseTopBarActions(
                    state = state,
                    onEvent = onEvent,
                    onFilterClick = onFilterClick,
                    onLocalFoldersClick = onLocalFoldersClick,
                    overflowItems = overflowItems,
                )
            }
        }
    }

    SourceCategoryDialogs(state = state.category, onEvent = { event -> onEvent(BrowseEvent.Category(event)) })
}

@Suppress("UnstableCollections") // Built from the page enum.
@Composable
private fun BrowsePages(
    pages: List<BrowsePage>,
    pager: PagerState,
    otherPage: (@Composable (BrowsePage) -> Unit)?,
    modifier: Modifier = Modifier,
    sources: @Composable () -> Unit,
) {
    HorizontalPager(
        state = pager,
        modifier = modifier.fillMaxSize(),
        // A swipe on a source hides it, so the pages turn by touch only from the other tabs.
        userScrollEnabled = pager.targetPage != BrowsePage.SOURCES.ordinal,
    ) { index ->
        if (pages[index] == BrowsePage.SOURCES) {
            sources()
        } else {
            Box(modifier = Modifier.fillMaxSize()) { otherPage?.invoke(pages[index]) }
        }
    }
}

// What a source row does, with the source recorded as opened on the way.
@Composable
private fun rememberBrowseActions(
    onEvent: (BrowseEvent) -> Unit,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onHide: (BrowseSource) -> Unit,
    onSettings: ((BrowseSource) -> Unit)?,
): BrowseListActions =
    remember(onEvent, onSourceClick, onHide, onSettings) {
        BrowseListActions(
            onEvent = onEvent,
            onOpen = { source, isLatest ->
                onEvent(BrowseEvent.SourceOpened(source))
                onSourceClick(source, isLatest)
            },
            onHide = onHide,
            onSettings = onSettings,
        )
    }

// The search pill and the content type chips over the sources.
@Suppress("LongParameterList") // The state, what the rows and the search do, and the slot of the search pill.
@Composable
private fun BrowseSourcesPage(
    state: BrowseUiState,
    actions: BrowseListActions,
    onEvent: (BrowseEvent) -> Unit,
    onGlobalSearch: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    searchActions: @Composable RowScope.() -> Unit,
) {
    val searchField =
        rememberBrowseSearchField(initialQuery = state.query) { query -> onEvent(BrowseEvent.QueryChanged(query)) }

    Column(modifier = modifier.fillMaxSize()) {
        BrowseSearchBar(
            field = searchField,
            modifier = Modifier.tachiSearchCardPlace(),
            onGlobalSearch = onGlobalSearch,
            actions = searchActions,
        )

        if (state.isShowingContentTypeFilter) {
            BrowseContentTypeChips(
                selected = state.contentType,
                onSelect = { type -> onEvent(BrowseEvent.ContentTypeSelected(type)) },
                modifier = Modifier.padding(vertical = scaled(4.dp)),
            )
        }

        BrowseBody(state = state, actions = actions, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BrowseTopBarActions(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onFilterClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)?,
) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_rule_24dp),
        contentDescription = stringResource(R.string.browse_filter),
        onClick = onFilterClick,
        modifier = Modifier.testTag(BROWSE_FILTER_TAG),
    )
    BrowseOverflowMenu(
        isGroupedByRepository = state.grouping == BrowseGrouping.REPOSITORY,
        isCategoryActive = state.category.active.isNotEmpty(),
        onGroupingClick = { onEvent(BrowseEvent.GroupingToggled) },
        onCategoryClick = { onEvent(BrowseEvent.Category(SourceCategoryEvent.PickerOpened)) },
        onLocalFoldersClick = onLocalFoldersClick,
        overflowItems = overflowItems,
    )
}

@Preview
@Composable
private fun BrowseContentPreview() {
    val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en", isLatestSupported = true)
    val novelBin = BrowseSource(id = 2L, name = "NovelBin", language = "en")

    TachiTheme(dynamicColor = false) {
        BrowseContent(
            state =
                BrowseUiState(
                    isLoading = false,
                    groups =
                        listOf(
                            BrowseSourceGroup(
                                section = BrowseSection.Pinned,
                                rows =
                                    listOf(
                                        BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = true),
                                    ),
                            ),
                            BrowseSourceGroup(
                                section = BrowseSection.Language("en"),
                                rows =
                                    listOf(
                                        BrowseSourceRow(source = mangaDex, isPinned = true, isShowingLanguage = false),
                                        BrowseSourceRow(source = novelBin, isPinned = false, isShowingLanguage = false),
                                    ),
                            ),
                        ),
                    isShowingContentTypeFilter = true,
                ),
            onEvent = {},
            onSourceClick = { _, _ -> },
            onFilterClick = {},
        )
    }
}
