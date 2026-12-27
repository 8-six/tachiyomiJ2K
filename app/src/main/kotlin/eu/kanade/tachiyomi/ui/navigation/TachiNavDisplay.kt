@file:Suppress("TooManyFunctions")

package eu.kanade.tachiyomi.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.transition.TachiSharedTransitionLayout
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageRequest
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.categories.CategoriesScreen
import eu.kanade.tachiyomi.feature.library.screens.LibraryScreen
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.components.EntryCoverTheme
import eu.kanade.tachiyomi.feature.manga.screens.SuggestionsScreen
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsRequest
import eu.kanade.tachiyomi.feature.migration.MigrationGraph
import eu.kanade.tachiyomi.feature.migration.screens.BatchMigrationScreen
import eu.kanade.tachiyomi.feature.migration.screens.MigrationSheet
import eu.kanade.tachiyomi.feature.migration.screens.MigrationSourcesScreen
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderGraph
import eu.kanade.tachiyomi.feature.reader.manga.screens.MangaReaderScreen
import eu.kanade.tachiyomi.feature.reader.novel.NovelReaderGraph
import eu.kanade.tachiyomi.feature.reader.novel.screens.NovelReaderScreen
import eu.kanade.tachiyomi.feature.reader.shared.ReaderDestination
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.source.local.LocalSource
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Suppress("LongParameterList", "LongMethod") // Stable parameters; the shell kept in one place.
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
    val startRoute = remember { routeFor(state.startDestination) }

    val backStack = rememberNavBackStack(startRoute)
    val currentDestination = destinationOf(backStack.shownPage())
    val latestState by rememberUpdatedState(state)
    val latestOnEvent by rememberUpdatedState(onEvent)

    SideEffect(currentDestination) { latestOnEvent(MainEvent.DestinationShown(currentDestination)) }

    val motion = remember { PageMotionState() }
    val tabs = rememberKeptTabs()
    val readerReturns = remember { ReaderReturnState() }

    LaunchedEffect(backStack, readerReturns) {
        snapshotFlow { backStack.toList() }.collect(readerReturns::onBackStackChanged)
    }

    NovelFallbackEffect(backStack = backStack, currentDestination = currentDestination, state = state)

    val reselectEvents = rememberReselectEvents()
    val handleDestinationSelect =
        destinationSelectHandler(backStack, currentDestination, reselectEvents) { latestOnEvent(it) }

    val handleBack: () -> Unit = { navigateBack(backStack = backStack, context = context, state = latestState) }
    // Scrolling one tab of Browse hides the bar, and the next one may be too short to bring it back.
    val browseRequests =
        rememberBrowseRequests(
            backStack = backStack,
            requests = destinationRequests,
            onPageChange = { latestOnEvent(MainEvent.BottomNavVisibilityChanged(isVisible = true)) },
        ) { latestState }

    val handleTabLongPress =
        tabLongPressHandler(
            backStack = backStack,
            currentDestination = currentDestination,
            state = { latestState },
            browseRequests = browseRequests,
        ) { context.updateLibrary(graph.libraryUpdateScheduler) }

    val handleTabTap =
        currentDestination.tabTapHandler(
            onSelect = handleDestinationSelect,
            onOpenQueue = handleTabLongPress,
            onBrowseToggle = { browseRequests.asked = BrowsePageRequest.TOGGLE },
        )

    // At a root the shell takes back only while a tab is left to return to, as J2K's callback does;
    // otherwise the system handles it and shows its back to home preview.
    val isReturnPending = backStack.size == 1 && currentDestination?.let(state::backDecision) is MainBackDecision.GoTo

    BackHandler(enabled = isReturnPending, onBack = handleBack)

    val latestBack by rememberUpdatedState(handleBack)
    val latestSelect by rememberUpdatedState(handleDestinationSelect)
    val latestImport by rememberUpdatedState(onImportLegacy)

    // The pages are the same after each navigation: with new callbacks, a tab was composed again as a page covered it
    // and once more on the way back.
    val entries =
        remember(graph, backStack, libraryReloadEvents, reselectEvents, browseRequests) {
            entryProvider {
                tachiEntries(
                    graph = graph,
                    backStack = backStack,
                    onBack = { latestBack() },
                    onImportLegacy = { latestImport() },
                    libraryReloadEvents = libraryReloadEvents,
                    libraryReselectEvents = reselectEvents,
                    browseRequests = browseRequests,
                    onBrowseClick = { latestSelect(MainDestination.BROWSE) },
                    onDestinationSelect = { destination -> latestSelect(destination) },
                    onRecentsViewJump = { destination ->
                        selectDestination(backStack, destinationOf(backStack.lastOrNull()), destination)
                    },
                    readerReturns = readerReturns,
                )
            }
        }

    val sceneStrategies = remember { listOf(SheetSceneStrategy(), SinglePaneSceneStrategy()) }
    val sharedTransitionDirection = remember(motion) { { motion.sharedTransitionDirection() } }

    MainContent(
        state = state,
        destination = currentDestination,
        onEvent = onEvent,
        onDestinationSelect = handleTabTap,
        modifier = modifier,
        onTabLongPress = handleTabLongPress,
    ) {
        TachiSharedTransitionLayout(
            direction = sharedTransitionDirection,
            modifier = Modifier.fillMaxSize(),
        ) { sharedTransitionScope ->
            Box(modifier = Modifier.fillMaxSize()) {
                NavDisplay(
                    backStack = backStack,
                    modifier = Modifier.fillMaxSize(),
                    onBack = handleBack,
                    sharedTransitionScope = sharedTransitionScope,
                    transitionSpec = { motion.onPush(isRoot = backStack.size == 1) },
                    popTransitionSpec = { motion.onPop() },
                    predictivePopTransitionSpec = { motion.onPredictivePop() },
                    entryDecorators = tachiEntryDecorators(motion = motion, tabs = tabs),
                    sceneStrategies = sceneStrategies,
                    entryProvider = entries,
                )
                KeptTabPages(tabs = tabs, motion = motion)
            }
        }
    }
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
    browseRequests: BrowseRequests,
    onBrowseClick: () -> Unit,
    onDestinationSelect: (MainDestination) -> Unit,
    onRecentsViewJump: (MainDestination) -> Unit,
    readerReturns: ReaderReturnState,
) {
    libraryEntry(
        graph = graph,
        backStack = backStack,
        libraryReloadEvents = libraryReloadEvents,
        libraryReselectEvents = libraryReselectEvents,
        onBrowseClick = onBrowseClick,
    )
    shellEntries(
        graph = graph,
        backStack = backStack,
        onBack = onBack,
        onImportLegacy = onImportLegacy,
        browseRequests = browseRequests,
    )
    recentsEntries(
        graph = graph,
        backStack = backStack,
        onViewPick = onDestinationSelect,
        onViewJump = onRecentsViewJump,
    )
    detailEntries(graph = graph, backStack = backStack, readerReturns = readerReturns)
}

