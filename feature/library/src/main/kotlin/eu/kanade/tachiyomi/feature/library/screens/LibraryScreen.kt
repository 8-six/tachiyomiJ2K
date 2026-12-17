package eu.kanade.tachiyomi.feature.library.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.components.LibraryCategoryHopper
import eu.kanade.tachiyomi.feature.library.components.LibraryDisplaySheet
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterButton
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheet
import eu.kanade.tachiyomi.feature.library.components.LibraryFilterSheetActions
import eu.kanade.tachiyomi.feature.library.components.LibraryGridModel
import eu.kanade.tachiyomi.feature.library.components.LibraryGroupingSheet
import eu.kanade.tachiyomi.feature.library.components.LibraryHopperSections
import eu.kanade.tachiyomi.feature.library.components.LibraryImportStatusBar
import eu.kanade.tachiyomi.feature.library.components.LibraryOverflowMenu
import eu.kanade.tachiyomi.feature.library.components.LibraryScroller
import eu.kanade.tachiyomi.feature.library.components.LibrarySearchBarState
import eu.kanade.tachiyomi.feature.library.components.LibrarySectionsGrid
import eu.kanade.tachiyomi.feature.library.components.LibraryTopBar
import eu.kanade.tachiyomi.feature.library.components.currentSectionPosition
import eu.kanade.tachiyomi.feature.library.components.displaySheetState
import eu.kanade.tachiyomi.feature.library.components.filterSheetState
import eu.kanade.tachiyomi.feature.library.components.headerIndexes
import eu.kanade.tachiyomi.feature.library.components.librarySectionTitle
import eu.kanade.tachiyomi.feature.library.components.librarySelectionBar
import eu.kanade.tachiyomi.feature.library.components.previewEntry
import eu.kanade.tachiyomi.feature.library.components.rememberLibraryScroller
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryImportStatus
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.LibraryViewModel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

// The system picker does not know the .tachibk type, so every file is offered.
private val BACKUP_MIME_TYPES = arrayOf("*/*")

private val GridEdge = 4.dp

// Room below the last row so the hopper never covers it: the toolbar plus its margin.
private val HopperClearance = 96.dp

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onEntryClick: (WorkKey) -> Unit,
    onBrowseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(LibraryEvent.Resumed)
        onPauseOrDispose {}
    }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.onEvent(LibraryEvent.ImportPicked(uri.toString()))
        }

    LibraryContent(
        state = state,
        onEvent = viewModel::onEvent,
        onEntryClick = onEntryClick,
        onImportClick = { picker.launch(BACKUP_MIME_TYPES) },
        onBrowseClick = onBrowseClick,
        modifier = modifier,
    )
}

@Suppress("LongParameterList") // State, events and the three navigation callbacks are stable inputs.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryContent(
    state: LibraryUiState,
    onEvent: (LibraryEvent) -> Unit,
    onEntryClick: (WorkKey) -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBrowseClick: () -> Unit = {},
) {
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val hopperScroll =
        FloatingToolbarDefaults.exitAlwaysScrollBehavior(exitDirection = FloatingToolbarExitDirection.Bottom)
    val scroller = rememberLibraryScroller()
    val searchField = rememberLibrarySearchField(initialQuery = state.searchQuery, onEvent = onEvent)
    val model = rememberLibraryGridModel(state)
    val hopper = rememberHopperSections(model = model, scroller = scroller, hasEntries = state.hasEntries)
    val sortSheet = rememberLibrarySortSheetTarget()
    val moves = rememberLibraryMoveEvents(state = state, onEvent = onEvent)

    Scaffold(
        modifier =
            modifier
                .nestedScroll(topBarScroll.nestedScrollConnection)
                .nestedScroll(hopperScroll),
        topBar = {
            LibraryScreenTopBar(
                state = state,
                searchField = searchField,
                subtitle = hopper?.run { titles.getOrNull(current) },
                scrollBehavior = topBarScroll,
                onEvent = onEvent,
                onImportClick = onImportClick,
            )
        },
        snackbarHost = { SnackbarHost(moves.host) },
        floatingActionButton = {
            hopper?.let { sections ->
                LibraryHopperSlot(
                    sections = sections,
                    scroller = scroller,
                    scrollBehavior = hopperScroll,
                )
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            LibraryImportStatusBar(
                status = state.importStatus,
                onDismiss = { onEvent(LibraryEvent.ImportStatusDismissed) },
            )

            LibraryBody(
                state = state,
                model = model,
                scroller = scroller,
                bottomPadding = if (hopper != null) HopperClearance else GridEdge,
                onEvent = moves.onEvent,
                onEntryClick = onEntryClick,
                onBrowseClick = onBrowseClick,
                onSortClick = sortSheet::open,
                searchField = searchField,
                modifier = Modifier.weight(1f),
            )
        }
    }

    LibrarySortSheetHost(state = state, sheet = sortSheet, onEvent = onEvent)
}

@Suppress("LongParameterList") // The top bar reads the state and sends search, filter and import actions.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreenTopBar(
    state: LibraryUiState,
    searchField: TextFieldState,
    subtitle: String?,
    scrollBehavior: TopAppBarScrollBehavior,
    onEvent: (LibraryEvent) -> Unit,
    onImportClick: () -> Unit,
) {
    var shownSheet by rememberSaveable { mutableStateOf(LibrarySheet.NONE) }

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
            ),
        scrollBehavior = scrollBehavior,
        selectionBar = state.librarySelectionBar(onEvent),
        actions = {
            LibraryFilterButton(isActive = state.filter.isActive, onClick = { shownSheet = LibrarySheet.FILTER })
            LibraryOverflowMenu(
                isImportEnabled = state.importStatus != LibraryImportStatus.Running,
                onImportClick = onImportClick,
            )
        },
    )

    when (shownSheet) {
        LibrarySheet.NONE -> {
            // No sheet is open.
        }

        LibrarySheet.FILTER -> {
            LibraryFilterSheet(
                state = state.filterSheetState(),
                onFilterChange = { filter -> onEvent(LibraryEvent.FilterChanged(filter)) },
                // One sheet at a time: the other sheets take the filter sheet's place.
                actions =
                    LibraryFilterSheetActions(
                        onExpandAll = { expand ->
                            onEvent(LibraryEvent.AllSectionsCollapsedChanged(isCollapsed = !expand))
                        },
                        onGroupByClick = { shownSheet = LibrarySheet.GROUPING },
                        onDisplayOptionsClick = { shownSheet = LibrarySheet.DISPLAY },
                    ),
                onDismiss = { shownSheet = LibrarySheet.NONE },
            )
        }

        LibrarySheet.DISPLAY -> {
            LibraryDisplaySheet(
                state = state.displaySheetState(),
                onDisplayChange = { display -> onEvent(LibraryEvent.DisplaySettingsChanged(display)) },
                onBadgesChange = { badges -> onEvent(LibraryEvent.BadgeSettingsChanged(badges)) },
                onDismiss = { shownSheet = LibrarySheet.NONE },
            )
        }

        LibrarySheet.GROUPING -> {
            LibraryGroupingSheet(
                grouping = state.grouping,
                hasCategories = state.currentCategories.size > 1,
                onGroupingChange = { grouping -> onEvent(LibraryEvent.GroupingChanged(grouping)) },
                onDismiss = { shownSheet = LibrarySheet.NONE },
            )
        }
    }
}

