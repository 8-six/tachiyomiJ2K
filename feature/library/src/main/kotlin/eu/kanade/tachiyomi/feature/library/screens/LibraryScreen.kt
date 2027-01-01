package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.launchPicker
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.categories.CategoriesEditor
import eu.kanade.tachiyomi.feature.library.categories.CategoriesViewModel
import eu.kanade.tachiyomi.feature.library.components.LibraryCategoryButton
import eu.kanade.tachiyomi.feature.library.components.LibraryCategoryChips
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterButton
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterRow
import eu.kanade.tachiyomi.feature.library.components.LibraryGridActions
import eu.kanade.tachiyomi.feature.library.components.LibraryGroupingChoice
import eu.kanade.tachiyomi.feature.library.components.LibraryImportStatusBar
import eu.kanade.tachiyomi.feature.library.components.LibraryOverflowMenu
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchBarState
import eu.kanade.tachiyomi.feature.library.components.LibrarySelectionRow
import eu.kanade.tachiyomi.feature.library.components.LibraryTopBar
import eu.kanade.tachiyomi.feature.library.components.LibraryUpdateBar
import eu.kanade.tachiyomi.feature.library.components.filterChoices
import eu.kanade.tachiyomi.feature.library.components.isLibraryLargeToolbar
import eu.kanade.tachiyomi.feature.library.components.librarySectionTitle
import eu.kanade.tachiyomi.feature.library.components.libraryTopBarScrollBehavior
import eu.kanade.tachiyomi.feature.library.components.previewEntry
import eu.kanade.tachiyomi.feature.library.components.rememberLibraryScroller
import eu.kanade.tachiyomi.feature.library.components.searchAllToggle
import eu.kanade.tachiyomi.feature.library.state.LibraryCategoryJump
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import eu.kanade.tachiyomi.feature.library.state.isOneCategoryShown
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

// The system picker does not know the .tachibk type, so every file is offered.
private val BACKUP_MIME_TYPES = arrayOf("*/*")
internal val GridEdge = 4.dp

// Room below the last row so the button of the categories never covers it.
private val ButtonClearance = 88.dp

@Suppress("LongParameterList") // The view models and the screens the library opens.
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    categoriesViewModel: CategoriesViewModel,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMigrate: (List<WorkKey>) -> Unit = {},
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
    reselectEvents: Flow<Unit> = emptyFlow(),
    onGlobalSearch: (String) -> Unit = {},
    /** A swipe over the library towards the page after it. */
    onSwipeToNext: () -> Unit = {},
    /** Whether works are picked: their actions then take the place of the tabs. */
    onSelectingChange: (Boolean) -> Unit = {},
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

    val send: (LibraryEvent) -> Unit = viewModel::onEvent
    // Remembered, so a change of the state composes only what shows it.
    val onEvent =
        remember(send, onMigrate) {
            libraryNavigation(
                send = send,
                onMigrate = onMigrate,
            )
        }

    LibraryContent(
        state = state,
        onEvent = onEvent,
        editor = rememberCategoriesEditor(viewModel = categoriesViewModel, library = viewModel),
        onEntryClick = onEntryClick,
        onImportClick = { context.launchPicker { picker.launch(BACKUP_MIME_TYPES) } },
        onBrowseClick = onBrowseClick,
        modifier = modifier,
        overflowItems = overflowItems,
        reselectEvents = reselectEvents,
        onGlobalSearch = onGlobalSearch,
        onSwipeToNext = onSwipeToNext,
    )
}

