package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiGlobalSearchRow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.horizontalSwipe
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerBackState
import eu.kanade.tachiyomi.feature.library.components.LibraryDrawerStage
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterButton
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryOverflowMenu
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchBarState
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchTermEraser
import eu.kanade.tachiyomi.feature.library.components.LibrarySectionsGrid
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionTopBar
import eu.kanade.tachiyomi.feature.library.components.LibraryTopBar
import eu.kanade.tachiyomi.feature.library.components.isLibraryLargeToolbar
import eu.kanade.tachiyomi.feature.library.components.libraryHopperScrollBehavior
import eu.kanade.tachiyomi.feature.library.components.libraryTopBarScrollBehavior
import eu.kanade.tachiyomi.feature.library.components.moveSelectorAction
import eu.kanade.tachiyomi.feature.library.components.previewEntry
import eu.kanade.tachiyomi.feature.library.components.rememberLibraryScroller
import eu.kanade.tachiyomi.feature.library.components.searchAllToggle
import eu.kanade.tachiyomi.feature.library.components.swipeAction
import eu.kanade.tachiyomi.feature.library.state.HopperHiding
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import eu.kanade.tachiyomi.core.ui.R as UiR

// The system picker does not know the .tachibk type, so every file is offered.
private val BACKUP_MIME_TYPES = arrayOf("*/*")

internal val GridEdge = 4.dp

// Room below the last row so the hopper never covers it: the toolbar plus its margin.
internal val HopperClearance = 96.dp

@Suppress("LongParameterList") // The view model and the screens the library opens.
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
    onEditCategories: (kind: MediaKind, categoryId: Long?) -> Unit = { _, _ -> },
    onLibrarySettings: () -> Unit = {},
    onMigrate: (List<WorkKey>) -> Unit = {},
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
    reselectEvents: Flow<Unit> = emptyFlow(),
    onGlobalSearch: (String) -> Unit = {},
    onStartReading: (WorkKey) -> Unit = onEntryClick,
    /** Whether works are picked: their actions then take the place of the tabs. */
    onSelectingChange: (Boolean) -> Unit = {},
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnSelectingChange by rememberUpdatedState(onSelectingChange)

    DisposableEffect(state.isSelecting) {
        latestOnSelectingChange(state.isSelecting)
        onDispose { latestOnSelectingChange(false) }
    }

    LibraryShownEffect(viewModel.visibility)

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(LibraryEvent.Resumed)
        onPauseOrDispose {}
    }

    val context = LocalContext.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onEvent(LibraryEvent.ImportPicked(uri.toString()))
        }

    // Remembered, so a change of the state composes only what shows it.
    val latestKind by rememberUpdatedState(state.selectedKind)
    val send: (LibraryEvent) -> Unit = viewModel::onEvent
    val onEvent =
        remember(send, onEditCategories, onLibrarySettings, onMigrate, onStartReading) {
            libraryNavigation(
                send = send,
                onEditCategories = { id -> onEditCategories(latestKind, id) },
                onLibrarySettings = onLibrarySettings,
                onMigrate = onMigrate,
                onStartReading = onStartReading,
            )
        }

    LibraryContent(
        state = state,
        onEvent = onEvent,
        onEntryClick = onEntryClick,
        onImportClick = { context.launchPicker { picker.launch(BACKUP_MIME_TYPES) } },
        onBrowseClick = onBrowseClick,
        modifier = modifier,
        overflowItems = overflowItems,
        reselectEvents = reselectEvents,
        onGlobalSearch = onGlobalSearch,
        readingTransitionKey = readingTransitionKey,
    )
}

