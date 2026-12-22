package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsSheet
import eu.kanade.tachiyomi.feature.recents.components.RecentsOptionsTab
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.components.SharedRecentsKindChips
import eu.kanade.tachiyomi.feature.recents.components.SyncRecentsSearch
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel
import java.time.LocalDate

@Suppress("LongParameterList") // Both ViewModels, the way out of the screen and the app's overflow.
@Composable
fun UpcomingScreen(
    viewModel: UpcomingViewModel,
    optionsViewModel: RecentsOptionsViewModel,
    onWorkClick: (WorkKey) -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val options by optionsViewModel.options.collectAsStateWithLifecycle()
    var isOptionsShown by rememberSaveable { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(UpcomingEvent.Resumed)
        onPauseOrDispose {}
    }

    UpcomingContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        modifier = modifier,
        onOptionsClick = { isOptionsShown = true },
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

@Suppress("LongParameterList") // The state, its events, the way out and the top bar's parts.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpcomingContent(
    state: UpcomingUiState,
    onEvent: (UpcomingEvent) -> Unit,
    onWorkClick: (WorkKey) -> Unit,
    modifier: Modifier = Modifier,
    onOptionsClick: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    modeTabs: (@Composable () -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(header.topBar)
    val snackbar = remember { SnackbarHostState() }

    SyncRecentsSearch(header.field, state.query) { query -> onEvent(UpcomingEvent.QueryChanged(query)) }
    LibraryUpdateNoticeEffect(
        notice = state.libraryUpdateNotice,
        host = snackbar,
        onCancel = { onEvent(UpcomingEvent.LibraryUpdateCancelled) },
        onDismiss = { onEvent(UpcomingEvent.LibraryUpdateNoticeShown) },
    )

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
                onSelect = { filter -> onEvent(UpcomingEvent.KindFilterChanged(filter)) },
            )

            // The update runs in the background and reports in its notification, so the indicator does not stay.
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { onEvent(UpcomingEvent.LibraryUpdateRequested) },
                modifier = Modifier.weight(1f),
            ) {
                UpcomingBody(
                    state = state,
                    onEvent = onEvent,
                    onWorkClick = onWorkClick,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Preview
@Composable
private fun UpcomingContentPreview() {
    TachiTheme(dynamicColor = false) {
        UpcomingContent(
            state = UpcomingUiState(today = LocalDate.ofEpochDay(0L), isLoading = false),
            onEvent = {},
            onWorkClick = {},
        )
    }
}
