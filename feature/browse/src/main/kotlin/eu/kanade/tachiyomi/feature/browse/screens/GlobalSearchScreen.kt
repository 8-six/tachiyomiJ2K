package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.checkedNames
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchFilterChips
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchPick
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchRowActions
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchSourceRow
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchTopBar
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.components.SourceCategorySheet
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryActions
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryList
import eu.kanade.tachiyomi.feature.browse.components.SourceNoticeEffect
import eu.kanade.tachiyomi.feature.browse.components.SourceRemoveDialog
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchEvent
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRequest
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRow
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchRowStatus
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchUiState
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchViewModel
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import kotlinx.coroutines.flow.mapNotNull

const val GLOBAL_SEARCH_SCREEN_TAG = "global_search_screen"
const val GLOBAL_SEARCH_LIST_TAG = "global_search_list"
const val GLOBAL_SEARCH_PROGRESS_TAG = "global_search_progress"

private const val FOOTER_KEY = "footer"

/**
 * J2K's GlobalSearchController. [onSourceClick] opens a source's own search with this search's query and filters, as
 * a remembered search that the source fits to its filters. [onWebViewClick] opens a failed source's site; that source
 * is searched again once when the screen shows after it.
 */
@Suppress("LongParameterList") // One callback per destination the screen leaves for.
@Composable
fun GlobalSearchScreen(
    viewModel: GlobalSearchViewModel,
    onBack: () -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onSourceClick: (source: BrowseSource, search: SearchHistoryEntry) -> Unit,
    onWebViewClick: (source: BrowseSource, url: String) -> Unit,
    modifier: Modifier = Modifier,
    /** Set while the search picks works: [onEntryClick] then picks one instead of opening it. */
    pick: GlobalSearchPick? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnEntryClick by rememberUpdatedState(onEntryClick)
    val latestOnWebViewClick by rememberUpdatedState(onWebViewClick)

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(GlobalSearchEvent.Resumed)
        onPauseOrDispose {}
    }

    // The work is stored before it opens, so its details find it; the screen opens it once.
    LaunchedEffect(viewModel) {
        viewModel.state
            .mapNotNull { current -> current.openedEntry }
            .collect { key ->
                viewModel.onEvent(GlobalSearchEvent.EntryOpened)
                latestOnEntryClick(key)
            }
    }

    GlobalSearchContent(
        state = state,
        onEvent = { event ->
            viewModel.onEvent(event)

            val opened =
                (event as? GlobalSearchEvent.WebViewOpened)?.let { webView ->
                    state.webViewRow(webView.sourceId)
                }

            val url = opened?.webUrl

            if (opened != null && url != null) latestOnWebViewClick(opened.source, url)
        },
        onBack = onBack,
        onSourceClick = onSourceClick,
        modifier = modifier,
        pick = pick,
    )
}

