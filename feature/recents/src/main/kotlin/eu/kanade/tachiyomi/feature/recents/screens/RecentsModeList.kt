package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsGroup
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpdatesViewModel

/** The list of the mode [tab] names, over the ViewModel the page uses for that mode. */
@Suppress("LongParameterList") // The mode, the page's snackbar and the ways out.
@Composable
internal fun RecentsModeList(
    graph: RecentsGraph,
    tab: RecentsViewTab,
    snackbar: SnackbarHostState,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    onTabJump: (RecentsViewTab) -> Unit,
) {
    when (tab) {
        RecentsViewTab.GROUPED, RecentsViewTab.ALL -> {
            FeedList(
                graph = graph,
                snackbar = snackbar,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
                onTabJump = onTabJump,
            )
        }

        RecentsViewTab.HISTORY -> {
            HistoryModeList(
                graph = graph,
                snackbar = snackbar,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
            )
        }

        RecentsViewTab.UPDATES -> {
            UpdatesModeList(
                graph = graph,
                snackbar = snackbar,
                onWorkClick = onWorkClick,
                onChapterClick = onChapterClick,
            )
        }

        RecentsViewTab.UPCOMING -> {
            UpcomingModeList(graph = graph, onWorkClick = onWorkClick)
        }
    }
}

@Suppress("LongParameterList") // The same ways out as the list, plus the footers' jump.
@Composable
private fun FeedList(
    graph: RecentsGraph,
    snackbar: SnackbarHostState,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    onTabJump: (RecentsViewTab) -> Unit,
    viewModel: RecentsViewModel = viewModel { graph.recentsViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)

    RecentsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onChapterClick = onChapterClick,
        snackbar = snackbar,
        onViewAll = { group ->
            onTabJump(if (group == RecentsGroup.NEW_CHAPTERS) RecentsViewTab.UPDATES else RecentsViewTab.HISTORY)
        },
    )
}

@Composable
private fun HistoryModeList(
    graph: RecentsGraph,
    snackbar: SnackbarHostState,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    viewModel: HistoryViewModel = viewModel { graph.historyViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)

    HistoryContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onChapterClick = onChapterClick,
        snackbar = snackbar,
    )
}

@Composable
private fun UpdatesModeList(
    graph: RecentsGraph,
    snackbar: SnackbarHostState,
    onWorkClick: (WorkKey) -> Unit,
    onChapterClick: (RecentsWork, String) -> Unit,
    viewModel: UpdatesViewModel = viewModel { graph.updatesViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)

    UpdatesContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onChapterClick = onChapterClick,
        snackbar = snackbar,
    )
}

@Composable
private fun UpcomingModeList(
    graph: RecentsGraph,
    onWorkClick: (WorkKey) -> Unit,
    viewModel: UpcomingViewModel = viewModel { graph.upcomingViewModel },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    UpcomingContent(state = state, onEvent = viewModel::onEvent, onWorkClick = onWorkClick)
}
