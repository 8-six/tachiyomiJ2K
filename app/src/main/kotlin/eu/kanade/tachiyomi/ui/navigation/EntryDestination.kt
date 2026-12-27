package eu.kanade.tachiyomi.ui.navigation

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverThemed
import eu.kanade.tachiyomi.feature.manga.screens.EntryScreen
import eu.kanade.tachiyomi.feature.manga.screens.EntryTracking
import eu.kanade.tachiyomi.feature.manga.state.EntryEvent
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.themeAccent
import eu.kanade.tachiyomi.feature.migration.MigrationGraph
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
import eu.kanade.tachiyomi.feature.tracking.screens.TrackingSheet
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetViewModel

/**
 * The details screen with J2K's tracking and merged sources sheets over it. The tracking sheet comes from
 * :feature:tracking, so the details module only knows the button; its log-in action opens Settings > Tracking.
 *
 * The destination owns the ViewModels and hands each to the one screen that shows it.
 */
@Suppress("ViewModelForwarding", "LongParameterList", "LongMethod") // The inputs, ViewModels and the two sheets.
@SuppressLint("ComposeViewModelForwarding")
@Composable
internal fun EntryDestination(
    graph: AppGraph,
    route: EntryRoute,
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
    readerReturns: ReaderReturnState? = null,
    entryViewModel: EntryViewModel =
        viewModel {
            (graph as EntryGraph).entryViewModelFactory.create(key = route.key(), preview = route.preview())
        },
    suggestionsViewModel: EntrySuggestionsViewModel =
        viewModel { (graph as EntryGraph).entrySuggestionsViewModelFactory.create(route.key()) },
    trackingViewModel: TrackingSheetViewModel =
        viewModel { (graph as TrackingGraph).trackingSheetViewModelFactory.create(route.key()) },
) {
    val trackingState by trackingViewModel.state.collectAsStateWithLifecycle()
    var isTrackingOpen by rememberSaveable { mutableStateOf(false) }
    var isMergedSourcesOpen by rememberSaveable { mutableStateOf(false) }
    var isReceiptOpen by rememberSaveable { mutableStateOf(false) }
    val receipts = (graph as MigrationGraph).migrationReceipts
    val notice = rememberMigrationNotice(receipts = receipts, route = route, onReceiptOpen = { isReceiptOpen = true })
    val merge =
        rememberEntryMerge(
            graph = graph,
            route = route,
            backStack = backStack,
            title = { entryViewModel.state.value.title },
            onSourcesOpen = { isMergedSourcesOpen = true },
        )
    val chapterTransitionKey =
        remember(route) {
            { chapterPath: String ->
                detailsChapterTransitionKey(
                    sourceId = route.sourceId,
                    path = route.path,
                    chapterPath = chapterPath,
                )
            }
        }

    val returnTarget =
        readerReturns?.pendingTarget?.takeIf { target ->
            target.sourceId == route.sourceId && target.path == route.path
        }

    // As in J2K, a work opened from a filtered library does not offer to open another one.
    val librarySearch: ((String) -> Unit)? =
        remember(route, backStack) {
            if (backStack.isOpenedFromFilteredLibrary(route)) {
                null
            } else {
                { query -> backStack.add(FilteredLibraryRoute(title = query, query = query)) }
            }
        }

    val linkedCount = trackingState.linkedCount
    val tracking =
        remember(trackingViewModel, linkedCount) {
            EntryTracking(
                linkedCount = linkedCount,
                onClick = {
                    trackingViewModel.onEvent(TrackingSheetEvent.Opened)
                    isTrackingOpen = true
                },
            )
        }

    // J2K's "Precache cover choices", so Edit details shows the trackers' covers at once.
    LaunchedEffect(route) {
        graph.coverChoicePrefetch.prefetch(WorkKey(sourceId = route.sourceId, path = route.path))
    }

    EntryScreen(
        viewModel = entryViewModel,
        suggestionsViewModel = suggestionsViewModel,
        onChapterClick = { chapterPath, kind ->
            backStack.add(readerRoute(route = route, chapterPath = chapterPath, kind = kind))
        },
        onChapterRowClick = { chapterPath, kind, visibleChapterPaths ->
            backStack.add(
                readerRoute(
                    route = route,
                    chapterPath = chapterPath,
                    kind = kind,
                    transition = ReaderTransition(visibleChapterPaths = visibleChapterPaths),
                ),
            )
        },
        chapterTransitionKey = chapterTransitionKey,
        scrollToChapterPath = returnTarget?.chapterPath,
        onScrollToChapterReady = { returnTarget?.let { target -> readerReturns.targetShown(target) } },
        onMigrate = {
            backStack.add(
                MigrationRoute(
                    sourceId = route.sourceId,
                    path = route.path,
                    accent = entryViewModel.state.value.themeAccent,
                ),
            )
        },
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        onSearch = { query, sourceName ->
            backStack.add(searchRoute(route = route, query = query, sourceName = sourceName))
        },
        tracking = tracking,
        onSuggestionOpen = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
        merge = merge,
        onSuggestionsOpen = {
            val state = entryViewModel.state.value

            backStack.add(
                SuggestionsRoute(
                    sourceId = route.sourceId,
                    path = route.path,
                    title = state.title,
                    sourceName = state.header.sourceName,
                ),
            )
        },
        onLibrarySearch = librarySearch,
        notice = notice,
        onOpenWebView = { url ->
            backStack
                .add(WebViewRoute(url = url, sourceId = route.sourceId, title = entryViewModel.state.value.title))
        },
    )

    MergedSourcesEffect(graph = graph, route = route, onRefresh = { entryViewModel.onEvent(EntryEvent.Resumed) })

    if (isMergedSourcesOpen) {
        EntryCoverThemed(viewModel = entryViewModel) {
            MergedSourcesHost(
                graph = graph,
                route = route,
                backStack = backStack,
                title = { entryViewModel.state.value.title },
                onDismiss = { isMergedSourcesOpen = false },
            )
        }
    }

    if (isReceiptOpen) {
        EntryCoverThemed(viewModel = entryViewModel) {
            MigrationReceiptHost(
                receipts = receipts,
                route = route,
                onLibraryOpen = {
                    isReceiptOpen = false
                    backStack.openLibrary(kind = entryViewModel.state.value.kind)
                },
                onDismiss = { isReceiptOpen = false },
            )
        }
    }

    if (isTrackingOpen) {
        EntryCoverThemed(viewModel = entryViewModel) {
            TrackingSheet(
                viewModel = trackingViewModel,
                actions =
                    remember(trackingViewModel, backStack) {
                        TrackingSheetActions(onEvent = trackingViewModel::onEvent)
                    },
                onDismiss = { isTrackingOpen = false },
            )
        }
    }
}

// The work's own source by its name, or every source when the name is null or the work is merged of several.
internal fun searchRoute(
    route: EntryRoute,
    query: String,
    sourceName: String?,
): NavKey =
    sourceName?.takeUnless { route.sourceId == MERGED_SOURCE_ID }?.let { name ->
        SourceRoute(
            sourceId = route.sourceId,
            name = name,
            search = SearchHistoryEntry(id = 0L, query = query, sourceId = route.sourceId),
        )
    } ?: GlobalSearchRoute(query)
