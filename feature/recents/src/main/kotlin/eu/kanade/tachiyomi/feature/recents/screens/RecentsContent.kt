package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsQueueStrip
import eu.kanade.tachiyomi.feature.recents.components.RecentsRowActions
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentsContent(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
    links: RecentsLinks,
    modifier: Modifier = Modifier,
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pullState = rememberPullToRefreshState()
    val snackbar = remember { SnackbarHostState() }
    val readToggle = rememberReadToggle(host = snackbar, onEvent = onEvent)
    val actions =
        remember(onEvent, links, readToggle) {
            RecentsRowActions(onEvent = onEvent, links = links, onReadToggle = readToggle)
        }

    var stripHeight by remember { mutableIntStateOf(0) }
    val stripRoom = if (state.queue == null) 0.dp else with(LocalDensity.current) { stripHeight.toDp() }

    LibraryUpdateNoticeEffect(notice = state.libraryUpdateNotice, host = snackbar, onEvent = onEvent)

    TachiScaffold(
        // The pull goes outside the bar's scroll, so the title comes back before the indicator does.
        modifier =
            modifier
                .updatePull(pullState = pullState, onEvent = onEvent)
                .nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { RecentsTopBar(state = state, onEvent = onEvent, links = links, scrollBehavior = topBarScroll) },
        snackbarHost = {
            TachiSnackbarHost(
                hostState = snackbar,
                modifier = Modifier.bottomBarPadding().padding(bottom = stripRoom),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            RecentsBody(state = state, actions = actions, bottomRoom = stripRoom)
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = false,
                modifier = Modifier.align(Alignment.TopCenter),
            )

            QueueStrip(
                queue = state.queue,
                onOpen = links.onDownloads,
                onHeightChange = { height -> stripHeight = height },
            )
        }
    }
}

// The update runs in the background and reports in its notification, so the indicator does not stay.
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.updatePull(
    pullState: PullToRefreshState,
    onEvent: (RecentsEvent) -> Unit,
): Modifier =
    pullToRefresh(
        isRefreshing = false,
        state = pullState,
        onRefresh = { onEvent(RecentsEvent.LibraryUpdateRequested) },
    )

@Composable
private fun RecentsBody(
    state: RecentsUiState,
    actions: RecentsRowActions,
    bottomRoom: Dp,
    modifier: Modifier = Modifier,
) {
    val place = modifier.fillMaxSize().bottomBarPadding()
    val isCut = state.query.isNotBlank() || state.isFiltered

    when {
        state.isLoading -> {
            DelayedLoadingState(modifier = place)
        }

        state.hasError -> {
            ErrorState(title = stringResource(R.string.recents_error), modifier = place)
        }

        state.isEmpty && state.hasMore -> {
            RecentsLoadMoreOnEmptyEffect(
                readLimit = state.readLimit,
                onLoadMore = { actions.onEvent(RecentsEvent.LoadMore) },
            )
            DelayedLoadingState(modifier = place)
        }

        state.isEmpty -> {
            EmptyState(
                title = stringResource(if (isCut) R.string.recents_no_results else R.string.recents_empty),
                icon = if (isCut) Icons.Default.Search else Icons.Outlined.Info,
                modifier = place,
            )
        }

        else -> {
            RecentsList(state = state, actions = actions, bottomRoom = bottomRoom, modifier = modifier)
        }
    }
}

@Composable
private fun BoxScope.QueueStrip(
    queue: RecentsQueue?,
    onOpen: () -> Unit,
    onHeightChange: (Int) -> Unit,
) {
    // What it said last, for as long as it slides away.
    var last by remember { mutableStateOf(queue) }
    val isReduced = LocalReduceMotion.current
    val motion = MaterialTheme.motionScheme

    if (queue != null) last = queue

    AnimatedVisibility(
        visible = queue != null,
        modifier = Modifier.align(Alignment.BottomCenter).bottomBarPadding(),
        enter = if (isReduced) EnterTransition.None else slideInVertically(motion.defaultSpatialSpec()) { it },
        exit = if (isReduced) ExitTransition.None else slideOutVertically(motion.defaultSpatialSpec()) { it },
    ) {
        last?.let { shown ->
            RecentsQueueStrip(
                queue = shown,
                onOpen = onOpen,
                modifier = Modifier.onSizeChanged { size -> if (size.height > 0) onHeightChange(size.height) },
            )
        }
    }
}

@Preview
@Composable
private fun RecentsContentPreview() {
    TachiTheme(dynamicColor = false) {
        RecentsContent(
            state = RecentsUiState(today = LocalDate.ofEpochDay(0), isLoading = false),
            onEvent = {},
            links = RecentsLinks(),
        )
    }
}
