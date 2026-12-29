package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSegmentedButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionReveal
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionActions
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionTopBar
import eu.kanade.tachiyomi.feature.library.components.iconRes
import eu.kanade.tachiyomi.feature.library.components.libraryHopperScrollBehavior
import eu.kanade.tachiyomi.feature.library.components.rememberLibraryScroller
import eu.kanade.tachiyomi.feature.library.state.HopperHiding
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's filtered library: the works of [scope] and [query] under [title], with its own [viewModel]. */
@Suppress("LongParameterList") // The view model, what it shows and the screens it opens.
@Composable
fun FilteredLibraryScreen(
    viewModel: LibraryViewModel,
    title: String,
    scope: LibraryScope,
    query: String,
    onEntryClick: (WorkKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: (MediaKind) -> Unit = {},
    onLibrarySettings: () -> Unit = {},
    onMigrate: (List<WorkKey>) -> Unit = {},
    onStartReading: (WorkKey) -> Unit = onEntryClick,
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SideEffect(scope, query) { viewModel.onEvent(LibraryEvent.ScopeOpened(scope = scope, query = query)) }

    LibraryShownEffect(viewModel.visibility)

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(LibraryEvent.Resumed)
        onPauseOrDispose {}
    }

    FilteredLibraryContent(
        state = state,
        title = title,
        onEvent =
            libraryNavigation(
                send = viewModel::onEvent,
                onEditCategories = { onEditCategories(state.selectedKind) },
                onLibrarySettings = onLibrarySettings,
                onMigrate = onMigrate,
                onStartReading = onStartReading,
            ),
        onEntryClick = onEntryClick,
        onBack = onBack,
        modifier = modifier,
        readingTransitionKey = readingTransitionKey,
    )
}

/**
 * The library's list in J2K's filtered shell: a plain bar with "Group by" and "Display options", no filter drawer, no
 * search and no pull to refresh.
 */
@Suppress("LongParameterList", "LongMethod") // The Scaffold slots and the navigation callbacks are stable inputs.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FilteredLibraryContent(
    state: LibraryUiState,
    title: String,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    var shownSheet by rememberSaveable { mutableStateOf(LibrarySheet.NONE) }
    val scroller = rememberLibraryScroller()
    val hopperState = rememberLibraryHopperState(state = state, scroller = scroller)
    val hopper = hopperState.sections?.takeIf { state.display.hopperHiding != HopperHiding.ALWAYS }
    val hopperScroll = libraryHopperScrollBehavior()
    val isHopperHiding = state.display.hopperHiding == HopperHiding.WHILE_SCROLLING
    val sortSheet = rememberLibrarySortSheetTarget()
    val moves = rememberLibraryMoveEvents(state = state, onEvent = onEvent)

    TachiScaffold(
        modifier = if (isHopperHiding) modifier.nestedScroll(hopperScroll) else modifier,
        topBar = {
            FilteredLibraryTopBar(
                state = state,
                title = title,
                onEvent = onEvent,
                onSheetChange = { sheet -> shownSheet = sheet },
                onBack = onBack,
            )
        },
        bottomBar = {
            TachiSelectionReveal(selection = state.takeIf { it.isSelecting }) { shown ->
                LibrarySelectionActions(state = shown, onEvent = onEvent)
            }
        },
        snackbarHost = { TachiSnackbarHost(moves.host) },
        floatingActionButtonPosition = state.display.hopperPosition(),
        floatingActionButton = {
            LibraryHopperFab(
                hopper = hopper,
                isVisible = true,
                scroller = scroller,
                scrollBehavior = hopperScroll,
                onSelectSingle = hopperState.onSelectSingle,
                onLongPress =
                    libraryHopperLongPress(
                        state = state,
                        onEvent = onEvent,
                        onSheetChange = { sheet -> shownSheet = sheet },
                        onOptions = { shownSheet = LibrarySheet.DISPLAY },
                        onSearch = {},
                        onEntryClick = onEntryClick,
                    ),
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ScopeKindSwitch(state = state, onEvent = onEvent)

            // Until the scope arrives the state is the plain library's.
            if (state.scope == null) {
                DelayedLoadingState(modifier = Modifier.fillMaxSize())
            } else {
                LibraryBody(
                    state = state,
                    model = hopperState.model,
                    scroller = scroller,
                    bottomPadding = if (hopper != null) HopperClearance else GridEdge,
                    onEvent = moves.onEvent,
                    onEntryClick = onEntryClick,
                    onBrowseClick = {},
                    onSortClick = sortSheet::open,
                    searchField = rememberTextFieldState(),
                    readingTransitionKey = readingTransitionKey,
                )
            }
        }
    }

    LibrarySheetHost(
        sheet = shownSheet,
        state = state,
        onEvent = onEvent,
        onSheetChange = { sheet -> shownSheet = sheet },
        gridWidthPx = scroller.gridWidthPx,
    )
    LibrarySortSheetHost(state = state, sheet = sortSheet, onEvent = onEvent)
    LibrarySelectionHost(state = state, onEvent = onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilteredLibraryTopBar(
    state: LibraryUiState,
    title: String,
    onEvent: (LibraryEvent) -> Unit,
    onSheetChange: (LibrarySheet) -> Unit,
    onBack: () -> Unit,
) {
    if (state.isSelecting) {
        LibrarySelectionTopBar(count = state.selectedKeys.size, onEvent = onEvent)
    } else {
        TachiTopBar(
            title = title,
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = {
                TachiIconButton(
                    icon = ImageVector.vectorResource(state.grouping.iconRes()),
                    contentDescription = stringResource(R.string.library_group_by),
                    onClick = { onSheetChange(LibrarySheet.GROUPING) },
                )
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
                    contentDescription = stringResource(R.string.library_display_options),
                    onClick = { onSheetChange(LibrarySheet.DISPLAY) },
                )
            },
        )
    }
}

// Manga and novels are separate lists, as in the library; the switch shows only when the scope holds both.
@Composable
private fun ScopeKindSwitch(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
) {
    if (state.scopeCounts.size < 2 || state.isSelecting) return

    val kinds = MediaKind.entries

    TachiSegmentedButtons(
        options =
            kinds.map { kind ->
                stringResource(
                    R.string.library_filtered_kind,
                    stringResource(kind.scopeLabel()),
                    state.scopeCounts[kind] ?: 0,
                )
            },
        selectedIndex = kinds.indexOf(state.selectedKind),
        onSelect = { index -> onEvent(LibraryEvent.KindSelected(kinds[index])) },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = LocalTachiSpacing.current.small),
    )
}

private fun MediaKind.scopeLabel(): Int =
    when (this) {
        MediaKind.MANGA -> R.string.library_kind_manga
        MediaKind.NOVEL -> R.string.library_title_novels
    }

@Preview
@Composable
private fun FilteredLibraryContentPreview() {
    TachiTheme(dynamicColor = false) {
        FilteredLibraryContent(
            state = LibraryUiState(isLoading = false, scope = LibraryScope(tags = listOf("Drama"))),
            title = "Drama",
            onEvent = {},
            onEntryClick = {},
            onBack = {},
        )
    }
}
