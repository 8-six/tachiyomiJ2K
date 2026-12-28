package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.domain.browse.BrowseSection
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.BrowseSourceRow
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.BrowseActiveFilters
import eu.kanade.tachiyomi.feature.browse.components.BrowseOverflowMenu
import eu.kanade.tachiyomi.feature.browse.components.BrowseSearchBar
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.components.WorkOverlays
import eu.kanade.tachiyomi.feature.browse.components.rememberBrowseSearchField
import eu.kanade.tachiyomi.feature.browse.state.BrowseEvent
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import eu.kanade.tachiyomi.feature.browse.state.BrowseViewModel
import eu.kanade.tachiyomi.feature.browse.state.WorkEvent
import kotlinx.coroutines.flow.mapNotNull

const val BROWSE_SCREEN_TAG = "browse_screen"
const val BROWSE_FILTER_TAG = "browse_filter_action"

/**
 * What leaving Browse can lead to: a work, a source, its latest titles, the site of one that failed, the languages and
 * sources, local folders, a source's own settings, a global search or the app's main overflow (Settings among it).
 */
@Suppress("LongParameterList") // The ViewModel and the ways out of the screen.
@Composable
fun BrowseScreen(
    viewModel: BrowseViewModel,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onFilterClick: () -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onWebViewClick: (source: BrowseSource, url: String) -> Unit,
    modifier: Modifier = Modifier,
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnWorkClick by rememberUpdatedState(onWorkClick)

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(BrowseEvent.Resumed)
        onPauseOrDispose {}
    }

    // The work is stored before it opens, so its details find it; the screen opens it once.
    LaunchedEffect(viewModel) {
        viewModel.state
            .mapNotNull { current -> current.works.opened }
            .collect { key ->
                viewModel.onEvent(BrowseEvent.Works(WorkEvent.Opened))
                latestOnWorkClick(key)
            }
    }

    BrowseContent(
        state = state,
        onEvent = viewModel::onEvent,
        onSourceClick = onSourceClick,
        onFilterClick = onFilterClick,
        modifier = modifier,
        onWebViewClick = onWebViewClick,
        onLocalFoldersClick = onLocalFoldersClick,
        onSourceSettingsClick = onSourceSettingsClick,
        onGlobalSearch = onGlobalSearch,
        overflowItems = overflowItems,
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
    onWebViewClick: (source: BrowseSource, url: String) -> Unit = { _, _ -> },
    onLocalFoldersClick: (() -> Unit)? = null,
    onSourceSettingsClick: ((BrowseSource) -> Unit)? = null,
    onGlobalSearch: ((String) -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullState = rememberPullToRefreshState()
    val snackbar = remember { SnackbarHostState() }
    val actions =
        rememberBrowseActions(
            onEvent = onEvent,
            onSourceClick = onSourceClick,
            onHide = rememberBrowseSourceHiding(host = snackbar, onEvent = onEvent),
            onWebView = onWebViewClick,
            onSettings = onSourceSettingsClick,
            onGlobalSearch = onGlobalSearch,
        )

    val searchField =
        rememberBrowseSearchField(initialQuery = state.query) { query -> onEvent(BrowseEvent.QueryChanged(query)) }

    TachiScaffold(
        // The pull goes outside the bar's scroll, so the title comes back before the indicator does.
        modifier =
            modifier
                .shelvesPull(state = state, pullState = pullState, onEvent = onEvent)
                .nestedScroll(topBarScroll.nestedScrollConnection)
                .testTag(BROWSE_SCREEN_TAG),
        topBar = {
            BrowseTopBar(
                state = state,
                onEvent = onEvent,
                onFilterClick = onFilterClick,
                onLocalFoldersClick = onLocalFoldersClick,
                scrollBehavior = topBarScroll,
                overflowItems = overflowItems,
            ) { place ->
                BrowseSearchBar(field = searchField, modifier = place, onGlobalSearch = onGlobalSearch)
            }
        },
        snackbarHost = { TachiSnackbarHost(hostState = snackbar, modifier = Modifier.bottomBarPadding()) },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            BrowseActiveFilters(state = state, onEvent = onEvent)
            Box(modifier = Modifier.weight(1f)) {
                BrowseBody(state = state, actions = actions, onLanguagesClick = onFilterClick)
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }

    SourceCategoryDialogs(state = state.category, onEvent = { event -> onEvent(BrowseEvent.Category(event)) })
    WorkOverlays(
        state = state.works,
        snackbar = snackbar,
        onEvent = { event -> onEvent(BrowseEvent.Works(event)) },
    )
}

// Only the covers can be loaded again, so a list without them cannot be pulled.
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.shelvesPull(
    state: BrowseUiState,
    pullState: PullToRefreshState,
    onEvent: (BrowseEvent) -> Unit,
): Modifier =
    pullToRefresh(
        isRefreshing = state.isRefreshing,
        state = pullState,
        enabled = state.pinned.isNotEmpty() && !state.isSearching,
        onRefresh = { onEvent(BrowseEvent.ShelvesRefreshed) },
    )

@Suppress("LongParameterList") // The state, its events and the places the header leads to.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrowseTopBar(
    state: BrowseUiState,
    onEvent: (BrowseEvent) -> Unit,
    onFilterClick: () -> Unit,
    onLocalFoldersClick: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)?,
    search: @Composable (place: Modifier) -> Unit,
) {
    TachiTabHeader(
        title = stringResource(R.string.browse_title),
        scrollBehavior = scrollBehavior,
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_filter_list_24dp),
                contentDescription = stringResource(R.string.browse_languages_and_sources),
                onClick = onFilterClick,
                modifier = Modifier.testTag(BROWSE_FILTER_TAG),
            )
            BrowseOverflowMenu(
                state = state,
                onEvent = onEvent,
                onLocalFoldersClick = onLocalFoldersClick,
                overflowItems = overflowItems,
            )
        },
    ) { place ->
        search(place)
    }
}

// What a source row does, with the source recorded as opened on the way.
@Suppress("LongParameterList") // One for each action a source offers.
@Composable
private fun rememberBrowseActions(
    onEvent: (BrowseEvent) -> Unit,
    onSourceClick: (source: BrowseSource, isLatest: Boolean) -> Unit,
    onHide: (BrowseSource) -> Unit,
    onWebView: (source: BrowseSource, url: String) -> Unit,
    onSettings: ((BrowseSource) -> Unit)?,
    onGlobalSearch: ((String) -> Unit)?,
): BrowseListActions =
    remember(onEvent, onSourceClick, onHide, onWebView, onSettings, onGlobalSearch) {
        BrowseListActions(
            onEvent = onEvent,
            onOpen = { source, isLatest ->
                onEvent(BrowseEvent.SourceOpened(source))
                onSourceClick(source, isLatest)
            },
            onHide = onHide,
            onWebView = { source, url ->
                onEvent(BrowseEvent.ShelfWebViewOpened(source.id))
                onWebView(source, url)
            },
            onSettings = onSettings,
            onGlobalSearch = onGlobalSearch,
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
                    pinned = listOf(BrowseSourceRow(source = mangaDex, isPinned = true)),
                    others =
                        listOf(
                            BrowseSourceGroup(
                                section = BrowseSection.All,
                                rows = listOf(BrowseSourceRow(source = novelBin)),
                            ),
                        ),
                ),
            onEvent = {},
            onSourceClick = { _, _ -> },
            onFilterClick = {},
        )
    }
}
