package eu.kanade.tachiyomi.feature.manga.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverActions
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverTheme
import eu.kanade.tachiyomi.feature.manga.components.EntryHeaderItem
import eu.kanade.tachiyomi.feature.manga.components.EntryRelationsRow
import eu.kanade.tachiyomi.feature.manga.components.EntrySelectionBar
import eu.kanade.tachiyomi.feature.manga.components.EntrySelectionToolbar
import eu.kanade.tachiyomi.feature.manga.components.EntrySuggestionsRow
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverClipboard
import eu.kanade.tachiyomi.feature.manga.overlays.EntryCoverViewer
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEpubEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryScrollLabels
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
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
import kotlinx.coroutines.launch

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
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

    // The bar floats over the header's backdrop, so the list reserves its height itself.
    val barHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + EntryBarHeight
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }

    val isReadButtonExpanded by remember {
        derivedStateOf { !listState.canScrollBackward || !listState.lastScrolledForward }
    }

    val barMode =
        when {
            state.selection.isActive -> EntryBarMode.SELECTION
            chapterQuery != null -> EntryBarMode.SEARCH
            else -> EntryBarMode.DEFAULT
        }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        // On a short window the read button would sit over the header's actions, so it waits until the list scrolls.
        floatingActionButton = {
            AnimatedVisibility(
                visible = isReadButtonShown || state.selection.isActive,
                enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                EntryFloatingAction(state = state, actions = actions, isExpanded = isReadButtonExpanded)
            }
        },
        floatingActionButtonPosition = if (state.selection.isActive) FabPosition.Center else FabPosition.End,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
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
        val replaceCover =
            rememberCoverPicker { uri ->
                isCoverOpen = false
                actions.onEditEvent(EntryEditEvent.OpenedWithCover(uri))
            }

        if (isCoverOpen && cover != null) {
            EntryCoverViewer(
                model = cover,
                title = state.title,
                onDismiss = { isCoverOpen = false },
                onReplace = replaceCover.takeIf { state.isFavorite },
            )
        }

        Box(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            EntryBody(state = state, actions = actions, barHeight = barHeight) {
                ChapterList(
                    state = state,
                    actions = actions,
                    suggestions = suggestions,
                    listState = listState,
                    query = chapterQuery,
                    barHeight = barHeight,
                    cover =
                        EntryCoverActions(
                            onOpen = { isCoverOpen = true },
                            onCopy = {
                                cover?.let { model ->
                                    scope.launch {
                                        EntryCoverClipboard.copy(context = context, model = model, title = state.title)
                                    }
                                }
                            },
                            onPaste =
                                { uri: Uri ->
                                    actions.onEditEvent(EntryEditEvent.OpenedWithCover(uri.toString()))
                                }.takeIf { state.isFavorite },
                        ),
                    onFilter = { isListSheetOpen = true },
                )
            }

            Column {
                AnimatedContent(
                    targetState = barMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "bar",
                ) { mode ->
                    when (mode) {
                        EntryBarMode.SEARCH -> {
                            EntryChapterSearchBar(
                                query = chapterQuery.orEmpty(),
                                onQueryChange = { text -> chapterQuery = text },
                                onClose = { chapterQuery = null },
                            )
                        }

                        EntryBarMode.SELECTION -> {
                            SelectionModeBar(state = state, actions = actions)
                        }

                        EntryBarMode.DEFAULT -> {
                            EntryTopBar(
                                state = state,
                                isScrolled = isScrolled,
                                isTitleShown = isTitleShown,
                                actions = actions,
                                onScanlators = { isScanlatorDialogOpen = true },
                                onSearch = { chapterQuery = "" },
                            )
                        }
                    }
                }

                EntryProgress(state = state)
            }
        }
    }
}

private enum class EntryBarMode { DEFAULT, SEARCH, SELECTION }