@Suppress(
    "LongParameterList",
    "LongMethod",
    "CognitiveComplexMethod",
    "CyclomaticComplexMethod",
) // The Scaffold slots, navigation callbacks and first-run filter tip are stable inputs.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBrowseClick: () -> Unit = {},
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
    reselectEvents: Flow<Unit> = emptyFlow(),
    onGlobalSearch: ((String) -> Unit)? = null,
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    val drawerBack = remember { LibraryDrawerBackState() }
    var drawer by rememberLibraryDrawerStage(reselectEvents = reselectEvents, back = drawerBack)
    var shownSheet by rememberSaveable { mutableStateOf(LibrarySheet.NONE) }
    var hasOpenedFilters by rememberSaveable { mutableStateOf(false) }
    var isFilterTipOpen by rememberSaveable { mutableStateOf(false) }

    val latestOnEvent by rememberUpdatedState(onEvent)
    val filterTipKeys = Triple(first = drawer, second = state.isLoading, third = state.isFilterTutorialShown)
    val previousFilterTipKeys = remember { mutableStateOf(filterTipKeys) }

    // J2K shows the filter tip once the drawer closes, and retires it when the drawer opens again.
    SideEffect {
        if (filterTipKeys != previousFilterTipKeys.value) {
            previousFilterTipKeys.value = filterTipKeys

            when {
                drawer != LibraryDrawerStage.HIDDEN -> {
                    hasOpenedFilters = true

                    if (isFilterTipOpen) {
                        isFilterTipOpen = false
                        latestOnEvent(LibraryEvent.FilterTutorialDismissed)
                    }
                }

                state.isFilterTutorialShown -> {
                    isFilterTipOpen = false
                }

                hasOpenedFilters && !state.isLoading -> {
                    isFilterTipOpen = true
                }
            }
        }
    }

    val isLargeToolbar = isLibraryLargeToolbar(isEnabled = state.display.isLargeToolbar)
    val topBarScroll = libraryTopBarScrollBehavior(isLargeToolbar)

    val hopperScroll = libraryHopperScrollBehavior()
    val hopperSide = hopperGravity(state.display)
    val scroller = rememberLibraryScroller()
    val searchField =
        rememberSearchField(initialQuery = state.searchQuery) { query ->
            onEvent(LibraryEvent.SearchQueryChanged(query))
        }

    val hopperState =
        rememberLibraryHopperState(
            state = state,
            scroller = scroller,
            onCategorySelect = { id -> onEvent(LibraryEvent.CategorySelected(id)) },
        )
    val model = hopperState.model
    val sections = hopperState.sections

    LastCategoryEffect(
        state = state,
        sections = sections,
        scroller = scroller,
        onReach = { id -> onEvent(LibraryEvent.CategoryReached(id)) },
    )

    val hopper = sections?.takeIf { state.display.hopperHiding != HopperHiding.ALWAYS }
    // J2K names the category on screen under the search hint whenever the list shows several.
    val named = sections?.takeIf { found -> state.display.isAllCategoriesShown && found.titles.size > 1 }
    var searchRequest by remember { mutableIntStateOf(0) }
    val searchEraser = remember { LibrarySearchTermEraser() }
    val sortSheet = rememberLibrarySortSheetTarget()
    val moves = rememberLibraryMoveEvents(state = state, onEvent = onEvent)
    val pullState = rememberPullToRefreshState()
    var drawerHeight by remember { mutableIntStateOf(0) }
    // The grid keeps the room of the chips while the drawer grows over it, so it is not laid out on every frame.
    var gridRoom by remember { mutableIntStateOf(0) }
    var tipHeight by remember { mutableIntStateOf(0) }
    // The tip stands where the drawer comes from, and only while the drawer is away.
    val tipRoom = if (isFilterTipOpen && !state.isFilterTutorialShown) tipHeight else 0
    val gridRoomDp = with(LocalDensity.current) { (gridRoom + tipRoom).toDp() }

    // The display options are a bottom sheet like Sort by and Group by, so the drawer's last stage opens it instead.
    val openDrawer: (LibraryDrawerStage) -> Unit = { stage ->
        if (stage == LibraryDrawerStage.OPTIONS) {
            drawerBack.isReplaced = true
            drawer = LibraryDrawerStage.HIDDEN
            shownSheet = LibrarySheet.DISPLAY
        } else {
            drawer = stage
        }
    }

    val drawerHider = rememberDrawerHideOnScroll(stage = drawer, onHide = { drawer = LibraryDrawerStage.HIDDEN })

    val refreshing =
        Modifier.nestedScroll(drawerHider).libraryPullToRefresh(
            state = pullState,
            // A pull while searching is a scroll back to the top, not an update of the whole library.
            isEnabled = !state.isSelecting && state.searchQuery.isBlank(),
            isRefreshing = state.runningUpdate != null,
            onEvent = onEvent,
        )

    LibrarySelectionFrame(state = state, onEvent = onEvent, modifier = modifier) {
        TachiScaffold(
            modifier =
                refreshing
                    .nestedScroll(topBarScroll.nestedScrollConnection)
                    .then(
                        if (state.display.hopperHiding == HopperHiding.WHILE_SCROLLING) {
                            Modifier.nestedScroll(hopperScroll)
                        } else {
                            Modifier
                        },
                    ),
            topBar = {
                LibraryScreenTopBar(
                    state = state,
                    searchField = searchField,
                    subtitle = named?.run { titles.getOrNull(current) },
                    searchFocusRequest = searchRequest,
                    searchEraser = searchEraser,
                    onSearchBuilderClick = { shownSheet = LibrarySheet.SEARCH_BUILDER },
                    scrollBehavior = topBarScroll,
                    isLargeToolbar = isLargeToolbar,
                    onEvent = onEvent,
                    onImportClick = onImportClick,
                    overflowItems = overflowItems,
                    onFilterClick = {
                        // As in J2K, the button steps the drawer: the chips, the actions, then the display options.
                        openDrawer(drawer.filterButton())
                    },
                    isFilterActive = drawer != LibraryDrawerStage.HIDDEN || state.filter.isActive,
                )
            },
            snackbarHost = {
                TachiSnackbarHost(
                    moves.host,
                    modifier = Modifier.offset { IntOffset(x = 0, y = -drawerHeight - tipRoom) }.bottomBarPadding(),
                )
            },
            floatingActionButtonPosition =
                state.display.copy(hopperGravity = hopperSide).hopperPosition(),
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
                            onOptions = { openDrawer(LibraryDrawerStage.OPTIONS) },
                            onSearch = { searchRequest++ },
                            onEntryClick = onEntryClick,
                        ),
                    modifier =
                        Modifier
                            .offset { IntOffset(x = 0, y = -drawerHeight - tipRoom) }
                            .bottomBarPadding()
                            .horizontalSwipe(state.display.moveSelectorAction(shownAt = hopperSide, onEvent = onEvent))
                            .hopperWiggle(state.display.isHopperTipPending),
                )
            },
        ) { padding ->
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                LibraryScreenBody(
                    state = state,
                    model = model,
                    scroller = scroller,
                    searchField = searchField,
                    pullState = pullState,
                    bottomPadding = (if (hopper != null) HopperClearance else GridEdge) + gridRoomDp,
                    callbacks =
                        LibraryBodyCallbacks(
                            onEvent = onEvent,
                            onMoveEvent = moves.onEvent,
                            onEntryClick = onEntryClick,
                            onBrowseClick = onBrowseClick,
                            onSortClick = sortSheet::open,
                            onStageChange = openDrawer,
                            onSheetChange = { sheet -> shownSheet = sheet },
                            onDrawerHeightChange = { height ->
                                drawerHeight = height

                                if (drawer != LibraryDrawerStage.EXPANDED || height == 0) gridRoom = height
                            },
                            onGlobalSearch = onGlobalSearch,
                            readingTransitionKey = readingTransitionKey,
                        ),
                    drawer = drawer,
                    drawerBack = drawerBack,
                    isFilterTipShown = isFilterTipOpen && !state.isFilterTutorialShown,
                    onFilterTipDismiss = {
                        isFilterTipOpen = false
                        onEvent(LibraryEvent.FilterTutorialDismissed)
                    },
                    onFilterTipHeightChange = { height -> tipHeight = height },
                    modifier = Modifier.fillMaxSize(),
                )

                named?.takeIf { state.display.isCurrentCategoryShown }?.let { found ->
                    LibraryCategoryCardHost(
                        sections = found,
                        scroller = scroller,
                        onSelectSingle = hopperState.onSelectSingle,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }
            }
        }
    }

    LibrarySheetHost(
        sheet = shownSheet,
        state = state,
        onEvent = onEvent,
        onSheetChange = { sheet -> shownSheet = sheet },
        onSearchInsert = { insert ->
            searchEraser.insert(field = searchField, insert = insert)
            searchRequest++
        },
        gridWidthPx = scroller.gridWidthPx,
    )
    LibrarySortSheetHost(state = state, sheet = sortSheet, onEvent = onEvent)
    LibrarySelectionHost(state = state, onEvent = onEvent)
}

