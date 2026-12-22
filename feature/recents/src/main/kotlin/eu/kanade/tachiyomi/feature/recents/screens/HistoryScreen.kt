package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.HistoryResetDialog
import eu.kanade.tachiyomi.feature.recents.components.HistoryRowStyle
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsSheet
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsTab
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.components.SharedRecentsKindChips
import eu.kanade.tachiyomi.feature.recents.components.SyncRecentsSearch
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.forWork
import eu.kanade.tachiyomi.feature.recents.state.isExpanded

const val HISTORY_LIST_TAG = "history_list"

@Suppress("LongParameterList") // Both ViewModels, the ways out of the screen and the app's overflow.
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    optionsViewModel: RecentsOptionsViewModel,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by optionsViewModel.options.collectAsStateWithLifecycle()
    var isOptionsShown by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(HistoryEvent.Resumed)
        onPauseOrDispose {}
    }

    HistoryContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onChapterClick = onChapterClick,
        modifier = modifier,
        onOptionsClick = { isOptionsShown = true },
        overflowItems = overflowItems,
        modeTabs = modeTabs,
        header = header,
    )

    if (isOptionsShown) {
        RecentsOptionsSheet(
            options = options,
            initialTab = RecentsOptionsTab.HISTORY,
            onEvent = optionsViewModel::onEvent,
            onDismiss = { isOptionsShown = false },
        )
    }
}

@Suppress("LongParameterList", "LongMethod") // The state, its events, the two ways out and the options button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    state: HistoryUiState,
    onEvent: (HistoryEvent) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    onOptionsClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(header.topBar)

    SyncRecentsSearch(header.field, state.query) { query -> onEvent(HistoryEvent.QueryChanged(query)) }

    var resetTarget by remember { mutableStateOf<HistoryResetTarget?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LibraryUpdateNoticeEffect(
        notice = state.libraryUpdateNotice,
        host = snackbar,
        onCancel = { onEvent(HistoryEvent.LibraryUpdateCancelled) },
        onDismiss = { onEvent(HistoryEvent.LibraryUpdateNoticeShown) },
    )
    val swipe = rememberHistorySwipeRemoval(host = snackbar, onEvent = onEvent)

    Scaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            RecentsTopBar(
                title = stringResource(R.string.recents_title),
                field = header.field,
                scrollBehavior = topBarScroll,
                actions = { onOptionsClick?.let { onClick -> RecentsOptionsButton(onClick = onClick) } },
                overflowItems = overflowItems,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            modeTabs?.invoke()

            SharedRecentsKindChips(
                header = header,
                isLoading = state.isLoading,
                hasNovels = state.hasNovels,
                selected = state.kindFilter,
                onSelect = { filter -> onEvent(HistoryEvent.KindFilterChanged(filter)) },
            )

            // The update runs in the background and reports in its notification, so the indicator does not stay.
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { onEvent(HistoryEvent.LibraryUpdateRequested) },
                modifier = Modifier.weight(1f),
            ) {
                HistoryBody(
                    state = state,
                    actions =
                        HistoryListActions(
                            onEvent = onEvent,
                            onWorkClick = onWorkClick,
                            onChapterClick = onChapterClick,
                            onResetClick = { target -> resetTarget = target },
                            onSwipe = swipe,
                        ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    resetTarget?.let { target ->
        HistoryResetDialog(
            chapterTitle = target.chapterTitle,
            onConfirm = { isWholeSeries ->
                onEvent(
                    if (isWholeSeries) {
                        HistoryEvent.WorkHistoryRemoved(target.work)
                    } else {
                        HistoryEvent.ChapterHistoryRemoved(work = target.work, chapterPath = target.chapterPath)
                    },
                )
                resetTarget = null
            },
            onDismiss = { resetTarget = null },
        )
    }
}

@Composable
private fun HistoryBody(
    state: HistoryUiState,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
) {
    // Loading, the list and the empty screen fade into each other.
    val faded =
        modifier.tachiFadeIn(Triple(first = state.isLoading, second = state.hasError, third = state.items.isEmpty()))

    when {
        state.isLoading -> {
            LoadingState(modifier = faded.fillMaxSize())
        }

        state.hasError -> {
            ErrorState(title = stringResource(R.string.recents_history_error), modifier = faded.fillMaxSize())
        }

        state.items.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_history else R.string.recents_no_results,
                    ),
                modifier = faded.fillMaxSize(),
            )
        }

        else -> {
            HistoryList(state = state, actions = actions, modifier = faded)
        }
    }
}

@Composable
private fun HistoryList(
    state: HistoryUiState,
    actions: HistoryListActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val style =
        remember(key1 = state.isTitleFirst, key2 = state.isRemoveButtonShown, key3 = state.builtAt) {
            HistoryRowStyle(
                isTitleFirst = state.isTitleFirst,
                isUniformCovers = state.isUniformCovers,
                isOutlineOnCovers = state.isOutlineOnCovers,
                isRemoveButtonShown = state.isRemoveButtonShown,
                now = state.builtAt,
            )
        }

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        onLoadMore = { actions.onEvent(HistoryEvent.LoadMore) },
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(HISTORY_LIST_TAG),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        items(items = state.items, key = { item -> item.key }) { item ->
            SwipeableHistoryRow(
                item = item,
                isExpanded = state.isExpanded(item),
                style = style,
                actions = actions,
                modifier = Modifier.animateItem(),
                downloads = state.downloads.forWork(item.work.key),
            )
        }
    }
}
