package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverTheme
import eu.kanade.tachiyomi.feature.manga.components.EntryHeaderItem
import eu.kanade.tachiyomi.feature.manga.components.EntryRelationsRow
import eu.kanade.tachiyomi.feature.manga.components.EntrySelectionBar
import eu.kanade.tachiyomi.feature.manga.components.EntrySelectionToolbar
import eu.kanade.tachiyomi.feature.manga.components.EntrySuggestionsRow
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverViewer
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollLabels
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.isSelectionEpubExportable
import eu.kanade.tachiyomi.feature.manga.state.scrollBubbles
import eu.kanade.tachiyomi.feature.manga.state.scrollMode
import eu.kanade.tachiyomi.feature.manga.state.themeAccent

const val ENTRY_CHAPTERS_TAG = "entry_chapters"
const val ENTRY_READ_BUTTON_TAG = "entry_read_button"

private val ListBottomSpace = 88.dp

@Suppress("LongParameterList") // The app's navigation callbacks and the tracking button it may add.
@Composable
fun EntryScreen(
    viewModel: EntryViewModel,
    suggestionsViewModel: EntrySuggestionsViewModel,
    onChapterClick: (chapterPath: String, kind: MediaKind) -> Unit,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    /** Searches [query] in the work's source by its name, or in every source when the name is null. */
    onSearch: (query: String, sourceName: String?) -> Unit = { _, _ -> },
    tracking: EntryTracking? = null,
    onSuggestionOpen: (WorkKey) -> Unit = {},
    merge: EntryMerge? = null,
    onSuggestionsOpen: () -> Unit = {},
    onOpenWebView: ((url: String) -> Unit)? = null,
    onLibrarySearch: ((query: String) -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val suggestions by suggestionsViewModel.state.collectAsStateWithLifecycle()
    val kind = state.kind
    val sourceName = state.header.sourceName

    LifecycleResumeEffect(Unit) {
        viewModel.onEvent(EntryEvent.Resumed)
        onPauseOrDispose {}
    }

    EntrySuggestionsEffect(
        suggestions = suggestions,
        onEvent = suggestionsViewModel::onEvent,
        onSuggestionOpen = onSuggestionOpen,
        onSearch = { query -> onSearch(query, null) },
    )

    EntryContent(
        state = state,
        actions =
            remember(
                viewModel,
                suggestionsViewModel,
                kind,
                sourceName,
                onChapterClick,
                onMigrate,
                onSearch,
                tracking,
                merge,
                onOpenWebView,
                onSuggestionsOpen,
                onLibrarySearch,
                onBack,
            ) {
                EntryActions(
                    onBack = onBack,
                    onChapterClick = { path -> onChapterClick(path, kind) },
                    onMigrate = onMigrate,
                    // A source that is not installed has no search of its own, so its genres search every source.
                    onGenreSearch = { genre, isGlobal -> onSearch(genre, sourceName.takeUnless { isGlobal }) },
                    onEditEvent = viewModel::onEditEvent,
                    onWorkEvent = viewModel::onWorkEvent,
                    onChapterEvent = viewModel::onChapterEvent,
                    onListEvent = viewModel::onListEvent,
                    onSelectionEvent = viewModel::onEvent,
                    onBulkAction = viewModel::onBulkAction,
                    onMassAction = viewModel::onMassAction,
                    onSuggestionsEvent = suggestionsViewModel::onEvent,
                    onSuggestionsOpen = onSuggestionsOpen,
                    tracking = tracking,
                    merge = merge,
                    onOpenWebView = onOpenWebView,
                    onLibrarySearch = onLibrarySearch,
                )
            },
        modifier = modifier,
        suggestions = suggestions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryContent(
    state: EntryUiState,
    actions: EntryActions,
    modifier: Modifier = Modifier,
    suggestions: EntrySuggestions = EntrySuggestions(),
) {
    EntryCoverTheme(accent = state.themeAccent) {
        EntryScaffold(state = state, actions = actions, suggestions = suggestions, modifier = modifier)
    }
}

// It holds the state the bar, the sheets and the list share, so it outgrows the length limit by the suggestions row.
@Suppress("LongMethod", "CognitiveComplexMethod", "CyclomaticComplexMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryScaffold(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var isListSheetOpen by rememberSaveable { mutableStateOf(false) }
    var isScanlatorDialogOpen by rememberSaveable { mutableStateOf(false) }
    var isCoverOpen by rememberSaveable { mutableStateOf(false) }
    // Null while the search field is closed; J2K filters the rows by name and scanlator as you type.
    var chapterQuery by rememberSaveable { mutableStateOf<String?>(null) }
    // J2K's toolbar names the work only once the header's own title has scrolled away.
    val isCompactHeight =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        } < COMPACT_HEIGHT_DP.dp
    val isTitleShown by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    // A short list never scrolls the header away, so its end also brings the read button back.
    val isListEndShown by remember { derivedStateOf { listState.canScrollBackward && !listState.canScrollForward } }
    val isReadButtonShown = !isCompactHeight || isTitleShown || isListEndShown

    EntryMessageEffect(message = state.message, host = snackbar, onWorkEvent = actions.onWorkEvent)
    EntryLinkEffect(link = state.link, onWorkEvent = actions.onWorkEvent, onOpenWebView = actions.onOpenWebView)
    EntryEpubExportEffect(request = state.epubRequest, onWorkEvent = actions.onWorkEvent)

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                val query = chapterQuery

                if (query != null && !state.selection.isActive) {
                    EntryChapterSearchBar(
                        query = query,
                        onQueryChange = { text -> chapterQuery = text },
                        onClose = { chapterQuery = null },
                    )
                } else {
                    EntryBar(
                        state = state,
                        isTitleShown = isTitleShown || state.isLoading || state.isMissing,
                        actions = actions,
                        onFilter = { isListSheetOpen = true },
                        onScanlators = { isScanlatorDialogOpen = true },
                        onSearch = { chapterQuery = "" },
                    )
                }

                EpubExportProgress(isExporting = state.isExportingEpub)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        // On a short window the read button would sit over the header's actions, so it waits until the list scrolls.
        floatingActionButton = {
            if (isReadButtonShown || state.selection.isActive) {
                EntryFloatingAction(state = state, actions = actions)
            }
        },
        floatingActionButtonPosition = if (state.selection.isActive) FabPosition.Center else FabPosition.End,
    ) { padding ->
        EntryDialogs(state = state, actions = actions)

        if (isListSheetOpen) {
            EntryListSheet(
                settings = state.listSettings,
                onEvent = actions.onListEvent,
                onScanlators =
                    {
                        isListSheetOpen = false
                        isScanlatorDialogOpen = true
                    }.takeIf { state.scanlators.order.size > 1 },
                suggestionsSwitch =
                    EntrySuggestionsSwitch(
                        isChecked = suggestions.isRowEnabled,
                        onChange = { isEnabled ->
                            actions.onSuggestionsEvent(EntrySuggestionsEvent.RowToggled(isEnabled))
                        },
                    ).takeIf { suggestions.isRowToggleable },
                onDismiss = { isListSheetOpen = false },
            )
        }

        if (isScanlatorDialogOpen) {
            EntryScanlatorDialog(
                scanlators = state.scanlators,
                onSave = { edit ->
                    isScanlatorDialogOpen = false
                    actions.onListEvent(EntryListEvent.ScanlatorsSaved(edit))
                },
                onDismiss = { isScanlatorDialogOpen = false },
            )
        }

        val cover = state.header.cover?.model

        if (isCoverOpen && cover != null) {
            EntryCoverViewer(model = cover, title = state.title, onDismiss = { isCoverOpen = false })
        }

        EntryBody(state = state, actions = actions, modifier = Modifier.padding(padding)) {
            ChapterList(
                state = state,
                actions = actions,
                suggestions = suggestions,
                listState = listState,
                query = chapterQuery,
                onCoverClick = { isCoverOpen = true },
            )
        }
    }
}

// Selection mode swaps the top bar for J2K's action mode.
@Suppress("LongParameterList") // The bar callbacks are separate inputs.
@Composable
private fun EntryBar(
    state: EntryUiState,
    isTitleShown: Boolean,
    actions: EntryActions,
    onFilter: () -> Unit,
    onScanlators: () -> Unit,
    onSearch: () -> Unit,
) {
    if (state.selection.isActive) {
        EntrySelectionBar(
            count = state.selection.paths.size,
            rangeHint =
                state.selection.rangeAction?.let {
                    if (state.selection.paths.isEmpty()) R.string.entry_range_start else R.string.entry_range_end
                },
            onEvent = actions.onSelectionEvent,
            onExportEpub = { actions.onWorkEvent(EntryEpubEvent.Opened) }.takeIf { state.isSelectionEpubExportable },
        )
    } else {
        EntryTopBar(
            state = state,
            isTitleShown = isTitleShown,
            actions = actions,
            onFilter = onFilter,
            onScanlators = onScanlators,
            onSearch = onSearch,
        )
    }
}

// The bulk actions take the read button's place while chapters are picked.
@Composable
private fun EntryFloatingAction(
    state: EntryUiState,
    actions: EntryActions,
) {
    if (state.selection.rangeAction != null) {
        // A custom range runs its action on the second tap; there is nothing to pick from in between.
    } else if (state.selection.isActive) {
        EntrySelectionToolbar(state = state, onAction = actions.onBulkAction)
    } else {
        state.readingTarget?.let { target -> ReadButton(target, actions) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryBody(
    state: EntryUiState,
    actions: EntryActions,
    modifier: Modifier = Modifier,
    list: @Composable () -> Unit,
) {
    when {
        state.isLoading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.isMissing -> {
            Text(
                text = stringResource(R.string.entry_missing),
                modifier = modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        else -> {
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = { actions.onWorkEvent(EntryWorkEvent.Refreshed) },
                modifier = modifier.fillMaxSize(),
            ) {
                list()
            }
        }
    }
}

// The dialogs the view model opens: the editor, and the category pick when adding asks for one.
@Composable
private fun EntryDialogs(
    state: EntryUiState,
    actions: EntryActions,
) {
    state.edit?.let { edit -> EntryEditDialog(edit = edit, onEditEvent = actions.onEditEvent) }

    state.categoryPick?.let { pick ->
        EntryCategoryDialog(
            pick = pick,
            onPick = { names -> actions.onWorkEvent(EntryWorkEvent.CategoriesPicked(names)) },
            onDismiss = { actions.onWorkEvent(EntryWorkEvent.CategoryPickDismissed) },
        )
    }
}

private val ReadButtonClearance = 96.dp

// Below this window height (a phone on its side) the read button hides until the list scrolls.
private const val COMPACT_HEIGHT_DP = 480

@Suppress("LongParameterList", "LongMethod") // The inputs plus the list overlay.
@Composable
private fun ChapterList(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions,
    listState: LazyListState,
    query: String?,
    onCoverClick: () -> Unit,
) {
    val stage = rememberRevealStage(listState)
    val chapters = remember(state.chapters, query, stage) { state.chapters.matching(query).revealedAt(stage) }
    val mode = remember(state.chapters) { scrollMode(state.chapters) }
    val rollingItems = if (stage >= REVEAL_ALL) 2 else 0
    val emptyItems = if (state.chapters.isEmpty() && stage >= REVEAL_ALL) 1 else 0
    val leadingItems = 1 + rollingItems + emptyItems
    val bubbles =
        remember(chapters, mode, leadingItems) {
            EntryScrollLabels(scrollBubbles(chapters, mode, leadingItems))
        }

    Box(modifier = Modifier.fillMaxSize()) {
        // The last rows scroll clear of the floating read button.
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().testTag(ENTRY_CHAPTERS_TAG),
            contentPadding = PaddingValues(bottom = ReadButtonClearance),
        ) {
            item(key = "header", contentType = "header") {
                EntryHeaderItem(
                    state = state,
                    actions = actions,
                    onCoverClick = onCoverClick,
                    isBodyShown = stage >= REVEAL_ROWS,
                )
            }

            // A lazy item composes only on screen, so the source is searched once the row's place scrolls into view.
            if (stage >= REVEAL_ALL) {
                item(key = "suggestions", contentType = "suggestions") {
                    val title = state.title

                    // The view model searches once, so the repeats of a recomposition cost nothing.
                    SideEffect { actions.onSuggestionsEvent(EntrySuggestionsEvent.Shown(title)) }
                    EntrySuggestionsRow(
                        suggestions = suggestions,
                        onClick = { item -> actions.onSuggestionsEvent(EntrySuggestionsEvent.Clicked(item)) },
                        onRetry = { actions.onSuggestionsEvent(EntrySuggestionsEvent.Retried(title)) },
                        onShowAll = actions.onSuggestionsOpen,
                    )
                }
            }

            if (stage >= REVEAL_ALL) {
                item(key = "relations", contentType = "relations") {
                    EntryRelationsRow(
                        suggestions = suggestions,
                        onClick = { item -> actions.onSuggestionsEvent(EntrySuggestionsEvent.Clicked(item)) },
                    )
                }
            }

            if (state.chapters.isEmpty() && stage >= REVEAL_ALL) {
                item(key = "empty", contentType = "empty") {
                    Text(
                        text = stringResource(R.string.entry_no_chapters),
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            chapterRows(state = state, actions = actions, chapters = chapters)

            // Room under the last chapter for the read button, which floats over the list's end.
            item(key = "fab_space", contentType = "space") { Spacer(Modifier.height(ListBottomSpace)) }
        }

        ChapterFastScroller(
            listState = listState,
            labels = bubbles,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Preview
@Composable
private fun EntryContentPreview() {
    TachiTheme(dynamicColor = false) {
        EntryContent(
            state =
                EntryUiState(
                    isLoading = false,
                    title = "Blue Period",
                    isFavorite = true,
                    chapters =
                        listOf(
                            EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
                            EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
                            EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
                        ),
                    readingTarget = EntryReadingTarget(chapterPath = "/2", number = "2", isResume = true),
                ),
            actions = EntryActions(),
        )
    }
}

@Composable
private fun EntryEditDialog(
    edit: WorkEditState,
    onEditEvent: (EntryEditEvent) -> Unit,
) {
    val coverPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { picked -> onEditEvent(EntryEditEvent.CoverPicked(picked.toString())) }
        }

    EditWorkDialog(
        state = edit,
        onPickCover = {
            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onEvent = onEditEvent,
        modifier = Modifier.testTag(EDIT_WORK_DIALOG_TAG),
    )
}
