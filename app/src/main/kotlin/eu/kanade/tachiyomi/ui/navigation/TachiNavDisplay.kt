@file:Suppress("TooManyFunctions")

package eu.kanade.tachiyomi.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.categories.CategoriesScreen
import eu.kanade.tachiyomi.feature.library.screens.LibraryScreen
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.screens.SuggestionsScreen
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsRequest
import eu.kanade.tachiyomi.feature.migration.MigrationGraph
import eu.kanade.tachiyomi.feature.migration.screens.BatchMigrationScreen
import eu.kanade.tachiyomi.feature.migration.screens.MigrationScreen
import eu.kanade.tachiyomi.feature.migration.screens.MigrationSourcesScreen
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderGraph
import eu.kanade.tachiyomi.feature.reader.manga.screens.MangaReaderScreen
import eu.kanade.tachiyomi.feature.reader.novel.NovelReaderGraph
import eu.kanade.tachiyomi.feature.reader.novel.screens.NovelReaderScreen
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.components.rememberRecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.screens.HistoryScreen
import eu.kanade.tachiyomi.feature.recents.screens.RecentsScreen
import eu.kanade.tachiyomi.feature.recents.screens.UpcomingScreen
import eu.kanade.tachiyomi.feature.recents.screens.UpdatesScreen
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.source.local.LocalSource
import eu.kanade.tachiyomi.ui.main.DestinationRequestsEffect
import eu.kanade.tachiyomi.ui.main.MainBackDecision
import eu.kanade.tachiyomi.ui.main.MainContent
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.backDecision
import eu.kanade.tachiyomi.ui.main.destinationOf
import eu.kanade.tachiyomi.ui.main.novelsTabDefinitivelyHidden
import eu.kanade.tachiyomi.ui.main.routeFor
import eu.kanade.tachiyomi.ui.main.startDestination
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

@Suppress("LongParameterList") // Graph, state and navigation/import callbacks are stable Compose parameters.
@Composable
fun TachiNavDisplay(
    graph: AppGraph,
    state: MainUiState,
    onEvent: (MainEvent) -> Unit,
    modifier: Modifier = Modifier,
    onImportLegacy: () -> Unit = {},
    libraryReloadEvents: Flow<Unit> = emptyFlow(),
    destinationRequests: Flow<MainRequest> = emptyFlow(),
) {
    val context = LocalContext.current
    val startRoute =
        remember {
            routeFor(state.startDestination)
        }

    val backStack = rememberNavBackStack(startRoute)
    val currentDestination = destinationOf(backStack.lastOrNull())
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)

    SideEffect(currentDestination) { latestOnEvent(MainEvent.DestinationShown(currentDestination)) }

    val motion = rememberPageMotion(currentDestination)
    val recentsHeader = rememberSharedRecentsHeader(currentDestination)

    NovelFallbackEffect(backStack = backStack, currentDestination = currentDestination, state = state)

    val reselectEvents = rememberReselectEvents()
    val librarySearches = remember { Channel<String>(Channel.CONFLATED) }
    val handleDestinationSelect = destinationSelectHandler(backStack, currentDestination, reselectEvents)

    val handleBack: () -> Unit = {
        navigateBack(
            backStack = backStack,
            context = context,
            state = latestState,
        )
    }

    DestinationRequestsEffect(requests = destinationRequests) { request -> backStack.open(request, currentDestination) }

    BackHandler(enabled = backStack.size == 1, onBack = handleBack)

    MainContent(
        state = state,
        destination = currentDestination,
        onEvent = onEvent,
        onDestinationSelect = handleDestinationSelect,
        modifier = modifier,
    ) {
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            onBack = handleBack,
            transitionSpec = { motion.onPush(isRoot = backStack.size == 1) },
            popTransitionSpec = { motion.onPop() },
            predictivePopTransitionSpec = { motion.onPredictivePop() },
            entryDecorators = tachiEntryDecorators(motion),
            entryProvider =
                entryProvider {
                    tachiEntries(
                        graph = graph,
                        backStack = backStack,
                        onBack = handleBack,
                        onImportLegacy = onImportLegacy,
                        libraryReloadEvents = libraryReloadEvents,
                        libraryReselectEvents = reselectEvents,
                        librarySearches = librarySearches,
                        recentsHeader = recentsHeader,
                        onBrowseClick = { handleDestinationSelect(MainDestination.BROWSE) },
                        onDestinationSelect = handleDestinationSelect,
                    )
                },
        )
    }
}

