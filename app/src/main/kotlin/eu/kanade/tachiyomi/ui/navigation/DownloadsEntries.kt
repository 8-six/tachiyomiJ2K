package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.downloads.DownloadsGraph
import eu.kanade.tachiyomi.feature.downloads.screens.DownloadStorageScreen
import eu.kanade.tachiyomi.feature.downloads.screens.DownloadsScreen
import eu.kanade.tachiyomi.ui.main.restartApp

internal fun EntryProviderScope<NavKey>.downloadsEntries(
    graph: AppGraph,
    backStack: NavBackStack<NavKey>,
) {
    entry<DownloadsRoute> {
        DownloadsScreen(
            viewModel = viewModel { (graph as DownloadsGraph).downloadsViewModel },
            onBack = { backStack.removeLastOrNull() },
            onStorageClick = { backStack.add(DownloadStorageRoute()) },
            onFolderChoose = { backStack.add(DownloadStorageRoute(isChoosing = true)) },
            modifier = Modifier.fillMaxSize(),
        )
    }

    entry<DownloadStorageRoute> { route ->
        val context = LocalContext.current

        DownloadStorageScreen(
            viewModel = viewModel { (graph as DownloadsGraph).downloadStorageViewModel },
            onBack = { backStack.removeLastOrNull() },
            onRestart = context::restartApp,
            isChoosing = route.isChoosing,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
