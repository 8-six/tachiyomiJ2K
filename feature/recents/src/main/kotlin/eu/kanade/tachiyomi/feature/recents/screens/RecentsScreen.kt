package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsSheet
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsTab
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageState
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpdatesViewModel
import eu.kanade.tachiyomi.feature.recents.state.isReadyFor
import eu.kanade.tachiyomi.feature.recents.state.page
import eu.kanade.tachiyomi.feature.recents.state.toHistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.toRecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.toUpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.toUpdatesEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

// A mode that takes longer than this shows its loading state instead of the list of the mode before it.
private const val MAX_WAIT_MILLIS = 400L

/**
 * The Recents tab in the mode [tab] names. The page around the list is one for every mode. Each mode's ViewModel is
 * created when it is first opened and lives as long as the page, so a mode opened again is there at once.
 */
@Suppress("LongParameterList") // The mode, the ways out of the screen and the app's overflow.
@Composable
fun RecentsScreen(
    graph: RecentsGraph,
    tab: RecentsViewTab,
    onTabSelect: (RecentsViewTab) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    onDownloadsClick: () -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    // J2K's footers show another view without making it the one the tab opens.
    onTabJump: (RecentsViewTab) -> Unit = onTabSelect,
) {
    val (state, onEvent) = recentsMode(graph = graph, tab = tab)
    val header = rememberRecentsHeaderState()
    val snackbar = remember { SnackbarHostState() }
    val shownTab = rememberShownTab(tab = tab, state = state, header = header)
    var isOptionsShown by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(tab) {
        onEvent(RecentsPageEvent.Resumed)
        onPauseOrDispose {}
    }

    RecentsPage(
        tab = tab,
        state = state,
        onEvent = onEvent,
        onTabSelect = onTabSelect,
        onDownloadsClick = onDownloadsClick,
        onOptionsClick = { isOptionsShown = true },
        modifier = modifier,
        overflowItems = overflowItems,
        header = header,
        snackbar = snackbar,
    ) {
        RecentsModeSwitcher(tab = shownTab) { shown ->
            RecentsModeList(
                graph = graph,
                tab = shown,
                snackbar = snackbar,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onTabJump = onTabJump,
            )
        }
    }

    if (isOptionsShown) {
        RecentsOptions(graph = graph, tab = tab, onDismiss = { isOptionsShown = false })
    }
}

@Composable
private fun RecentsOptions(
    graph: RecentsGraph,
    tab: RecentsViewTab,
    onDismiss: () -> Unit,
    viewModel: RecentsOptionsViewModel = viewModel { graph.recentsOptionsViewModel },
) {
    val options by viewModel.options.collectAsStateWithLifecycle()

    RecentsOptionsSheet(
        options = options,
        initialTab = tab.optionsTab(),
        onEvent = viewModel::onEvent,
        onDismiss = onDismiss,
    )
}

// The tab whose list shows: the one before stays until the list of the new one is ready.
@Composable
private fun rememberShownTab(
    tab: RecentsViewTab,
    state: RecentsPageState,
    header: RecentsHeaderState,
): RecentsViewTab {
    var shownTab by remember { mutableStateOf(tab) }
    val latestState by rememberUpdatedState(state)

    LaunchedEffect(tab) {
        withTimeoutOrNull(MAX_WAIT_MILLIS) {
            snapshotFlow { latestState.isReadyFor(header.field.text.toString()) }.first { isReady -> isReady }
        }

        shownTab = tab
    }

    return shownTab
}

// The state and events of a mode, in the terms the page shares between modes.
@Composable
private fun recentsMode(
    graph: RecentsGraph,
    tab: RecentsViewTab,
): Pair<RecentsPageState, (RecentsPageEvent) -> Unit> =
    when (tab) {
        RecentsViewTab.GROUPED -> feedMode(graph = graph, isGrouped = true)
        RecentsViewTab.ALL -> feedMode(graph = graph, isGrouped = false)
        RecentsViewTab.HISTORY -> historyMode(graph)
        RecentsViewTab.UPDATES -> updatesMode(graph)
        RecentsViewTab.UPCOMING -> upcomingMode(graph)
    }

@Composable
private fun feedMode(
    graph: RecentsGraph,
    isGrouped: Boolean,
    viewModel: RecentsViewModel = viewModel { graph.recentsViewModel },
): Pair<RecentsPageState, (RecentsPageEvent) -> Unit> {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)
    SideEffect { viewModel.onEvent(RecentsEvent.ModeSet(isGrouped)) }

    return state.page(isGrouped) to { event -> viewModel.onEvent(event.toRecentsEvent()) }
}

@Composable
private fun historyMode(
    graph: RecentsGraph,
    viewModel: HistoryViewModel = viewModel { graph.historyViewModel },
): Pair<RecentsPageState, (RecentsPageEvent) -> Unit> {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)

    return state.page() to { event -> viewModel.onEvent(event.toHistoryEvent()) }
}

@Composable
private fun updatesMode(
    graph: RecentsGraph,
    viewModel: UpdatesViewModel = viewModel { graph.updatesViewModel },
): Pair<RecentsPageState, (RecentsPageEvent) -> Unit> {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)

    return state.page() to { event -> viewModel.onEvent(event.toUpdatesEvent()) }
}

@Composable
private fun upcomingMode(
    graph: RecentsGraph,
    viewModel: UpcomingViewModel = viewModel { graph.upcomingViewModel },
): Pair<RecentsPageState, (RecentsPageEvent) -> Unit> {
    val state by viewModel.state.collectAsStateWithLifecycle()

    return state.page() to { event -> viewModel.onEvent(event.toUpcomingEvent()) }
}

private fun RecentsViewTab.optionsTab(): RecentsOptionsTab =
    when (this) {
        RecentsViewTab.GROUPED, RecentsViewTab.ALL, RecentsViewTab.UPCOMING -> RecentsOptionsTab.GENERAL
        RecentsViewTab.HISTORY -> RecentsOptionsTab.HISTORY
        RecentsViewTab.UPDATES -> RecentsOptionsTab.UPDATES
    }