@Suppress("LongParameterList", "LongMethod") // The library's event flows and navigation.
private fun EntryProviderScope<NavKey>.libraryEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    libraryReloadEvents: Flow<Unit>,
    libraryReselectEvents: Flow<Unit>,
    onBrowseClick: () -> Unit,
) {
    entry<LibraryRoute>(metadata = TabPageMetadata) { route ->
        val libraryViewModel = viewModel { (graph as LibraryGraph).libraryViewModel }
        val scope = rememberCoroutineScope()
        val readingTransitionKey =
            remember {
                { key: WorkKey -> libraryChapterTransitionKey(sourceId = key.sourceId, path = key.path) }
            }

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
            onEntryClick = { key ->
                val entries =
                    libraryViewModel.state.value.content
                        ?.entries
                val entry = entries?.firstOrNull { shown -> shown.work.key == key }

                backStack.add(entryRoute(key = key, entry = entry))
            },
            onBrowseClick = onBrowseClick,
            modifier = Modifier.fillMaxSize(),
            onEditCategories = { kind, id -> backStack.add(CategoriesRoute(kind = kind, editId = id)) },
            onLibrarySettings = { backStack.add(SettingsRoute(section = SettingsSection.LIBRARY)) },
            onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
            overflowItems = { onDismiss ->
                MainOverflowItems(graph = graph, backStack = backStack, onDismiss = onDismiss)
            },
            reselectEvents = libraryReselectEvents,
            readingTransitionKey = readingTransitionKey,
            onStartReading = { key ->
                val entry = EntryRoute(sourceId = key.sourceId, path = key.path)

                scope.launch {
                    backStack.add(
                        graph.nextChapterRoutes.routeFor(
                            entry = entry,
                            transition = ReaderTransition(isFromLibrary = true),
                        ) ?: entry,
                    )
                }
            },
            onGlobalSearch = { query -> backStack.add(GlobalSearchRoute(query)) },
        )
    }

    entry<FilteredLibraryRoute> { route ->
        FilteredLibraryPage(graph = graph, route = route, backStack = backStack, modifier = Modifier.fillMaxSize())
    }

    entry<CategoriesRoute> { route ->
        CategoriesScreen(
            viewModel = viewModel { (graph as LibraryGraph).categoriesViewModel },
            kind = route.kind,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.fillMaxSize(),
            editId = route.editId,
        )
    }
}

private fun EntryProviderScope<NavKey>.shellEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    onImportLegacy: () -> Unit,
    browseRequests: BrowseRequests,
) {
    browseEntries(graph = graph, backStack = backStack, requests = browseRequests)
    downloadsEntries(graph = graph, backStack = backStack)

    settingsEntries(graph = graph, backStack = backStack, onBack = onBack, onImportLegacy = onImportLegacy)
    moreEntries(graph = graph, backStack = backStack, onBack = onBack)
}

