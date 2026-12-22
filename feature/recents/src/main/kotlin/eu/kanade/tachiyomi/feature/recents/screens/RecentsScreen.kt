package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import eu.kanade.tachiyomi.feature.recents.components.RecentsGroupHeader
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsSheet
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsTab
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.components.SharedRecentsKindChips
import eu.kanade.tachiyomi.feature.recents.components.SyncRecentsSearch
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowBody
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadButtons
import eu.kanade.tachiyomi.feature.recents.state.RecentsEntry
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsSection
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsWorkDownloads
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.downloadChapter
import eu.kanade.tachiyomi.feature.recents.state.forWork

const val RECENTS_LIST_TAG = "recents_list"

/** The Recents tab; [isGrouped] picks J2K's grouped view or its flat "All" list. */
@Suppress("LongParameterList") // Both ViewModels, the mode and the ways out of the screen.
@Composable
fun RecentsScreen(
    viewModel: RecentsViewModel,
    optionsViewModel: RecentsOptionsViewModel,
    isGrouped: Boolean,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    onDownloadsClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by optionsViewModel.options.collectAsStateWithLifecycle()
    var isOptionsShown by rememberSaveable { mutableStateOf(false) }

    SideEffect { viewModel.onEvent(RecentsEvent.ModeSet(isGrouped)) }

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(RecentsEvent.Resumed)
        onPauseOrDispose {}
    }

    RecentsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onChapterClick = onChapterClick,
        modifier = modifier,
        onOptionsClick = { isOptionsShown = true },
        onDownloadsClick = onDownloadsClick,
        overflowItems = overflowItems,
        modeTabs = modeTabs,
        header = header,
    )

    if (isOptionsShown) {
        RecentsOptionsSheet(
            options = options,
            initialTab = RecentsOptionsTab.GENERAL,
            onEvent = optionsViewModel::onEvent,
            onDismiss = { isOptionsShown = false },
        )
    }
}

