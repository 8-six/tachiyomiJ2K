package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogRequest
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceFilterSheet
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryActions
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryList
import eu.kanade.tachiyomi.feature.browse.components.SourceLoadError
import eu.kanade.tachiyomi.feature.browse.components.SourceModeToolbar
import eu.kanade.tachiyomi.feature.browse.components.SourceNoticeEffect
import eu.kanade.tachiyomi.feature.browse.components.SourceRemoveDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceResults
import eu.kanade.tachiyomi.feature.browse.components.SourceSaveSearchDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceTopBar
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceViewModel
import kotlinx.coroutines.flow.mapNotNull

const val SOURCE_SCREEN_TAG = "source_screen"

// Room under the results for J2K's floating Popular, Latest and Filter buttons.
private val ToolbarRoom = 88.dp

// A snackbar brings 12 dp of its own.
private val SnackbarOverToolbar = 76.dp

/**
 * J2K's BrowseSourceController: one source's Popular, Latest and search, with filters and the search history.
 * [onWebViewClick] opens the source's site; a failed page loads again once when the screen shows after it.
 */
@Suppress("LongParameterList") // One callback per destination the screen leaves for.
@Composable
fun SourceScreen(
    viewModel: SourceViewModel,
    onBack: () -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onSettingsClick: () -> Unit,
    onWebViewClick: (url: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnEntryClick by rememberUpdatedState(onEntryClick)
    val latestOnWebViewClick by rememberUpdatedState(onWebViewClick)

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(SourceEvent.Resumed)
        onPauseOrDispose {}
    }

    // The work is stored before it opens, so its details find it; the screen opens it once.
    LaunchedEffect(viewModel) {
        viewModel.state
            .mapNotNull { current -> current.openedEntry }
            .collect { key ->
                viewModel.onEvent(SourceEvent.EntryOpened)
                latestOnEntryClick(key)
            }
    }

    SourceContent(
        state = state,
        onEvent = { event ->
            viewModel.onEvent(event)

            if (event == SourceEvent.WebViewOpened) state.webUrl?.let(latestOnWebViewClick)
        },
        onBack = onBack,
        onSettingsClick = onSettingsClick,
        modifier = modifier,
    )
}

@Composable
fun SourceContent(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }

    state.notice?.let { notice ->
        SourceNoticeEffect(
            notice = notice,
            snackbar = snackbar,
            onShow = { onEvent(SourceEvent.NoticeShown) },
            onUndo = { onEvent(SourceEvent.RemovalUndone) },
            removals = state.removals,
        )
    }

    TachiScaffold(
        modifier = modifier.testTag(SOURCE_SCREEN_TAG),
        topBar = {
            SourceTopBar(state = state, onEvent = onEvent, onBack = onBack, onSettingsClick = onSettingsClick)
        },
        snackbarHost = {
            TachiSnackbarHost(
                hostState = snackbar,
                modifier = Modifier.padding(bottom = if (state.hasToolbar) SnackbarOverToolbar else 0.dp),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            SourceBody(state = state, onEvent = onEvent, padding = padding)

            if (state.hasToolbar) {
                ModeToolbar(state = state, onEvent = onEvent)
            }
        }
    }

    SourceOverlays(state = state, onEvent = onEvent)
}

private val SourceUiState.hasToolbar: Boolean get() = !isOpening && !isUnavailable && !isHistoryShown

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.ModeToolbar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
) {
    SourceModeToolbar(
        state = state,
        onEvent = onEvent,
        modifier =
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .offset(y = -FloatingToolbarDefaults.ScreenOffset),
    )
}

@Composable
private fun SourceBody(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    padding: PaddingValues,
) {
    val fill = Modifier.padding(padding).fillMaxSize()
    val load = state.load
    val hasResults =
        state.catalog
            ?.entries
            .orEmpty()
            .isNotEmpty()

    when {
        // A source's pages come over the network: the loader is there from the first frame, as J2K shows it, and it
        // is the same one while the source opens and while a page loads.
        state.isOpening -> {
            LoadingState(modifier = fill, label = stringResource(R.string.source_loading))
        }

        state.isUnavailable -> {
            EmptyState(title = stringResource(R.string.source_unavailable), modifier = fill)
        }

        state.isHistoryShown -> {
            SourceHistoryList(
                history = state.history,
                actions =
                    remember(onEvent) {
                        SourceHistoryActions(
                            onClick = { entry -> onEvent(SourceEvent.HistoryEntryClicked(entry)) },
                            onRemove = { entry -> onEvent(SourceEvent.HistoryEntryRemoved(entry)) },
                            onClear = { onEvent(SourceEvent.HistoryCleared) },
                        )
                    },
                contentPadding = padding,
            )
        }

        hasResults -> {
            SourceResults(state = state, onEvent = onEvent, contentPadding = padding.withToolbarRoom())
        }

        load is CatalogLoad.Failed -> {
            SourceLoadError(
                failed = load,
                onRetry = { onEvent(SourceEvent.RetryRequested) },
                onOpenWebView = state.webUrl?.let { { onEvent(SourceEvent.WebViewOpened) } },
                modifier = fill,
            )
        }

        state.isEndOfList -> {
            EmptyState(
                title = stringResource(R.string.source_no_results),
                modifier = fill,
                icon = Icons.Default.Search,
            )
        }

        else -> {
            LoadingState(modifier = fill, label = stringResource(R.string.source_loading))
        }
    }
}

@Composable
private fun SourceOverlays(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
) {
    if (state.draftFilters != null) SourceFilterSheet(state = state, onEvent = onEvent)

    if (state.saveDraft != null) SourceSaveSearchDialog(onEvent = onEvent)

    state.removal?.let { item ->
        SourceRemoveDialog(
            item = item,
            onConfirm = { onEvent(SourceEvent.RemovalConfirmed) },
            onDismiss = { onEvent(SourceEvent.RemovalDismissed) },
        )
    }

    state.categoryPick?.let { pick ->
        SourceCategoryDialog(
            pick = pick,
            onPick = { names -> onEvent(SourceEvent.CategoriesPicked(names)) },
            onDismiss = { onEvent(SourceEvent.CategoryPickDismissed) },
        )
    }
}

@Composable
@ReadOnlyComposable
private fun PaddingValues.withToolbarRoom(): PaddingValues {
    val direction = LocalLayoutDirection.current

    return PaddingValues(
        start = calculateStartPadding(direction),
        top = calculateTopPadding(),
        end = calculateEndPadding(direction),
        bottom = calculateBottomPadding() + ToolbarRoom,
    )
}

@Preview
@Composable
private fun SourceContentPreview() {
    val entries =
        listOf("Blue Period", "Frieren", "Dandadan", "Kaiju No. 8").mapIndexed { index, title ->
            CatalogEntry(
                item =
                    CatalogItem(
                        key = WorkKey(sourceId = 1L, path = "/$title"),
                        title = title,
                        kind = MediaKind.MANGA,
                    ),
                isInLibrary = index == 1,
            )
        }

    TachiTheme(dynamicColor = false) {
        SourceContent(
            state =
                SourceUiState(
                    title = "MangaDex",
                    isOpening = false,
                    hasLatest = true,
                    catalog =
                        CatalogState(
                            request = CatalogRequest(sourceId = 1L, kind = MediaKind.MANGA),
                            entries = entries,
                            loadedPage = 1,
                        ),
                ),
            onEvent = {},
            onBack = {},
            onSettingsClick = {},
        )
    }
}