// The top bar reads the state and sends search, filter and import actions; the titles come from the screen state.
@Suppress("LongParameterList", "UnstableCollections")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreenTopBar(
    state: LibraryUiState,
    searchField: TextFieldState,
    subtitle: String?,
    scrollBehavior: TopAppBarScrollBehavior,
    isLargeToolbar: Boolean,
    onEvent: (LibraryEvent) -> Unit,
    onImportClick: () -> Unit,
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit,
    onFilterClick: () -> Unit,
    isFilterActive: Boolean,
    searchFocusRequest: Int,
    searchEraser: LibrarySearchTermEraser,
    onSearchBuilderClick: () -> Unit,
) {
    val resetFilter = { onEvent(LibraryEvent.FilterReset) }

    LibraryTopBar(
        title = stringResource(state.selectedKind.libraryTitle()),
        search =
            LibrarySearchBarState(
                field = searchField,
                subtitle = subtitle,
                onSubmit = { query -> onEvent(LibraryEvent.SearchSubmitted(query)) },
                suggestion = state.searchSuggestion.takeIf { state.display.isShowingSearchSuggestions },
                history = state.searchHistory,
                onHistoryClear = { onEvent(LibraryEvent.SearchHistoryCleared) },
                focusRequest = searchFocusRequest,
                eraser = searchEraser,
                searchAll = state.searchAllToggle(onEvent),
            ),
        scrollBehavior = scrollBehavior,
        isLargeToolbar = isLargeToolbar,
        selectionBar =
            if (state.isSelecting) {
                { LibrarySelectionTopBar(count = state.selectedKeys.size, onEvent = onEvent) }
            } else {
                null
            },
        actions = { isSearching ->
            // As in J2K, an open search offers its builder instead of the filters.
            if (isSearching) {
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
                    contentDescription = stringResource(R.string.library_search_builder),
                    onClick = onSearchBuilderClick,
                )
            } else {
                LibraryFilterButton(
                    isActive = isFilterActive,
                    onClick = onFilterClick,
                    onLongClick = resetFilter.takeIf { state.filter.isActive },
                )
            }

            LibraryOverflowMenu(
                isImportEnabled = state.importStatus != LibraryImportStatus.Running,
                onImportClick = onImportClick,
                overflowItems = overflowItems,
            )
        },
    )
}

