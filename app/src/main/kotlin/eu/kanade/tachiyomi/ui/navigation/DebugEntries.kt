package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.screens.DebugInfoScreen
import eu.kanade.tachiyomi.feature.settings.screens.WorkerInfoScreen
import eu.kanade.tachiyomi.ui.backup.BackupSchemaScreen

internal fun EntryProviderScope<NavKey>.debugEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
    onBack: () -> Unit,
) {
    entry<DebugInfoRoute> {
        val viewModel = viewModel { (graph as SettingsGraph).debugInfoViewModel }
        val state by viewModel.state.collectAsStateWithLifecycle()

        DebugInfoScreen(
            state = state,
            onWorkerInfo = { backStack.add(WorkerInfoRoute) },
            onBackupSchema = { backStack.add(BackupSchemaRoute) },
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<BackupSchemaRoute> {
        BackupSchemaScreen(schema = Backup.schema, onBack = onBack, modifier = Modifier.fillMaxSize())
    }

    entry<WorkerInfoRoute> {
        val viewModel = viewModel { (graph as SettingsGraph).workerInfoViewModel }
        val state by viewModel.state.collectAsStateWithLifecycle()

        WorkerInfoScreen(
            state = state,
            onEvent = viewModel::onEvent,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
