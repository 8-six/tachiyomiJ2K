package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsModeTabs
import eu.kanade.tachiyomi.feature.recents.components.RecentsTopBar
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.components.SharedRecentsKindChips
import eu.kanade.tachiyomi.feature.recents.components.SyncRecentsSearch
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.state.RecentsKindFilter
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsPageState

/** The title, search card and chips every Recents mode sits under; [content] is the list of the mode. */
@Suppress("LongParameterList") // The mode's state and events, the page's own state and the ways out.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecentsPage(
    tab: RecentsViewTab,
    state: RecentsPageState,
    onEvent: (RecentsPageEvent) -> Unit,
    onTabSelect: (RecentsViewTab) -> Unit,
    onDownloadsClick: () -> Unit,
    onOptionsClick: () -> Unit,
    modifier: Modifier = Modifier,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    header: RecentsHeaderState = rememberRecentsHeaderState(),
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable () -> Unit,
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(header.topBar)

    SyncRecentsSearch(tab = tab, field = header.field, query = state.query) { query ->
        onEvent(RecentsPageEvent.QueryChanged(query))
    }

    LibraryUpdateNoticeEffect(notice = state.libraryUpdateNotice, host = snackbar, onEvent = onEvent)

    TachiScaffold(
        modifier = modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            RecentsTopBar(
                title = stringResource(R.string.recents_title),
                field = header.field,
                scrollBehavior = topBarScroll,
                actions = {
                    RecentsDownloadsButton(onClick = onDownloadsClick)
                    RecentsOptionsButton(onClick = onOptionsClick)
                },
                onLibraryUpdate = { onEvent(RecentsPageEvent.LibraryUpdateRequested) },
                overflowItems = overflowItems,
            )
        },
        snackbarHost = { TachiSnackbarHost(snackbar, modifier = Modifier.bottomBarPadding()) },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            RecentsModeTabs(selected = tab, onSelect = onTabSelect, scroll = header.tabsScroll)
            SharedRecentsKindChips(
                header = header,
                isLoading = state.isLoading,
                hasNovels = state.hasNovels,
                selected = state.kindFilter,
                onSelect = { filter -> onEvent(RecentsPageEvent.KindFilterChanged(filter)) },
            )

            // The update runs in the background and reports in its notification, so the indicator does not stay.
            PullToRefreshBox(
                isRefreshing = false,
                onRefresh = { onEvent(RecentsPageEvent.LibraryUpdateRequested) },
                modifier = Modifier.weight(1f).fillMaxSize(),
            ) {
                content()
            }
        }
    }
}

@Preview
@Composable
private fun RecentsPagePreview() {
    TachiTheme(dynamicColor = false) {
        RecentsPage(
            tab = RecentsViewTab.GROUPED,
            state =
                RecentsPageState(
                    isLoading = false,
                    hasError = false,
                    query = "",
                    kindFilter = RecentsKindFilter.ALL,
                    hasNovels = true,
                    libraryUpdateNotice = null,
                ),
            onEvent = {},
            onTabSelect = {},
            onDownloadsClick = {},
            onOptionsClick = {},
        ) {}
    }
}