@Suppress("LongParameterList", "LongMethod") // The Scaffold slots and the navigation callbacks are stable inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    editor: CategoriesEditor = CategoriesEditor(),
    onBrowseClick: () -> Unit = {},
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit = {},
    reselectEvents: Flow<Unit> = emptyFlow(),
    onGlobalSearch: ((String) -> Unit)? = null,
    onSwipeToNext: () -> Unit = {},
) {
    var sheet by rememberSaveable { mutableStateOf(LibrarySheet.NONE) }
    var isFilterRowOpen by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val isLargeToolbar = isLibraryLargeToolbar(isEnabled = state.display.isLargeToolbar)
    val topBarScroll = libraryTopBarScrollBehavior(isLargeToolbar)
    val scroller = rememberLibraryScroller()
    val search = rememberLibrarySearch(state = state, onEvent = onEvent)
    val jumpState =
        rememberLibraryJumpState(
            state = state,
            scroller = scroller,
            onCategorySelect = { id -> onEvent(LibraryEvent.CategorySelected(id)) },
        )
    val jumps = jumpState.jumps
    val jump = jumpState.jump(scroller = scroller, scope = scope)
    val moves = rememberLibraryMoveEvents(state = state, onEvent = onEvent)
    val pullState = rememberPullToRefreshState()
    val pull =
        Modifier.libraryPullToRefresh(
            state = pullState,
            // A pull while searching is a scroll back to the top, not an update of the whole library.
            isEnabled = !state.isSelecting && state.searchQuery.isBlank(),
            onEvent = onEvent,
        )
    val chips = jumps?.takeIf { state.display.categoryJump == LibraryCategoryJump.ROW }
    val button = jumps?.takeIf { state.display.categoryJump == LibraryCategoryJump.BUTTON }

    LaunchedEffect(reselectEvents) { reselectEvents.collect { sheet = LibrarySheet.PANEL } }
    LastCategoryEffect(
        state = state,
        sections = jumps,
        scroller = scroller,
        onReach = { id -> onEvent(LibraryEvent.CategoryReached(id)) },
    )

    LibrarySelectionFrame(state = state, onEvent = onEvent, modifier = modifier) {
        TachiScaffold(
            modifier = pull.nestedScroll(topBarScroll.nestedScrollConnection),
            topBar = {
                LibraryScreenTopBar(
                    state = state,
                    search = search,
                    // J2K names the category on screen under the search hint whenever the list shows several.
                    subtitle = jumps?.takeIf { !state.isOneCategoryShown() }?.run { titles.getOrNull(current) },
                    scrollBehavior = topBarScroll,
                    isLargeToolbar = isLargeToolbar,
                    onEvent = onEvent,
                    onEntryClick = onEntryClick,
                    onSheetOpen = { opened -> sheet = opened },
                    overflowItems = overflowItems,
                    chips = {
                        LibraryFilterRow(
                            isVisible = isFilterRowOpen && !search.isOpen(),
                            choices = state.filterChoices(),
                            onFilterChange = { filter -> onEvent(LibraryEvent.FilterChanged(filter)) },
                            onReset = { onEvent(LibraryEvent.FilterReset) },
                        )

                        if (chips != null) LibraryCategoryChips(jumps = chips, onPick = jump)
                    },
                    isFilterRowOpen = isFilterRowOpen,
                    onFilterRowToggle = { isFilterRowOpen = !isFilterRowOpen },
                )
            },
            snackbarHost = {
                LibraryNotices(state = state, host = moves.host, onUpdateStop = { onEvent(LibraryEvent.UpdateStopped) })
            },
            floatingActionButton = {
                val motion = MaterialTheme.motionScheme

                if (button != null) {
                    AnimatedVisibility(
                        visible = !state.isSelecting,
                        enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                        exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                    ) {
                        LibraryCategoryButton(jumps = button, onPick = jump, modifier = Modifier.bottomBarPadding())
                    }
                }
            },
        ) { padding ->
            LibraryPage(
                importStatus = state.importStatus,
                onStatusDismiss = { onEvent(LibraryEvent.ImportStatusDismissed) },
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                LibraryBody(
                    state = state,
                    model = jumpState.model,
                    scroller = scroller,
                    bottomPadding = if (button != null) ButtonClearance else GridEdge,
                    actions =
                        LibraryGridActions(
                            onEvent = moves.onEvent,
                            onEntryClick = onEntryClick,
                            onSwipeToNext = onSwipeToNext,
                        ),
                    onBrowseClick = onBrowseClick,
                    onImportClick = onImportClick,
                    searchField = search.field,
                    onGlobalSearch = onGlobalSearch,
                )
                LibraryPullIndicator(state = pullState, modifier = Modifier.align(Alignment.TopCenter))
                LibrarySearchStartHost(
                    search = search,
                    state = state,
                    onEvent = onEvent,
                    onBuilderOpen = { sheet = LibrarySheet.SEARCH_BUILDER },
                )
            }
        }
    }

    LibrarySheetHost(
        sheet = sheet,
        state = state,
        editor = editor,
        onEvent = onEvent,
        onDismiss = { sheet = LibrarySheet.NONE },
        onSearchInsert = search::insert,
        gridWidthPx = scroller.gridWidthPx,
    )
    LibrarySelectionHost(state = state, onEvent = onEvent)
}

// The import, while there is one, over the works.
@Composable
private fun LibraryPage(
    importStatus: LibraryImportStatus,
    onStatusDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(modifier = modifier) {
        LibraryImportStatusBar(status = importStatus, onDismiss = onStatusDismiss)
        Box(modifier = Modifier.weight(1f), content = content)
    }
}

