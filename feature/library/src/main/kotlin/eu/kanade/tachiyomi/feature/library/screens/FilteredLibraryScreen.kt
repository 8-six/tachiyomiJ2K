package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBarSwap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionReveal
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberSelectionRoom
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.components.LibraryGridActions
import eu.kanade.tachiyomi.feature.library.components.LibraryOverflowMenu
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionActions
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionTopBar
import eu.kanade.tachiyomi.feature.library.components.rememberLibraryScroller
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's filtered library: the works of [scope] and [query] under [title], with view models of its own. */
@Suppress("LongParameterList") // The view models, what they show and the screens it opens.
@Composable
fun FilteredLibraryScreen(
    viewModel: LibraryViewModel,
    categoriesViewModel: CategoriesViewModel,
    title: String,
    scope: LibraryScope,
    query: String,
    onEntryClick: (WorkKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onMigrate: (List<WorkKey>) -> Unit = {},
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
                onMigrate = onMigrate,
            ),
        editor = rememberCategoriesEditor(viewModel = categoriesViewModel, library = viewModel),
        onEntryClick = onEntryClick,
        onBack = onBack,
        modifier = modifier,
    )
}

/** The library's list in J2K's filtered shell: a bar with the way to the panel, no search and no pull to refresh. */
@Suppress("LongParameterList") // The state, its title and where it leads.
@Composable
internal fun FilteredLibraryContent(
    state: LibraryUiState,
    title: String,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    editor: CategoriesEditor = CategoriesEditor(),
) {
    var sheet by rememberSaveable { mutableStateOf(LibrarySheet.NONE) }
    val scroller = rememberLibraryScroller()
    val jumpState = rememberLibraryJumpState(state = state, scroller = scroller)
    val moves = rememberLibraryMoveEvents(state = state, onEvent = onEvent)

    TachiScaffold(
        modifier = modifier,
        topBar = {
            FilteredLibraryTopBar(
                state = state,
                title = title,
                onEvent = onEvent,
                onPanelOpen = { sheet = LibrarySheet.PANEL },
                onBack = onBack,
            )
        },
        bottomBar = {
            TachiSelectionReveal(selection = state.takeIf { it.isSelecting }) { shown ->
                LibrarySelectionActions(state = shown, onEvent = onEvent)
            }
        },
        snackbarHost = { TachiSnackbarHost(moves.host) },
    ) { padding ->
        // The bar of a selection covers the list, so neither it nor its rows move as the bar comes and goes.
        val room by rememberSelectionRoom(state.isSelecting, scaffoldBottom = padding.calculateBottomPadding())
        val sides = WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
        val place =
            Modifier
                .padding(top = padding.calculateTopPadding())
                .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(sides))

        // Until the scope arrives the state is the plain library's.
        if (state.scope == null) {
            DelayedLoadingState(modifier = place.fillMaxSize())
        } else {
            LibraryBody(
                state = state,
                model = jumpState.model,
                scroller = scroller,
                bottomPadding = GridEdge + room,
                actions =
                    LibraryGridActions(
                        onEvent = moves.onEvent,
                        onEntryClick = onEntryClick,
                    ),
                searchField = rememberTextFieldState(),
                modifier = place,
            )
        }
    }

    LibrarySheetHost(
        sheet = sheet,
        state = state,
        editor = editor,
        onEvent = onEvent,
        onDismiss = { sheet = LibrarySheet.NONE },
        gridWidthPx = scroller.gridWidthPx,
    )
    LibrarySelectionHost(state = state, onEvent = onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilteredLibraryTopBar(
    state: LibraryUiState,
    title: String,
    onEvent: (LibraryEvent) -> Unit,
    onPanelOpen: () -> Unit,
    onBack: () -> Unit,
) {
    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = state.selectedKeys.size,
        transitionSpec = { tachiBarSwap(isReduced) },
        contentKey = { count -> count > 0 },
        label = "toolbar",
    ) { count ->
        if (count > 0) {
            LibrarySelectionTopBar(count = count, onEvent = onEvent)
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
                    LibraryOverflowMenu(grouping = state.groupingChoice(onEvent), onAppearance = onPanelOpen)
                },
            )
        }
    }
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
