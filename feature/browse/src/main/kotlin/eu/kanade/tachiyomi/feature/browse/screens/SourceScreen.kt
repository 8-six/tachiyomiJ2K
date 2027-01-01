package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.ShareTextEffect
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchPageScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionReveal
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.changeTo
import eu.kanade.tachiyomi.core.ui.components.rememberSelectionRoom
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogRequest
import eu.kanade.tachiyomi.domain.catalog.CatalogState
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.components.SourceCategorySheet
import eu.kanade.tachiyomi.feature.browse.components.SourceFilterSheet
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryActions
import eu.kanade.tachiyomi.feature.browse.components.SourceHistoryList
import eu.kanade.tachiyomi.feature.browse.components.SourceLoadError
import eu.kanade.tachiyomi.feature.browse.components.SourceModeToolbar
import eu.kanade.tachiyomi.feature.browse.components.SourceNoticeEffect
import eu.kanade.tachiyomi.feature.browse.components.SourceRemovePicksDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceResults
import eu.kanade.tachiyomi.feature.browse.components.SourceSaveSearchDialog
import eu.kanade.tachiyomi.feature.browse.components.SourceSearch
import eu.kanade.tachiyomi.feature.browse.components.SourceSelectionActions
import eu.kanade.tachiyomi.feature.browse.components.SourceTitleActions
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.SourceViewModel
import eu.kanade.tachiyomi.feature.browse.state.isSelecting
import kotlinx.coroutines.flow.mapNotNull
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_SCREEN_TAG = "source_screen"

// Room under the results for the floating switch of lists.
private val ToolbarRoom = 88.dp
private val ToolbarMargin = 16.dp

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

    ShareTextEffect(text = state.shareText, onDone = { onEvent(SourceEvent.ShareHandled) })

    TachiSearchPageScaffold(
        title = state.title,
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        card = { place ->
            if (!state.isUnavailable) SourceSearch(state = state, onEvent = onEvent, modifier = place)
        },
        modifier = modifier.testTag(SOURCE_SCREEN_TAG),
        actions = { SourceTitleActions(state = state, onEvent = onEvent, onSettingsClick = onSettingsClick) },
        bottomBar = {
            TachiSelectionReveal(selection = state.takeIf { it.isSelecting }) { shown ->
                SourceSelectionActions(state = shown, onEvent = onEvent)
            }
        },
        snackbarHost = {
            TachiSnackbarHost(
                hostState = snackbar,
                modifier = Modifier.padding(bottom = if (state.hasToolbar) SnackbarOverToolbar else 0.dp),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            SourceBody(state = state, onEvent = onEvent, padding = listPadding(state = state, scaffold = padding))
            ModeToolbar(state = state, onEvent = onEvent)
        }
    }

    BackHandler(enabled = state.isSelecting) { onEvent(SourceEvent.SelectionCleared) }
    SourceOverlays(state = state, onEvent = onEvent)
}

// What floats over the end of the list: the switch of lists, or the bar of a selection, which covers the page, so the
// results do not move as it comes and goes.
@Composable
private fun listPadding(
    state: SourceUiState,
    scaffold: PaddingValues,
): PaddingValues {
    val direction = LocalLayoutDirection.current
    val room by rememberSelectionRoom(state.isSelecting, scaffoldBottom = scaffold.calculateBottomPadding())
    val toolbar = if (state.hasLatest && state.entries.isNotEmpty()) ToolbarRoom else 0.dp

    return PaddingValues(
        start = scaffold.calculateStartPadding(direction),
        top = scaffold.calculateTopPadding(),
        end = scaffold.calculateEndPadding(direction),
        bottom =
            ScaffoldDefaults.contentWindowInsets.asPaddingValues().calculateBottomPadding() +
                maxOf(a = room, b = toolbar),
    )
}

// A source with one list has nothing to switch.
private val SourceUiState.hasToolbar: Boolean
    get() = hasLatest && !isOpening && !isUnavailable && !isHistoryShown && !isSelecting

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.ModeToolbar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
) {
    val isReduced = LocalReduceMotion.current
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()

    AnimatedVisibility(
        visible = state.hasToolbar,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter =
            fadeIn(fade) + if (isReduced) EnterTransition.None else slideInVertically(slide) { height -> height },
        exit = fadeOut(fade) + if (isReduced) ExitTransition.None else slideOutVertically(slide) { height -> height },
    ) {
        SourceModeToolbar(
            state = state,
            onEvent = onEvent,
            // The room keeps the bar's shadow whole while it slides.
            modifier = Modifier.navigationBarsPadding().padding(scaled(ToolbarMargin)),
        )
    }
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
            SourceResults(
                state = state,
                onEvent = onEvent,
                contentPadding = padding,
            )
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

    if (state.removal.isNotEmpty()) {
        SourceRemovePicksDialog(
            count = state.removal.size,
            onConfirm = { onEvent(SourceEvent.RemovalConfirmed) },
            onDismiss = { onEvent(SourceEvent.RemovalDismissed) },
        )
    }

    state.categoryPick?.let { pick ->
        SourceCategorySheet(
            pick = pick,
            onPick = { states -> onEvent(SourceEvent.CategoriesPicked(pick.picks.changeTo(states))) },
            onDismiss = { onEvent(SourceEvent.CategoryPickDismissed) },
        )
    }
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