@Composable
private fun LibraryNotices(
    state: LibraryUiState,
    host: SnackbarHostState,
    onUpdateStop: () -> Unit,
) {
    Column(modifier = Modifier.bottomBarPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        LibraryUpdateBar(
            isVisible = state.runningUpdate != null && !state.isSelecting,
            name = state.updatedCategoryName(),
            onStop = onUpdateStop,
        )
        TachiSnackbarHost(host)
    }
}

@Suppress("LongParameterList") // The top bar reads the state and sends the search, the filters and the menu's actions.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreenTopBar(
    state: LibraryUiState,
    search: LibrarySearchState,
    subtitle: String?,
    scrollBehavior: TopAppBarScrollBehavior,
    isLargeToolbar: Boolean,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onSheetOpen: (LibrarySheet) -> Unit,
    overflowItems: @Composable (onDismiss: () -> Unit) -> Unit,
    chips: @Composable () -> Unit,
    isFilterRowOpen: Boolean,
    onFilterRowToggle: () -> Unit,
) {
    LibraryTopBar(
        title = stringResource(R.string.library_title),
        search =
            LibrarySearchBarState(
                field = search.field,
                subtitle = subtitle,
                onSubmit = { query -> onEvent(LibraryEvent.SearchSubmitted(query)) },
                suggestion = state.searchSuggestion.takeIf { state.display.isShowingSearchSuggestions },
                lastQuery = state.searchHistory.firstOrNull(),
                focusRequest = search.focusRequest,
                eraser = search.eraser,
                searchAll = state.searchAllToggle(onEvent),
                interactionSource = search.interactionSource,
            ),
        scrollBehavior = scrollBehavior,
        isLargeToolbar = isLargeToolbar,
        selectionBar =
            if (state.isSelecting) {
                { LibrarySelectionRow(count = state.selectedKeys.size, onEvent = onEvent) }
            } else {
                null
            },
        menu = {
            LibraryOverflowMenu(
                grouping = state.groupingChoice(onEvent),
                onAppearance = { onSheetOpen(LibrarySheet.PANEL) },
                onUpdate = { onEvent(LibraryEvent.UpdateRequested) },
                onRandom = { state.randomWork()?.let(onEntryClick) },
                overflowItems = overflowItems,
            )
        },
        below = chips,
        actions = { isSearching ->
            // As in J2K, an open search offers its builder instead of the filters.
            if (isSearching) {
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
                    contentDescription = stringResource(R.string.library_search_builder),
                    onClick = { onSheetOpen(LibrarySheet.SEARCH_BUILDER) },
                )
            } else {
                LibraryFilterButton(
                    isActive = state.filter.isActive,
                    isOpen = isFilterRowOpen,
                    onClick = onFilterRowToggle,
                    onReset = { onEvent(LibraryEvent.FilterReset) },
                )
            }
        },
    )
}

// Among the works on the page, so the filters count.
private fun LibraryUiState.randomWork(): WorkKey? = sections.flatMap { section -> section.entries }.randomOrNull()?.key

// What the menu groups by, in the library and in the filtered one.
internal fun LibraryUiState.groupingChoice(onEvent: (LibraryEvent) -> Unit): LibraryGroupingChoice =
    LibraryGroupingChoice(
        grouping = grouping,
        hasCategories = categories.size > 1,
        onPick = { picked -> onEvent(LibraryEvent.GroupingChanged(picked)) },
    )

// The one category or group the running update covers, or null for the whole library.
@Composable
private fun LibraryUiState.updatedCategoryName(): String? {
    val update = runningUpdate ?: return null

    return if (update.keys.isEmpty()) {
        categories.singleOrNull { tab -> tab.ids.any { id -> id in update.categoryIds } }?.name
    } else {
        sections
            .firstOrNull { section -> section.entries.mapTo(mutableSetOf()) { entry -> entry.key } == update.keys }
            ?.let { section -> librarySectionTitle(section.key, section.title) }
    }
}

// The library's events: the one that opens another screen goes to its callback, the rest to the ViewModel.
internal fun libraryNavigation(
    send: (LibraryEvent) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
): (LibraryEvent) -> Unit =
    { event ->
        if (event is LibraryEvent.MigrateClicked) {
            send(LibraryEvent.SelectionCleared)
            onMigrate(event.keys)
        } else {
            send(event)
        }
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