// Selection mode swaps the top bar for J2K's action mode; one picked chapter brings its menu.
@Composable
private fun SelectionModeBar(
    state: EntryUiState,
    actions: EntryActions,
) {
    val picked = state.selection.paths.singleOrNull()
    val chapter = picked?.let { path -> state.chapters.firstOrNull { row -> row.path == path } }

    EntrySelectionBar(
        count = state.selection.paths.size,
        rangeHint =
            state.selection.rangeAction?.let {
                if (state.selection.paths.isEmpty()) R.string.entry_range_start else R.string.entry_range_end
            },
        onEvent = actions.onSelectionEvent,
        onExportEpub = { actions.onWorkEvent(EntryEpubEvent.Opened) }.takeIf { state.isSelectionEpubExportable },
        chapterMenu =
            chapter?.takeIf { state.selection.rangeAction == null }?.let { row ->
                {
                    ChapterMenu(
                        chapter = row,
                        onEvent = { event ->
                            actions.onChapterEvent(event)
                            actions.onSelectionEvent(EntrySelectionEvent.Cleared)
                        },
                    )
                }
            },
    )
}

// The bulk actions take the read button's place while chapters are picked.
@Composable
private fun EntryFloatingAction(
    state: EntryUiState,
    actions: EntryActions,
    isExpanded: Boolean,
) {
    if (state.selection.rangeAction != null) {
        // A custom range runs its action on the second tap; there is nothing to pick from in between.
    } else if (state.selection.isActive) {
        EntrySelectionToolbar(state = state, onAction = actions.onBulkAction)
    } else {
        state.readingTarget?.let { target -> ReadButton(target, actions, isExpanded) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryBody(
    state: EntryUiState,
    actions: EntryActions,
    barHeight: Dp,
    modifier: Modifier = Modifier,
    list: @Composable () -> Unit,
) {
    when {
        // With the cover and title already known the header shows at once, and the list fills in under it.
        state.isLoading && state.title.isEmpty() -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingState()
            }
        }

        state.isMissing -> {
            Text(
                text = stringResource(R.string.entry_missing),
                modifier = modifier.padding(start = 16.dp, end = 16.dp, top = barHeight + 16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        else -> {
            val refresh = rememberPullToRefreshState()

            PullToRefreshBox(
                state = refresh,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = refresh,
                        isRefreshing = state.isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = barHeight),
                    )
                },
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
    state.edit?.let { edit -> EntryEditor(edit = edit, onEditEvent = actions.onEditEvent) }

    state.servicePick?.let { pick -> EntryServiceDialog(pick = pick, onWorkEvent = actions.onWorkEvent) }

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
    barHeight: Dp,
    cover: EntryCoverActions,
    onFilter: () -> Unit,
) {
    val stage = rememberRevealStage(listState = listState, isLoading = state.isLoading)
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
                    cover = cover,
                    isBodyShown = stage >= REVEAL_ROWS,
                    topInset = barHeight,
                    onFilter = onFilter,
                )
            }

            if (state.isLoading) item(key = "loading", contentType = "loading") { LoadingState() }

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
            modifier = Modifier.matchParentSize().padding(top = barHeight),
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
private fun EntryEditor(
    edit: WorkEditState,
    onEditEvent: (EntryEditEvent) -> Unit,
) {
    val context = LocalContext.current
    // The clipboard can only be read with the focus, and may change while another app has it.
    val isFocused = LocalWindowInfo.current.isWindowFocused
    val clipboard = remember(isFocused) { EntryCoverClipboard.picture(context) }

    EditWorkSheet(
        state = edit,
        onPickCover = rememberCoverPicker { uri -> onEditEvent(EntryEditEvent.CoverPicked(uri)) },
        onEvent = onEditEvent,
        onPasteCover = clipboard?.let { uri -> { onEditEvent(EntryEditEvent.CoverPicked(uri.toString())) } },
    )
}

// The system's photo picker, limited to pictures.
@Composable
private fun rememberCoverPicker(onPick: (uri: String) -> Unit): () -> Unit {
    val report by rememberUpdatedState(onPick)
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { picked -> report(picked.toString()) }
        }

    return remember(picker) {
        { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    }
}