@Suppress("LongParameterList") // The state, where it leads and what a pick marks.
@Composable
fun GlobalSearchContent(
    state: GlobalSearchUiState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onBack: () -> Unit,
    onSourceClick: (source: BrowseSource, search: SearchHistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
    pick: GlobalSearchPick? = null,
) {
    val snackbar = remember { SnackbarHostState() }

    state.notice?.let { notice ->
        SourceNoticeEffect(
            notice = notice,
            snackbar = snackbar,
            onShow = { onEvent(GlobalSearchEvent.NoticeShown) },
            onUndo = { onEvent(GlobalSearchEvent.RemovalUndone) },
            removals = state.removals,
        )
    }

    TachiScaffold(
        modifier = modifier.testTag(GLOBAL_SEARCH_SCREEN_TAG),
        topBar = {
            GlobalSearchTopBar(query = state.query, searchText = state.searchText, onEvent = onEvent, onBack = onBack)
        },
        bottomBar = { pick?.run { bar() } },
        snackbarHost = { TachiSnackbarHost(snackbar) },
    ) { padding ->
        when {
            state.isHistoryShown -> {
                SourceHistoryList(
                    history = state.history,
                    actions =
                        remember(onEvent) {
                            SourceHistoryActions(
                                onClick = { entry -> onEvent(GlobalSearchEvent.HistoryEntryClicked(entry)) },
                                onRemove = { entry -> onEvent(GlobalSearchEvent.HistoryEntryRemoved(entry)) },
                                onClear = { onEvent(GlobalSearchEvent.HistoryCleared) },
                            )
                        },
                    contentPadding = padding,
                )
            }

            state.isLoadingSources -> {
                DelayedLoadingState(modifier = Modifier.padding(padding).fillMaxSize())
            }

            else -> {
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    GlobalSearchFilterChips(state = state, onEvent = onEvent, modifier = Modifier.fillMaxWidth())
                    SearchProgress(state = state)
                    GlobalSearchBody(state = state, onEvent = onEvent, onSourceClick = onSourceClick, pick = pick)
                }
            }
        }
    }

    GlobalSearchOverlays(state = state, onEvent = onEvent)
}

@Composable
private fun SearchProgress(state: GlobalSearchUiState) {
    if (!state.isSearching) return

    val total = state.rows.size
    val done = total - state.pendingCount
    val label = pluralStringResource(id = R.plurals.global_search_progress, count = total, done, total)

    TachiLinearProgress(
        progress = { done.toFloat() / total },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = scaled(4.dp))
                .semantics { contentDescription = label }
                .testTag(GLOBAL_SEARCH_PROGRESS_TAG),
    )
}

@Composable
private fun rememberRowActions(
    request: GlobalSearchRequest,
    onEvent: (GlobalSearchEvent) -> Unit,
    onSourceClick: (source: BrowseSource, search: SearchHistoryEntry) -> Unit,
): GlobalSearchRowActions =
    remember(onEvent, onSourceClick, request) {
        GlobalSearchRowActions(
            onOpenSource = { row ->
                onEvent(GlobalSearchEvent.SourceOpened(row.source.id))
                onSourceClick(row.source, request.asSourceSearch())
            },
            onRetry = { sourceId -> onEvent(GlobalSearchEvent.RetryRequested(sourceId)) },
            onOpenWebView = { row -> onEvent(GlobalSearchEvent.WebViewOpened(row.source.id)) },
            onClick = { item -> onEvent(GlobalSearchEvent.EntryClicked(item)) },
            onLongClick = { item -> onEvent(GlobalSearchEvent.EntryLongClicked(item)) },
        )
    }

@Composable
private fun GlobalSearchBody(
    state: GlobalSearchUiState,
    onEvent: (GlobalSearchEvent) -> Unit,
    onSourceClick: (source: BrowseSource, search: SearchHistoryEntry) -> Unit,
    pick: GlobalSearchPick?,
) {
    val request = state.request
    val duplicateKeys = state.duplicateKeys
    val actions = rememberRowActions(request = request, onEvent = onEvent, onSourceClick = onSourceClick)

    when {
        request.isEmpty -> {
            EmptyState(
                title = stringResource(R.string.global_search_title),
                message = stringResource(R.string.global_search_empty_query_message),
                modifier = Modifier.fillMaxSize(),
            )
        }

        state.rows.isEmpty() -> {
            EmptyState(
                title = stringResource(R.string.global_search_no_sources),
                message = stringResource(R.string.global_search_no_sources_message),
                modifier = Modifier.fillMaxSize(),
            )
        }

        state.isEmptyOfResults -> {
            EmptyState(
                title = stringResource(R.string.source_no_results),
                modifier = Modifier.fillMaxSize(),
                icon = Icons.Default.Search,
            )
        }

        else -> {
            val list = rememberLazyListState()

            KeepAtTop(list = list, rows = state.shownRows)
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize().testTag(GLOBAL_SEARCH_LIST_TAG),
                contentPadding = PaddingValues(bottom = scaled(16.dp)),
            ) {
                items(items = state.shownRows, key = { row -> row.source.id }) { row ->
                    GlobalSearchSourceRow(
                        row = row,
                        iconUrl = state.icons[row.source.id],
                        actions = actions,
                        isDuplicate = { entry -> entry.item.key in duplicateKeys },
                        pick = pick,
                    )
                }

                // J2K's footer: rows still searching are hidden while only rows with results show.
                if (state.isOnlyWithResults && state.isSearching) {
                    item(key = FOOTER_KEY) { LoadingState(label = stringResource(R.string.global_search_searching)) }
                }
            }
        }
    }
}