// The library's events: the ones that open another screen go to its callback, the rest to the ViewModel.
internal fun libraryNavigation(
    send: (LibraryEvent) -> Unit,
    onEditCategories: (categoryId: Long?) -> Unit,
    onLibrarySettings: () -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    onStartReading: (WorkKey) -> Unit,
): (LibraryEvent) -> Unit =
    { event ->
        if (event is LibraryEvent.NavigationEvent) {
            when (event) {
                LibraryEvent.EditCategoriesClicked -> {
                    onEditCategories(null)
                }

                is LibraryEvent.EditCategoryClicked -> {
                    onEditCategories(event.categoryId)
                }

                LibraryEvent.LibrarySettingsClicked -> {
                    onLibrarySettings()
                }

                is LibraryEvent.StartReadingClicked -> {
                    onStartReading(event.key)
                }

                is LibraryEvent.MigrateClicked -> {
                    send(LibraryEvent.SelectionCleared)
                    onMigrate(event.keys)
                }
            }
        } else {
            send(event)
        }
    }

private fun MediaKind.libraryTitle(): Int =
    when (this) {
        MediaKind.MANGA -> R.string.library_title
        MediaKind.NOVEL -> R.string.library_title_novels
    }

@Suppress("LongParameterList") // State, the grid model and the callbacks the body needs.
@Composable
internal fun LibraryBody(
    state: LibraryUiState,
    model: LibraryGridModel,
    scroller: LibraryScroller,
    bottomPadding: Dp,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    onSortClick: (LibrarySection) -> Unit,
    searchField: TextFieldState,
    modifier: Modifier = Modifier,
    onGlobalSearch: ((String) -> Unit)? = null,
    readingTransitionKey: (WorkKey) -> String? = { null },
) {
    val hasEntries = state.hasEntries
    // The field itself, not the state's copy of it: the row must keep up with the typing.
    val globalQuery =
        searchField.text
            .toString()
            .trim()
            .takeIf { query -> query.isNotEmpty() && onGlobalSearch != null }

    // What the navigation bar covers: the grid scrolls behind it, and the states centre above it.
    val barPadding = LocalBottomBarPadding.current

    when {
        state.isLoading && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize().bottomBarPadding(), contentAlignment = Alignment.Center) {
                DelayedLoadingState()
            }
        }

        state.error != null && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize().bottomBarPadding(), contentAlignment = Alignment.Center) {
                ErrorState(
                    title = stringResource(R.string.library_error),
                    onRetry = { onEvent(LibraryEvent.RetryRequested) },
                )
            }
        }

        hasEntries -> {
            LibraryResults(
                globalQuery = globalQuery,
                onGlobalSearch = onGlobalSearch,
                modifier = modifier,
            ) { gridModifier ->
                val edge = LocalTachiSpacing.current.scaled(GridEdge)

                LibrarySectionsGrid(
                    model = model,
                    onEntryClick = onEntryClick,
                    onEvent = onEvent,
                    scroller = scroller,
                    contentPadding =
                        PaddingValues(
                            start = edge,
                            top = edge,
                            end = edge,
                            bottom = bottomPadding + barPadding,
                        ),
                    onSortClick = onSortClick,
                    modifier = gridModifier.horizontalSwipe(state.categorySwitcher?.swipeAction(onEvent)),
                    readingTransitionKey = readingTransitionKey,
                )
            }
        }

        else -> {
            LibraryEmptyBody(
                state = state,
                searchField = searchField,
                onEvent = onEvent,
                onBrowseClick = onBrowseClick,
                globalQuery = globalQuery,
                onGlobalSearch = onGlobalSearch,
                modifier = modifier.bottomBarPadding(),
            )
        }
    }
}