@Suppress("LongParameterList", "LongMethod") // The state, its events, the ways out and the top bar buttons.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsContent(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    onOptionsClick: (() -> Unit)? = null,
    onDownloadsClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(header.topBar)

    SyncRecentsSearch(header.field, state.query) { query -> onEvent(RecentsEvent.QueryChanged(query)) }

    var resetTarget by remember { mutableStateOf<HistoryResetTarget?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LibraryUpdateNoticeEffect(
        notice = state.libraryUpdateNotice,
        host = snackbar,
        onCancel = { onEvent(RecentsEvent.LibraryUpdateCancelled) },
        onDismiss = { onEvent(RecentsEvent.LibraryUpdateNoticeShown) },
    )
    val historyEvents = remember(onEvent) { { event: HistoryEvent -> onEvent(RecentsEvent.HistoryChanged(event)) } }
    val actions =
        rememberRecentsListActions(
            host = snackbar,
            onEvent = onEvent,
            onWorkClick = onWorkClick,
            onChapterClick = onChapterClick,
            onResetClick = { target -> resetTarget = target },
        )

    Scaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            RecentsTopBar(
                title = stringResource(R.string.recents_title),
                field = header.field,
                scrollBehavior = topBarScroll,
                actions = { RecentsTopBarButtons(onDownloads = onDownloadsClick, onOptions = onOptionsClick) },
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
                onSelect = { filter -> onEvent(RecentsEvent.KindFilterChanged(filter)) },
            )

            // The update runs in the background and reports in its notification, so the indicator does not stay.
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { onEvent(RecentsEvent.LibraryUpdateRequested) },
                modifier = Modifier.weight(1f),
            ) {
                RecentsBody(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    resetTarget?.let { target ->
        HistoryResetDialog(
            chapterTitle = target.chapterTitle,
            onConfirm = { isWholeSeries ->
                historyEvents(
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

// Reading rows send History events and the other rows Updates events; the ViewModel takes both.
@Composable
private fun rememberRecentsListActions(
    host: SnackbarHostState,
    onEvent: (RecentsEvent) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    onResetClick: (HistoryResetTarget) -> Unit,
): RecentsListActions {
    val historyEvents = remember(onEvent) { { event: HistoryEvent -> onEvent(RecentsEvent.HistoryChanged(event)) } }
    val updatesEvents = remember(onEvent) { { event: UpdatesEvent -> onEvent(RecentsEvent.UpdatesChanged(event)) } }
    val historySwipe = rememberHistorySwipeRemoval(host = host, onEvent = historyEvents)
    val readToggle = rememberUpdatesReadToggle(host = host, onEvent = updatesEvents)

    return RecentsListActions(
        history =
            HistoryListActions(
                onEvent = historyEvents,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onResetClick = onResetClick,
                onSwipe = historySwipe,
            ),
        updates =
            UpdatesListActions(
                onEvent = updatesEvents,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onSwipe = readToggle,
            ),
        onLoadMore = { onEvent(RecentsEvent.LoadMore) },
    )
}

@Composable
private fun RecentsBody(
    state: RecentsUiState,
    actions: RecentsListActions,
    modifier: Modifier = Modifier,
) {
    // Loading, the list and the empty screen fade into each other.
    val faded =
        modifier.tachiFadeIn(Triple(first = state.isLoading, second = state.hasError, third = state.sections.isEmpty()))

    when {
        state.isLoading -> {
            LoadingState(modifier = faded.fillMaxSize())
        }

        state.hasError -> {
            ErrorState(title = stringResource(R.string.recents_error), modifier = faded.fillMaxSize())
        }

        state.sections.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_recents else R.string.recents_no_results,
                    ),
                modifier = faded.fillMaxSize(),
            )
        }

        else -> {
            RecentsList(state = state, actions = actions, modifier = faded)
        }
    }
}

@Composable
private fun RecentsList(
    state: RecentsUiState,
    actions: RecentsListActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val styles =
        RecentsRowStyles(
            history =
                HistoryRowStyle(
                    isTitleFirst = state.isTitleFirst,
                    isUniformCovers = state.isUniformCovers,
                    isOutlineOnCovers = state.isOutlineOnCovers,
                    isRemoveButtonShown = state.isRemoveButtonShown,
                    now = state.builtAt,
                    areExtrasShown = false,
                ),
            updates =
                UpdatesRowStyle(
                    isTitleFirst = state.isTitleFirst,
                    isUniformCovers = state.isUniformCovers,
                    isOutlineOnCovers = state.isOutlineOnCovers,
                    isUpdatedTimeShown = true,
                    isSortedByFetch = false,
                    now = state.builtAt,
                ),
        )

    RecentsLoadMoreEffect(listState = listState, hasMore = state.hasMore, onLoadMore = actions.onLoadMore)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(RECENTS_LIST_TAG),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        state.sections.forEach { section ->
            recentsSection(section = section, styles = styles, downloads = state.downloads, actions = actions)
        }
    }
}

private fun LazyListScope.recentsSection(
    section: RecentsSection,
    styles: RecentsRowStyles,
    downloads: RecentsDownloadButtons,
    actions: RecentsListActions,
) {
    section.group?.let { group ->
        item(key = "group|$group", contentType = "group") {
            RecentsGroupHeader(group = group, modifier = Modifier.animateItem())
        }
    }

    items(items = section.entries, key = { entry -> entry.key }, contentType = { entry -> entry::class }) { entry ->
        RecentsEntryRow(
            entry = entry,
            styles = styles,
            downloads = downloads.forWork(entry.downloadChapter().work),
            actions = actions,
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun RecentsEntryRow(
    entry: RecentsEntry,
    styles: RecentsRowStyles,
    downloads: RecentsWorkDownloads,
    actions: RecentsListActions,
    modifier: Modifier = Modifier,
) {
    when (entry) {
        is RecentsEntry.Reading -> {
            SwipeableHistoryRow(
                item = entry.item,
                isExpanded = false,
                style = styles.history,
                actions = actions.history,
                modifier = modifier,
                downloads = downloads,
            )
        }

        is RecentsEntry.NewChapter -> {
            SwipeableUpdatesRow(
                item = entry.item,
                isExpanded = false,
                style = styles.updates,
                actions = actions.updates,
                modifier = modifier,
                body = UpdatesRowBody.FetchedAndUpdated,
                downloads = downloads,
            )
        }

        is RecentsEntry.Addition -> {
            SwipeableUpdatesRow(
                item = entry.item,
                isExpanded = false,
                style = styles.updates,
                actions = actions.updates,
                modifier = modifier,
                body = UpdatesRowBody.Added(entry.dateAdded),
                downloads = downloads,
            )
        }
    }
}