private fun EntryProviderScope<NavKey>.detailEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    readerReturns: ReaderReturnState,
) {
    entry<EntryRoute> { route ->
        EntryDestination(
            graph = graph,
            route = route,
            backStack = backStack,
            modifier = Modifier.fillMaxSize(),
            readerReturns = readerReturns,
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

    readerEntries(graph = graph, backStack = backStack, readerReturns = readerReturns)
    migrationEntry(graph = graph, backStack = backStack)
    webViewEntry(graph = graph, backStack = backStack)
}

@Suppress("LongMethod") // The two reader destinations and their shared state.
private fun EntryProviderScope<NavKey>.readerEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    readerReturns: ReaderReturnState,
) {
    entry<MangaReaderRoute>(metadata = FullScreenMetadata) { route ->
        val key = WorkKey(sourceId = route.sourceId, path = route.path)
        val readerViewModel =
            viewModel {
                (graph as MangaReaderGraph).mangaReaderViewModelFactory.create(
                    key = key,
                    chapterPath = route.chapterPath,
                )
            }

        val currentChapterPath by
            remember(readerViewModel) {
                readerViewModel.state.map { state -> state.currentChapterPath }.distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = route.chapterPath)

        SideEffect {
            readerReturns.readerShown(
                key = key,
                transition = route.transition,
                startChapterPath = route.chapterPath,
                currentChapterPath = currentChapterPath,
            )
        }

        ReaderTransitionHost(transitionKey = route.transitionKey(currentChapterPath)) {
            MangaReaderScreen(
                viewModel = readerViewModel,
                onBack = { backStack.removeLastOrNull() },
                modifier = Modifier.fillMaxSize(),
                // A local work has no web page, so the reader leaves the button out.
                onOpenInWebView =
                    rememberChapterWebViewOpener(graph = graph, backStack = backStack, key = key)
                        .takeUnless { key.sourceId == LocalSource.ID },
                onLeave = { destination -> backStack.leaveReader(key = key, destination = destination) },
            )
        }
    }

    entry<NovelReaderRoute>(metadata = FullScreenMetadata) { route ->
        val key = WorkKey(sourceId = route.sourceId, path = route.path)
        val readerViewModel =
            viewModel {
                (graph as NovelReaderGraph).novelReaderViewModelFactory.create(
                    key = key,
                    chapterPath = route.chapterPath,
                )
            }

        val currentChapterPath by
            remember(readerViewModel) {
                readerViewModel.state.map { state -> state.currentChapterPath }.distinctUntilChanged()
            }.collectAsStateWithLifecycle(initialValue = route.chapterPath)

        SideEffect {
            readerReturns.readerShown(
                key = key,
                transition = route.transition,
                startChapterPath = route.chapterPath,
                currentChapterPath = currentChapterPath,
            )
        }

        ReaderTransitionHost(transitionKey = route.transitionKey(currentChapterPath)) {
            NovelReaderScreen(
                viewModel = readerViewModel,
                onBack = { backStack.removeLastOrNull() },
                modifier = Modifier.fillMaxSize(),
                // A local work has no web page, so the reader leaves the button out.
                onOpenInWebView =
                    rememberChapterWebViewOpener(graph = graph, backStack = backStack, key = key)
                        .takeUnless { key.sourceId == LocalSource.ID },
                onLeave = { destination -> backStack.leaveReader(key = key, destination = destination) },
            )
        }
    }
}

private fun NavBackStack<NavKey>.leaveReader(
    key: WorkKey,
    destination: ReaderDestination,
) {
    when (destination) {
        ReaderDestination.ENTRY -> openEntryFromReader(key)
        ReaderDestination.SETTINGS -> add(SettingsRoute(section = SettingsSection.READER))
    }
}

// Back to the details the reader was opened from, or on to them when it was opened from a list.
internal fun NavBackStack<NavKey>.openEntryFromReader(key: WorkKey) {
    if (getOrNull(lastIndex - 1)?.isFor(key) == true) {
        removeLastOrNull()
    } else {
        add(EntryRoute(sourceId = key.sourceId, path = key.path))
    }
}

private fun EntryProviderScope<NavKey>.migrationEntry(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<MigrationRoute>(metadata = SheetMetadata) { route ->
        EntryCoverTheme(accent = route.accent) {
            MigrationSheet(
                viewModel =
                    viewModel {
                        (graph as MigrationGraph).migrationViewModelFactory.create(
                            WorkKey(sourceId = route.sourceId, path = route.path),
                        )
                    },
                onMigrate = backStack::openMigrated,
                onDismiss = { if (backStack.lastOrNull() == route) backStack.removeLastOrNull() },
            )
        }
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
    transition: ReaderTransition? = null,
): NavKey =
    when (kind) {
        MediaKind.MANGA -> {
            MangaReaderRoute(
                sourceId = route.sourceId,
                path = route.path,
                chapterPath = chapterPath,
                transition = transition,
            )
        }

        MediaKind.NOVEL -> {
            NovelReaderRoute(
                sourceId = route.sourceId,
                path = route.path,
                chapterPath = chapterPath,
                transition = transition,
            )
        }
    }

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