@Composable
private fun rememberPageMotion(destination: MainDestination?): PageMotionState {
    val motion = remember { PageMotionState() }

    motion.onDestination(destination)

    return motion
}

// One title, search text and fold for the Recents modes, so their chips feel like one screen.
@Composable
private fun rememberSharedRecentsHeader(destination: MainDestination?): RecentsHeaderState {
    val header = rememberRecentsHeaderState()

    SideEffect(destination?.isRecents) {
        if (destination?.isRecents == false) header.reset()
    }

    return header
}

@Composable
private fun NovelFallbackEffect(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    state: MainUiState,
) {
    val isNovelTabDefinitivelyHidden =
        novelsTabDefinitivelyHidden(mode = state.novelsTab, availability = state.isNovelAvailable)
    val isNovelFallbackNeeded =
        isNovelTabDefinitivelyHidden &&
            backStack.size == 1 &&
            currentDestination == MainDestination.NOVELS

    SideEffect {
        if (isNovelFallbackNeeded) {
            backStack[0] = routeFor(MainDestination.LIBRARY)
        }
    }
}

internal fun selectDestination(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    destination: MainDestination,
) {
    if (destination != currentDestination) {
        val route = routeFor(destination)

        while (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }

        if (backStack.isEmpty()) {
            backStack.add(route)
        } else {
            backStack[0] = route
        }
    }
}

private fun navigateBack(
    backStack: NavBackStack<NavKey>,
    context: Context,
    state: MainUiState,
) {
    if (backStack.size > 1) {
        backStack.removeAt(backStack.lastIndex)

        return
    }

    val destination = destinationOf(backStack.lastOrNull())

    if (destination == null) {
        context.findActivity()?.finish()

        return
    }

    when (val decision = state.backDecision(destination)) {
        is MainBackDecision.GoTo -> {
            backStack[0] = routeFor(decision.destination)
        }

        MainBackDecision.Exit -> {
            context.findActivity()?.finish()
        }
    }
}

@Suppress("LongParameterList") // Each navigation callback comes from the shell that owns the back stack.
private fun EntryProviderScope<NavKey>.tachiEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    onImportLegacy: () -> Unit,
    libraryReloadEvents: Flow<Unit>,
    libraryReselectEvents: Flow<Unit>,
    librarySearches: Channel<String>,
    recentsHeader: RecentsHeaderState,
    onBrowseClick: () -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
) {
    libraryEntry(
        graph = graph,
        backStack = backStack,
        libraryReloadEvents = libraryReloadEvents,
        libraryReselectEvents = libraryReselectEvents,
        librarySearches = librarySearches,
        onBrowseClick = onBrowseClick,
    )
    shellEntries(
        graph = graph,
        backStack = backStack,
        onBack = onBack,
        onImportLegacy = onImportLegacy,
    )
    recentsEntries(
        graph = graph,
        backStack = backStack,
        header = recentsHeader,
        onDestinationSelect = onDestinationSelect,
    )
    detailEntries(graph = graph, backStack = backStack, librarySearches = librarySearches)
}

