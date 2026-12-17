package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogRequest
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceFilterSheet
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryList
import eu.kanade.tachiyomi.feature.browse.components.SourceModeToolbar
import eu.kanade.tachiyomi.feature.browse.components.SourceRemoveDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceResults
import eu.kanade.tachiyomi.feature.browse.components.SourceSaveSearchDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceTopBar
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceNotice
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceViewModel
import kotlinx.coroutines.flow.mapNotNull

const val SOURCE_SCREEN_TAG = "source_screen"

// Room under the results for J2K's floating Popular, Latest and Filter buttons.
private val ToolbarRoom = 88.dp

/** J2K's BrowseSourceController: one source's Popular, Latest and search, with filters and the search history. */
@Composable
fun SourceScreen(
    viewModel: SourceViewModel,
    onBack: () -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnEntryClick by rememberUpdatedState(onEntryClick)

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
        onEvent = viewModel::onEvent,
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

    state.notice?.let { notice -> NoticeEffect(notice = notice, snackbar = snackbar, onEvent = onEvent) }
    BackHandler(enabled = state.isSearchOpen) { onEvent(SourceEvent.SearchClosed) }

    Scaffold(
        modifier = modifier.testTag(SOURCE_SCREEN_TAG),
        topBar = {
            SourceTopBar(state = state, onEvent = onEvent, onBack = onBack, onSettingsClick = onSettingsClick)
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            SourceBody(state = state, onEvent = onEvent, padding = padding)

            if (!state.isOpening && !state.isUnavailable && !state.isHistoryShown) {
                ModeToolbar(state = state, onEvent = onEvent)
            }
        }
    }

    SourceOverlays(state = state, onEvent = onEvent)
}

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
        state.isOpening -> {
            LoadingState(modifier = fill)
        }

        state.isUnavailable -> {
            EmptyState(title = stringResource(R.string.source_unavailable), modifier = fill)
        }

        state.isHistoryShown -> {
            SourceHistoryList(history = state.history, onEvent = onEvent, contentPadding = padding)
        }

        hasResults -> {
            SourceResults(state = state, onEvent = onEvent, contentPadding = padding.withToolbarRoom())
        }

        load is CatalogLoad.Failed -> {
            ErrorState(
                title = stringResource(R.string.source_load_failed),
                message = load.message.ifBlank { null },
                retryLabel = stringResource(R.string.source_retry),
                onRetry = { onEvent(SourceEvent.RetryRequested) },
                modifier = fill,
            )
        }

        state.isEndOfList -> {
            EmptyState(title = stringResource(R.string.source_no_results), modifier = fill)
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

    state.removal?.let { item -> SourceRemoveDialog(item = item, onEvent = onEvent) }

    state.categoryPick?.let { pick -> SourceCategoryDialog(pick = pick, onEvent = onEvent) }
}

@Composable
private fun NoticeEffect(
    notice: SourceNotice,
    snackbar: SnackbarHostState,
    onEvent: (SourceEvent) -> Unit,
) {
    val resources = LocalResources.current
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(notice) {
        latestOnEvent(SourceEvent.NoticeShown)

        val message =
            when (notice) {
                SourceNotice.ADDED -> R.string.source_added
                SourceNotice.REMOVED -> R.string.source_removed
                SourceNotice.SOME_FILTERS_NOT_APPLIED -> R.string.source_some_filters
                SourceNotice.NO_FILTERS_APPLIED -> R.string.source_no_filters
            }

        val action = resources.getString(R.string.browse_undo).takeIf { notice == SourceNotice.REMOVED }
        val result =
            snackbar.showSnackbar(
                message = resources.getString(message),
                actionLabel = action,
                duration = SnackbarDuration.Short,
            )

        if (result == SnackbarResult.ActionPerformed) latestOnEvent(SourceEvent.RemovalUndone)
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
