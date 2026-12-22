package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsSheet
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsTab
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.components.SharedRecentsKindChips
import eu.kanade.tachiyomi.feature.recents.components.SyncRecentsSearch
import eu.kanade.tachiyomi.feature.recents.components.UpdatesDayHeader
import eu.kanade.tachiyomi.feature.recents.components.UpdatesRowStyle
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesSection
import eu.kanade.tachiyomi.feature.recents.state.UpdatesUiState
import eu.kanade.tachiyomi.feature.recents.state.UpdatesViewModel
import eu.kanade.tachiyomi.feature.recents.state.forWork
import eu.kanade.tachiyomi.feature.recents.state.isExpanded

@Suppress("LongParameterList") // Both ViewModels, the ways out of the screen and the app's overflow.
@Composable
fun UpdatesScreen(
    viewModel: UpdatesViewModel,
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
        viewModel.onEvent(UpdatesEvent.Resumed)
        onPauseOrDispose {}
    }

    UpdatesContent(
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
            initialTab = RecentsOptionsTab.UPDATES,
            onEvent = optionsViewModel::onEvent,
            onDismiss = { isOptionsShown = false },
        )
    }
}

@Suppress("LongParameterList", "LongMethod") // The state, its events, the two ways out and the options button.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesContent(
    state: UpdatesUiState,
    onEvent: (UpdatesEvent) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    modifier: Modifier = Modifier,
    onOptionsClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(header.topBar)

    SyncRecentsSearch(header.field, state.query) { query -> onEvent(UpdatesEvent.QueryChanged(query)) }

    val snackbar = remember { SnackbarHostState() }
    val swipe = rememberUpdatesReadToggle(host = snackbar, onEvent = onEvent)

    LibraryUpdateNoticeEffect(
        notice = state.libraryUpdateNotice,
        host = snackbar,
        onCancel = { onEvent(UpdatesEvent.LibraryUpdateCancelled) },
        onDismiss = { onEvent(UpdatesEvent.LibraryUpdateNoticeShown) },
    )

    Scaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            RecentsTopBar(
                title = stringResource(R.string.recents_title),
                field = header.field,
                scrollBehavior = topBarScroll,
                actions = {
                    TachiIconButton(
                        icon = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.recents_update_library),
                        onClick = { onEvent(UpdatesEvent.LibraryUpdateRequested) },
                    )
                    onOptionsClick?.let { onClick -> RecentsOptionsButton(onClick = onClick) }
                },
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
                onSelect = { filter -> onEvent(UpdatesEvent.KindFilterChanged(filter)) },
            )

            // The update runs in the background and reports in its notification, so the indicator does not stay.
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { onEvent(UpdatesEvent.LibraryUpdateRequested) },
                modifier = Modifier.weight(1f),
            ) {
                UpdatesBody(
                    state = state,
                    actions =
                        UpdatesListActions(
                            onEvent = onEvent,
                            onWorkClick = onWorkClick,
                            onChapterClick = onChapterClick,
                            onSwipe = swipe,
                        ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun UpdatesBody(
    state: UpdatesUiState,
    actions: UpdatesListActions,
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
            ErrorState(title = stringResource(R.string.recents_updates_error), modifier = faded.fillMaxSize())
        }

        state.sections.isEmpty() -> {
            EmptyState(
                title =
                    stringResource(
                        if (state.query.isBlank()) R.string.recents_no_updates else R.string.recents_no_results,
                    ),
                modifier = faded.fillMaxSize(),
            )
        }

        else -> {
            UpdatesList(state = state, actions = actions, modifier = faded)
        }
    }
}

@Composable
private fun UpdatesList(
    state: UpdatesUiState,
    actions: UpdatesListActions,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val style =
        UpdatesRowStyle(
            isTitleFirst = state.isTitleFirst,
            isUniformCovers = state.isUniformCovers,
            isOutlineOnCovers = state.isOutlineOnCovers,
            isUpdatedTimeShown = state.isUpdatedTimeShown,
            isSortedByFetch = state.isSortedByFetch,
            now = state.builtAt,
        )

    RecentsLoadMoreEffect(
        listState = listState,
        hasMore = state.hasMore,
        onLoadMore = { actions.onEvent(UpdatesEvent.LoadMore) },
    )

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
    ) {
        state.sections.forEachIndexed { index, section ->
            updatesSection(
                section = section,
                state = state,
                style = style,
                actions = actions,
                isFirst = index == 0,
            )
        }
    }
}

@Suppress("LongParameterList") // The section, the whole state, its style, its actions and its position.
private fun LazyListScope.updatesSection(
    section: UpdatesSection,
    state: UpdatesUiState,
    style: UpdatesRowStyle,
    actions: UpdatesListActions,
    isFirst: Boolean,
) {
    item(key = "day|${section.day}", contentType = "day") {
        UpdatesDayHeader(
            day = section.day,
            seriesCount = section.seriesCount,
            now = style.now,
            modifier = Modifier.animateItem(),
            lastUpdatedAt = state.lastUpdatedAt,
            isFirst = isFirst,
        )
    }

    items(items = section.items, key = { item -> item.key }, contentType = { "update" }) { item ->
        SwipeableUpdatesRow(
            item = item,
            isExpanded = state.isExpanded(item),
            style = style,
            actions = actions,
            modifier = Modifier.animateItem(),
            downloads = state.downloads.forWork(item.work.key),
        )
    }
}
