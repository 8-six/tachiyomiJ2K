package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.settings.SettingsGraph
import eu.kanade.tachiyomi.feature.settings.screens.ClearDatabaseScreen

internal fun EntryProviderScope<NavKey>.clearDatabaseEntry(
    graph: AppGraph,
    onBack: () -> Unit,
) {
    entry<ClearDatabaseRoute> {
        val clearDatabaseViewModel = viewModel { (graph as SettingsGraph).clearDatabaseViewModel }
        val state by clearDatabaseViewModel.state.collectAsStateWithLifecycle()

        ClearDatabaseScreen(
            state = state,
            onEvent = clearDatabaseViewModel::onEvent,
            onBack = onBack,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