/** The library sheet on screen; J2K shows one at a time. */
private enum class LibrarySheet { NONE, FILTER, GROUPING, DISPLAY }

@Composable
private fun rememberLibrarySearchField(
    initialQuery: String,
    onEvent: (LibraryEvent) -> Unit,
): TextFieldState {
    // The field owns the text so typing never waits for the state; the state follows it.
    val field = rememberTextFieldState(initialQuery)
    val latestOnEvent by rememberUpdatedState(onEvent)

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { query -> latestOnEvent(LibraryEvent.SearchQueryChanged(query)) }
    }

    return field
}

@Composable
private fun rememberHopperSections(
    model: LibraryGridModel,
    scroller: LibraryScroller,
    hasEntries: Boolean,
): LibraryHopperSections? {
    val headerIndexes = remember(model) { model.headerIndexes() }
    val sectionTitles = model.sections.map { section -> librarySectionTitle(section.key, section.title) }
    val currentSection by remember(headerIndexes, scroller) {
        derivedStateOf { currentSectionPosition(headerIndexes, scroller.firstVisibleItemIndex) }
    }

    return LibraryHopperSections(
        titles = sectionTitles,
        headerIndexes = headerIndexes,
        current = currentSection,
    ).takeIf { hasEntries && headerIndexes.size > 1 }
}

@Composable
private fun rememberLibraryGridModel(state: LibraryUiState): LibraryGridModel =
    remember(
        state.sections,
        state.display,
        state.coverRatios,
        state.grouping,
        state.isFilterActive,
        state.selectedKeys,
    ) {
        LibraryGridModel(
            sections = state.sections,
            display = state.display,
            coverRatios = state.coverRatios,
            isHeaderShown = state.isSectionHeaderShown(),
            isReorderable = state.grouping == LibraryGrouping.CATEGORY && !state.isFilterActive,
            selectedKeys = state.selectedKeys,
        )
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LibraryHopperSlot(
    sections: LibraryHopperSections,
    scroller: LibraryScroller,
    scrollBehavior: FloatingToolbarScrollBehavior,
) {
    val coroutineScope = rememberCoroutineScope()

    LibraryCategoryHopper(
        sections = sections,
        onJump = { position ->
            sections.headerIndexes.getOrNull(position)?.let { index ->
                coroutineScope.launch { scroller.scrollTo(index) }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

private fun MediaKind.libraryTitle(): Int =
    when (this) {
        MediaKind.MANGA -> R.string.library_title
        MediaKind.NOVEL -> R.string.library_title_novels
    }

@Suppress("LongParameterList") // State, the grid model and the callbacks the body needs.
@Composable
private fun LibraryBody(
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
) {
    val hasEntries = state.hasEntries

    when {
        state.isLoading && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingState()
            }
        }

        state.error != null && !hasEntries -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ErrorState(
                    title = stringResource(R.string.library_error),
                    onRetry = { onEvent(LibraryEvent.RetryRequested) },
                )
            }
        }

        hasEntries -> {
            LibrarySectionsGrid(
                model = model,
                onEntryClick = onEntryClick,
                onEvent = onEvent,
                scroller = scroller,
                contentPadding =
                    PaddingValues(start = GridEdge, top = GridEdge, end = GridEdge, bottom = bottomPadding),
                onSortClick = onSortClick,
                modifier = modifier.fillMaxSize(),
            )
        }

        state.isFilterActive -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.library_no_matches),
                    icon = Icons.Default.Search,
                    actionLabel = stringResource(R.string.library_clear_filters),
                    onAction = {
                        searchField.clearText()
                        onEvent(LibraryEvent.SearchCleared)
                        onEvent(LibraryEvent.FilterReset)
                    },
                )
            }
        }

        else -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(
                    title = stringResource(R.string.library_empty),
                    actionLabel = stringResource(R.string.library_browse),
                    onAction = onBrowseClick,
                )
            }
        }
    }
}

private fun LibraryUiState.isSectionHeaderShown(): Boolean {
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
