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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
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
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.isSelectionEpubExportable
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
    /** Searches [query] in the work's source by its name, or in every source when the name is null. */
    onSearch: (query: String, sourceName: String?) -> Unit = { _, _ -> },
    tracking: EntryTracking? = null,
    onSuggestionOpen: (WorkKey) -> Unit = {},
    merge: EntryMerge? = null,
    onSuggestionsOpen: () -> Unit = {},
    onOpenWebView: ((url: String) -> Unit)? = null,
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
            ) {
                EntryActions(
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
                    onSuggestionsEvent = suggestionsViewModel::onEvent,
                    onSuggestionsOpen = onSuggestionsOpen,
                    tracking = tracking,
                    merge = merge,
                    onOpenWebView = onOpenWebView,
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
@Suppress("LongMethod")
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
    // J2K's toolbar names the work only once the header's own title has scrolled away.
    val isTitleShown by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }

    EntryMessageEffect(message = state.message, host = snackbar, onWorkEvent = actions.onWorkEvent)
    EntryLinkEffect(link = state.link, onWorkEvent = actions.onWorkEvent, onOpenWebView = actions.onOpenWebView)
    EntryEpubExportEffect(request = state.epubRequest, onWorkEvent = actions.onWorkEvent)

    Scaffold(
        modifier = modifier,
        topBar = {
            Column {
                EntryBar(
                    state = state,
                    isTitleShown = isTitleShown || state.isLoading || state.isMissing,
                    actions = actions,
                    onFilter = { isListSheetOpen = true },
                    onScanlators = { isScanlatorDialogOpen = true },
                )
                EpubExportProgress(isExporting = state.isExportingEpub)
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = { EntryFloatingAction(state = state, actions = actions) },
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
                onCoverClick = { isCoverOpen = true },
            )
        }
    }
}

// Selection mode swaps the top bar for J2K's action mode.
@Composable
private fun EntryBar(
    state: EntryUiState,
    isTitleShown: Boolean,
    actions: EntryActions,
    onFilter: () -> Unit,
    onScanlators: () -> Unit,
) {
    if (state.selection.isActive) {
        EntrySelectionBar(
            count = state.selection.paths.size,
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
        )
    }
}

// The bulk actions take the read button's place while chapters are picked.
@Composable
private fun EntryFloatingAction(
    state: EntryUiState,
    actions: EntryActions,
) {
    if (state.selection.isActive) {
        EntrySelectionToolbar(state = state, onAction = actions.onBulkAction)
    } else {
        state.readingTarget?.let { target -> ReadButton(target, actions.onChapterClick) }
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

@Composable
private fun ChapterList(
    state: EntryUiState,
    actions: EntryActions,
    suggestions: EntrySuggestions,
    listState: LazyListState,
    onCoverClick: () -> Unit,
) {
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
            )
        }

        // A lazy item composes only on screen, so the source is searched once the row's place scrolls into view.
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

        item(key = "relations", contentType = "relations") {
            EntryRelationsRow(
                suggestions = suggestions,
                onClick = { item -> actions.onSuggestionsEvent(EntrySuggestionsEvent.Clicked(item)) },
            )
        }

        if (state.chapters.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                Text(
                    text = stringResource(R.string.entry_no_chapters),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        val isSelecting = state.selection.isActive

        items(state.chapters, key = { it.path }, contentType = { "chapter" }) { chapter ->
            ChapterItem(
                chapter = chapter,
                kind = state.kind,
                isTitleHidden = state.listSettings.shown.isTitleHidden,
                isSelecting = isSelecting,
                isSelected = chapter.path in state.selection.paths,
                onClick = {
                    if (isSelecting) {
                        actions.onSelectionEvent(EntrySelectionEvent.Toggled(chapter.path))
                    } else {
                        actions.onChapterClick(chapter.path)
                    }
                },
                onLongClick = { actions.onSelectionEvent(EntrySelectionEvent.LongPressed(chapter.path)) },
                onEvent = actions.onChapterEvent,
            )
        }

        // Room under the last chapter for the read button, which floats over the list's end.
        item(key = "fab_space", contentType = "space") { Spacer(Modifier.height(ListBottomSpace)) }
    }
}

// J2K's button says "Start reading" before any progress, then names the chapter it continues.
@Composable
private fun ReadButton(
    target: EntryReadingTarget,
    onClick: (chapterPath: String) -> Unit,
) {
    val label =
        when {
            target.isFirst -> stringResource(R.string.entry_start_reading)
            target.number == null -> stringResource(R.string.entry_continue_reading)
            target.isResume -> stringResource(R.string.entry_continue_chapter, target.number)
            else -> stringResource(R.string.entry_read_chapter, target.number)
        }

    ExtendedFloatingActionButton(
        onClick = { onClick(target.chapterPath) },
        icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
        text = { Text(label) },
        modifier = Modifier.testTag(ENTRY_READ_BUTTON_TAG),
    )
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
