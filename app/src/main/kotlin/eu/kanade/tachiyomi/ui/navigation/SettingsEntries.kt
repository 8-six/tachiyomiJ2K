package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.BrowseGraph
import eu.kanade.tachiyomi.feature.browse.screens.SourceCategorySettingsDialogs
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.duplicates.DuplicatesScreen
import eu.kanade.tachiyomi.feature.library.screens.LibraryDisplayOptions
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.screens.SettingsScreen
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsSearchEntries
import eu.kanade.tachiyomi.feature.settings.state.SettingsSourceCategories
import eu.kanade.tachiyomi.feature.settings.state.SettingsViewModel
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.feature.tracking.screens.TrackerDetailsScreen
import eu.kanade.tachiyomi.feature.tracking.screens.TrackersScreen
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest

internal fun EntryProviderScope<NavKey>.settingsEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    onImportLegacy: () -> Unit,
) {
    entry<SettingsRoute> { route ->
        val backupViewModel = viewModel { (graph as SettingsGraph).settingsBackupViewModel }
        val backup by backupViewModel.state.collectAsStateWithLifecycle()
        val advancedViewModel = viewModel { (graph as SettingsGraph).settingsAdvancedViewModel }
        val advanced by advancedViewModel.state.collectAsStateWithLifecycle()

        val categoriesViewModel = viewModel { (graph as BrowseGraph).sourceCategorySettingsViewModel }
        val searchCategory by categoriesViewModel.activeCategory.collectAsStateWithLifecycle()

        // Whether the library's panel opened on its categories, or null while it is closed.
        var isOnCategories by rememberSaveable { mutableStateOf<Boolean?>(null) }

        SettingsScreen(
            section = route.section,
            viewModel = viewModel { (graph as SettingsGraph).settingsViewModel },
            onSectionSelect = { section, key -> backStack.add(settingsSearchRoute(section = section, key = key)) },
            onImportLegacy = onImportLegacy,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
            highlightKey = route.highlightKey,
            onEditCategories = { isOnCategories = true },
            onDownloadLocation = { backStack.add(DownloadStorageRoute()) },
            onExtensionRepos = { backStack.open(MainRequest(MainDestination.EXTENSIONS), currentDestination = null) },
            onFindDuplicates = { backStack.add(DuplicatesRoute) },
            onLibraryDisplay = { isOnCategories = false },
            onMigration = { backStack.add(MigrationSourcesRoute) },
            backup = backup,
            onBackupAction = backupViewModel::onAction,
            backupFileName = backupViewModel::fileName,
            databaseFileName = backupViewModel::databaseFileName,
            tracking = { modifier ->
                TrackersPage(graph = graph, backStack = backStack, onBack = onBack, modifier = modifier)
            },
            about = { modifier ->
                AppAboutPage(
                    graph = graph,
                    backStack = backStack,
                    onBack = onBack,
                    modifier = modifier,
                    highlightKey = route.highlightKey,
                )
            },
            advanced = advanced,
            onAdvancedEvent = advancedViewModel::onEvent,
            onClearDatabase = { backStack.add(ClearDatabaseRoute) },
            onDebugInfo = { backStack.add(DebugInfoRoute) },
            otherSearchEntries = { searchedTracking(graph) },
            sourceCategories =
                SettingsSourceCategories(
                    active = searchCategory,
                    onManage = categoriesViewModel::openManager,
                    onPick = categoriesViewModel::openPicker,
                ),
        )
        SourceCategorySettingsDialogs(viewModel = categoriesViewModel)

        isOnCategories?.let { isOn ->
            SettingsLibraryPanel(graph = graph, isOnCategories = isOn, onDismiss = { isOnCategories = null })
        }
    }

    clearDatabaseEntry(graph = graph, onBack = onBack)
    debugEntries(graph = graph, backStack = backStack, onBack = onBack)

    settingsToolEntries(graph = graph, backStack = backStack, onBack = onBack)
}

@Composable
private fun TrackersPage(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TrackersScreen(
        viewModel = viewModel { (graph as TrackingGraph).trackersViewModel },
        onBack = onBack,
        onDetailsClick = { backStack.add(TrackerDetailsRoute) },
        modifier = modifier,
    )
}

@Composable
private fun SettingsLibraryPanel(
    graph: AppGraph,
    isOnCategories: Boolean,
    onDismiss: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel { (graph as SettingsGraph).settingsViewModel },
) {
    LibraryDisplayOptions(
        viewModel = viewModel { (graph as LibraryGraph).libraryViewModel },
        categoriesViewModel = viewModel { (graph as LibraryGraph).categoriesViewModel },
        onDismiss = {
            onDismiss()
            // The page counts the categories, which the panel may have changed.
            settingsViewModel.onEvent(SettingsEvent.CategoriesRequested)
        },
        isOnCategories = isOnCategories,
    )
}

@Composable
private fun searchedTracking(graph: AppGraph): SettingsSearchEntries {
    val trackers by viewModel { (graph as TrackingGraph).trackersViewModel }.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    return remember(resources, trackers) { trackingSearchEntries(resources = resources, state = trackers) }
}

// The pages that a settings row opens and that belong to other features.
private fun EntryProviderScope<NavKey>.settingsToolEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
) {
    entry<DuplicatesRoute> {
        DuplicatesScreen(
            viewModel = viewModel { (graph as LibraryGraph).duplicatesViewModel },
            onEntryClick = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
            onMigrate = { keys -> migrationRouteFor(keys)?.let(backStack::add) },
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<TrackerDetailsRoute> {
        TrackerDetailsScreen(
            viewModel = viewModel { (graph as TrackingGraph).trackerDetailsViewModel },
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