// As J2K's list, rows that get results jump to their new places: sliding, one source's header crossed over
// another's covers. A list at its top stays there instead of following the row it showed first.
@Suppress("UnstableCollections") // The rows come from the screen state and change with it.
@Composable
private fun KeepAtTop(
    list: LazyListState,
    rows: List<GlobalSearchRow>,
) {
    // Not a LaunchedEffect: that would run after the list was already laid out on the moved row.
    DisposableEffect(rows) {
        if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0) list.requestScrollToItem(0)

        onDispose {}
    }
}

@Composable
private fun GlobalSearchOverlays(
    state: GlobalSearchUiState,
    onEvent: (GlobalSearchEvent) -> Unit,
) {
    state.removal?.let { item ->
        SourceRemoveDialog(
            item = item,
            onConfirm = { onEvent(GlobalSearchEvent.RemovalConfirmed) },
            onDismiss = { onEvent(GlobalSearchEvent.RemovalDismissed) },
        )
    }

    SourceCategoryDialogs(
        state = state.category,
        onEvent = { event -> onEvent(GlobalSearchEvent.Category(event)) },
    )

    state.categoryPick?.let { pick ->
        SourceCategorySheet(
            pick = pick,
            onPick = { states -> onEvent(GlobalSearchEvent.CategoriesPicked(states.checkedNames())) },
            onDismiss = { onEvent(GlobalSearchEvent.CategoryPickDismissed) },
        )
    }
}

private fun GlobalSearchUiState.webViewRow(sourceId: Long): GlobalSearchRow? =
    rows.find { row -> row.source.id == sourceId && row.webUrl != null }

// The source matches the filters strictly when it is the one they were saved on, loosely otherwise.
private fun GlobalSearchRequest.asSourceSearch(): SearchHistoryEntry =
    SearchHistoryEntry(id = 0L, query = query, filters = filters, sourceId = filtersSourceId)

@Preview
@Composable
private fun GlobalSearchContentPreview() {
    val mangaDex = BrowseSource(id = 1L, name = "MangaDex", language = "en")
    val comick = BrowseSource(id = 2L, name = "ComicK", language = "en")
    val entries =
        listOf("Frieren", "Dandadan", "Kaiju No. 8").mapIndexed { index, title ->
            CatalogEntry(
                item =
                    CatalogItem(
                        key = WorkKey(sourceId = 1L, path = "/$title"),
                        title = title,
                        kind = MediaKind.MANGA,
                    ),
                isInLibrary = index == 0,
            )
        }

    TachiTheme(dynamicColor = false) {
        GlobalSearchContent(
            state =
                GlobalSearchUiState(
                    request = GlobalSearchRequest(query = "frieren"),
                    searchText = "frieren",
                    isLoadingSources = false,
                    rows =
                        listOf(
                            GlobalSearchRow(
                                source = mangaDex,
                                isPinned = true,
                                status = GlobalSearchRowStatus.Results(entries = entries, arrival = 1),
                            ),
                            GlobalSearchRow(source = comick, isPinned = false),
                        ),
                ),
            onEvent = {},
            onBack = {},
            onSourceClick = { _, _ -> },
        )
    }
}