@Suppress("LongParameterList") // The library's event flows and navigation.
private fun EntryProviderScope<NavKey>.libraryEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    libraryReloadEvents: Flow<Unit>,
    libraryReselectEvents: Flow<Unit>,
    librarySearches: Channel<String>,
    onBrowseClick: () -> Unit,
) {
    entry<LibraryRoute> { route ->
        val libraryViewModel = viewModel { (graph as LibraryGraph).libraryViewModel }
        val scope = rememberCoroutineScope()

        SideEffect(route.kind) {
            libraryViewModel.onEvent(LibraryEvent.KindSelected(route.kind))
        }

        LaunchedEffect(libraryReloadEvents, libraryViewModel) {
            libraryReloadEvents.collect {
                libraryViewModel.onEvent(LibraryEvent.Resumed)
            }
        }

        LibraryScreen(
            viewModel = libraryViewModel,
            onEntryClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onBrowseClick = onBrowseClick,
            modifier = Modifier.fillMaxSize(),
            onEditCategories = { kind -> backStack.add(CategoriesRoute(kind = kind)) },
            onLibrarySettings = { backStack.add(SettingsRoute(section = SettingsSection.LIBRARY)) },
            onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
            reselectEvents = libraryReselectEvents,
            onStartReading = { key ->
                val entry = EntryRoute(sourceId = key.sourceId, path = key.path)

                scope.launch { backStack.add(graph.nextChapterRoutes.routeFor(entry) ?: entry) }
            },
            onGlobalSearch = { query -> backStack.add(GlobalSearchRoute(query)) },
            searchRequests = remember(librarySearches) { librarySearches.receiveAsFlow() },
        )
    }

    entry<CategoriesRoute> { route ->
        CategoriesScreen(
            viewModel = viewModel { (graph as LibraryGraph).categoriesViewModel },
            kind = route.kind,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private fun EntryProviderScope<NavKey>.shellEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    onImportLegacy: () -> Unit,
) {
    browseEntries(graph = graph, backStack = backStack)
    downloadsEntries(graph = graph, backStack = backStack)

    settingsEntries(graph = graph, backStack = backStack, onBack = onBack, onImportLegacy = onImportLegacy)
    moreEntries(graph = graph, backStack = backStack, onBack = onBack)
}

@Suppress("LongMethod") // The four Recents destinations in one place.
private fun EntryProviderScope<NavKey>.recentsEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    header: RecentsHeaderState,
    onDestinationSelect: (MainDestination) -> Unit,
) {
    entry<RecentsRoute> { route ->
        RecentsScreen(
            header = header,
            viewModel = viewModel { (graph as RecentsGraph).recentsViewModel },
            optionsViewModel = viewModel { (graph as RecentsGraph).recentsOptionsViewModel },
            isGrouped = route.mode == RecentsMode.GROUPED,
            modeTabs =
                recentsTabs(
                    selected = if (route.mode == RecentsMode.GROUPED) RecentsViewTab.GROUPED else RecentsViewTab.ALL,
                    header = header,
                    onSelect = onDestinationSelect,
                ),
            onWorkClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onChapterClick = { work, chapterPath ->
                val entry = EntryRoute(sourceId = work.key.sourceId, path = work.key.path)

                backStack.add(readerRoute(route = entry, chapterPath = chapterPath, kind = work.kind))
            },
            modifier = Modifier.fillMaxSize(),
            onDownloadsClick = { backStack.add(DownloadsRoute) },
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    entry<HistoryRoute> {
        HistoryScreen(
            header = header,
            modeTabs = recentsTabs(selected = RecentsViewTab.HISTORY, header = header, onSelect = onDestinationSelect),
            viewModel = viewModel { (graph as RecentsGraph).historyViewModel },
            optionsViewModel = viewModel { (graph as RecentsGraph).recentsOptionsViewModel },
            onWorkClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onChapterClick = { work, chapterPath ->
                val entry = EntryRoute(sourceId = work.key.sourceId, path = work.key.path)

                backStack.add(readerRoute(route = entry, chapterPath = chapterPath, kind = work.kind))
            },
            modifier = Modifier.fillMaxSize(),
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    entry<UpcomingRoute> {
        UpcomingScreen(
            header = header,
            modeTabs = recentsTabs(selected = RecentsViewTab.UPCOMING, header = header, onSelect = onDestinationSelect),
            viewModel = viewModel { (graph as RecentsGraph).upcomingViewModel },
            optionsViewModel = viewModel { (graph as RecentsGraph).recentsOptionsViewModel },
            onWorkClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            modifier = Modifier.fillMaxSize(),
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }

    entry<UpdatesRoute> {
        UpdatesScreen(
            header = header,
            modeTabs = recentsTabs(selected = RecentsViewTab.UPDATES, header = header, onSelect = onDestinationSelect),
            viewModel = viewModel { (graph as RecentsGraph).updatesViewModel },
            optionsViewModel = viewModel { (graph as RecentsGraph).recentsOptionsViewModel },
            onWorkClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onChapterClick = { work, chapterPath ->
                val entry = EntryRoute(sourceId = work.key.sourceId, path = work.key.path)

                backStack.add(readerRoute(route = entry, chapterPath = chapterPath, kind = work.kind))
            },
            modifier = Modifier.fillMaxSize(),
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
        )
    }
}

@Suppress("LongMethod") // Every detail destination in one place.
private fun EntryProviderScope<NavKey>.detailEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    librarySearches: Channel<String>,
) {
    entry<EntryRoute> { route ->
        EntryDestination(
            graph = graph,
            route = route,
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            onLibrarySearch = { query, kind ->
                librarySearches.trySend(query)
                backStack.openLibrary(kind)
            },
        )
    }

    entry<SuggestionsRoute> { route ->
        SuggestionsScreen(
            viewModel =
                viewModel {
                    (graph as EntryGraph).entrySuggestionsViewModelFactory.createScreen(
                        SuggestionsRequest(
                            key = WorkKey(sourceId = route.sourceId, path = route.path),
                            title = route.title,
                            sourceName = route.sourceName,
                        ),
                    )
                },
            onBack = { backStack.removeLastOrNull() },
            onEntryOpen = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onSearch = { query -> backStack.add(GlobalSearchRoute(query)) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<MangaReaderRoute> { route ->
        val key = WorkKey(sourceId = route.sourceId, path = route.path)

        MangaReaderScreen(
            viewModel =
                viewModel {
                    (graph as MangaReaderGraph).mangaReaderViewModelFactory.create(
                        key = key,
                        chapterPath = route.chapterPath,
                    )
                },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
            // A local work has no web page, so the reader leaves the button out.
            onOpenInWebView =
                rememberChapterWebViewOpener(graph = graph, backStack = backStack, key = key)
                    .takeUnless { key.sourceId == LocalSource.ID },
        )
    }

    migrationEntry(graph = graph, backStack = backStack)
    webViewEntry(graph = graph, backStack = backStack)

    entry<NovelReaderRoute> { route ->
        val key = WorkKey(sourceId = route.sourceId, path = route.path)

        NovelReaderScreen(
            viewModel =
                viewModel {
                    (graph as NovelReaderGraph).novelReaderViewModelFactory.create(
                        key = key,
                        chapterPath = route.chapterPath,
                    )
                },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
            // A local work has no web page, so the reader leaves the button out.
            onOpenInWebView =
                rememberChapterWebViewOpener(graph = graph, backStack = backStack, key = key)
                    .takeUnless { key.sourceId == LocalSource.ID },
        )
    }
}

private fun EntryProviderScope<NavKey>.migrationEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<MigrationRoute> { route ->
        MigrationScreen(
            viewModel =
                viewModel {
                    (graph as MigrationGraph).migrationViewModelFactory.create(
                        WorkKey(sourceId = route.sourceId, path = route.path),
                    )
                },
            onDone = {
                while (backStack.size > 1 && !isMigrationOrigin(backStack.last())) {
                    backStack.removeLastOrNull()
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<MigrationSourcesRoute> {
        MigrationSourcesScreen(
            viewModel = viewModel { (graph as MigrationGraph).migrationViewModelFactory.createSources() },
            onBack = { backStack.removeLastOrNull() },
            onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<BatchMigrationRoute> { route ->
        BatchMigrationScreen(
            viewModel = viewModel { (graph as MigrationGraph).migrationViewModelFactory.createBatch(route.keys) },
            onDone = { backStack.removeLastOrNull() },
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

internal fun readerRoute(
    route: EntryRoute,
    chapterPath: String,
    kind: MediaKind,
): NavKey =
    when (kind) {
        MediaKind.MANGA -> {
            MangaReaderRoute(sourceId = route.sourceId, path = route.path, chapterPath = chapterPath)
        }

        MediaKind.NOVEL -> {
            NovelReaderRoute(sourceId = route.sourceId, path = route.path, chapterPath = chapterPath)
        }
    }

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

// J2K's "Search library" returns to the library tab of the work's kind, dropping what was opened over it.
private fun NavBackStack<NavKey>.openLibrary(kind: MediaKind) {
    val index = indexOfLast { route -> route is LibraryRoute && route.kind == kind }

    if (index < 0) {
        add(LibraryRoute(kind = kind))

        while (size > 1) removeAt(0)
    } else {
        while (size > index + 1) removeAt(lastIndex)
    }
}
