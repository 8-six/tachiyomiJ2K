package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.library.LibraryGraph
import eu.kanade.tachiyomi.feature.library.duplicates.DuplicatesScreen
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.screens.SettingsScreen
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.feature.tracking.screens.TrackerDetailsScreen
import eu.kanade.tachiyomi.feature.tracking.screens.TrackersScreen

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

        SettingsScreen(
            section = route.section,
            viewModel = viewModel { (graph as SettingsGraph).settingsViewModel },
            onSectionSelect = { section, key -> backStack.add(SettingsRoute(section = section, highlightKey = key)) },
            onImportLegacy = onImportLegacy,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
            highlightKey = route.highlightKey,
            onEditCategories = { backStack.add(CategoriesRoute()) },
            onDownloadLocation = { backStack.add(DownloadStorageRoute) },
            onExtensionRepos = { backStack.add(ReposRoute()) },
            onFindDuplicates = { backStack.add(DuplicatesRoute) },
            onMigration = { backStack.add(MigrationSourcesRoute) },
            backup = backup,
            onBackupAction = backupViewModel::onAction,
            backupFileName = backupViewModel::fileName,
            databaseFileName = backupViewModel::databaseFileName,
            tracking = { modifier ->
                TrackersScreen(
                    viewModel = viewModel { (graph as TrackingGraph).trackersViewModel },
                    onBack = onBack,
                    onDetailsClick = { backStack.add(TrackerDetailsRoute) },
                    modifier = modifier,
                )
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
        )
    }

    clearDatabaseEntry(graph = graph, onBack = onBack)
    debugEntries(graph = graph, backStack = backStack, onBack = onBack)

    settingsToolEntries(graph = graph, backStack = backStack, onBack = onBack)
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