// The results; while a query is typed J2K's search across all sources sits on top of them. The scroll state is
// hoisted in the scroller, so the grid keeps its place when the row comes or goes.
@Suppress("ContentSlotReused")
@Composable
private fun LibraryResults(
    globalQuery: String?,
    onGlobalSearch: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    grid: @Composable (Modifier) -> Unit,
) {
    if (globalQuery == null) {
        grid(modifier.fillMaxSize())
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            TachiGlobalSearchRow(query = globalQuery, onClick = { onGlobalSearch?.invoke(globalQuery) })
            grid(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

// What the library shows with nothing to list: no matches for a search or filter, or an empty library.
@Suppress("LongParameterList") // The state, the search field and the three actions the empty states offer.
@Composable
private fun LibraryEmptyBody(
    state: LibraryUiState,
    searchField: TextFieldState,
    onEvent: (LibraryEvent) -> Unit,
    onBrowseClick: () -> Unit,
    globalQuery: String?,
    onGlobalSearch: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    if (state.scope != null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(title = stringResource(R.string.library_filtered_empty), icon = Icons.Default.Search)
        }
    } else if (state.isFilterActive) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (globalQuery != null) {
                TachiGlobalSearchRow(query = globalQuery, onClick = { onGlobalSearch?.invoke(globalQuery) })
            }

            // Only filters that are on are named.
            val isFiltered = state.filter.isActive

            EmptyState(
                title =
                    stringResource(if (isFiltered) R.string.library_no_matches else R.string.library_search_no_matches),
                icon = Icons.Default.Search,
                actionLabel =
                    stringResource(if (isFiltered) R.string.library_clear_filters else UiR.string.ui_clear_search),
                onAction = {
                    searchField.clearText()
                    onEvent(LibraryEvent.SearchCleared)
                    onEvent(LibraryEvent.FilterReset)
                },
            )
        }
    } else {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = stringResource(R.string.library_empty),
                actionLabel = stringResource(R.string.library_browse),
                onAction = onBrowseClick,
            )
        }
    }
}

internal fun LibraryUiState.isSectionHeaderShown(): Boolean {
    // J2K hides the header when the library is one ungrouped list with nothing to fold.
    val isSingleUngroupedList =
        grouping == LibraryGrouping.UNGROUPED && sections.singleOrNull()?.key == LibraryGroupKey.All

    return !isSingleUngroupedList
}

@Preview
@Composable
private fun LibraryContentPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryContent(
            state =
                LibraryUiState(
                    isLoading = false,
                    sections =
                        listOf(
                            LibrarySection(
                                key = LibraryGroupKey.All,
                                entries =
                                    listOf(
                                        previewEntry(title = "Blue Period", unread = 3),
                                        previewEntry(title = "A Will Eternal"),
                                    ),
                            ),
                        ),
                ),
            onEvent = {},
            onEntryClick = {},
            onImportClick = {},
        )
    }
}
