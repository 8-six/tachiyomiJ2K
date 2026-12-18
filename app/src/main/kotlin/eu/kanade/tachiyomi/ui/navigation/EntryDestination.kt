package eu.kanade.tachiyomi.ui.navigation

import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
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
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.AppGraph
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.manga.EntryGraph
import eu.kanade.tachiyomi.feature.manga.screens.EntryScreen
import eu.kanade.tachiyomi.feature.manga.screens.EntryTracking
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsViewModel
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import eu.kanade.tachiyomi.feature.tracking.TrackingGraph
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
import eu.kanade.tachiyomi.feature.tracking.screens.TrackingSheet
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetViewModel

/**
 * The details screen with J2K's tracking sheet over it. The sheet comes from :feature:tracking, so the details module
 * only knows the button; its log-in action opens Settings > Tracking.
 *
 * The destination owns the ViewModels and hands each to the one screen that shows it.
 */
@Suppress("ViewModelForwarding", "LongParameterList") // The route's inputs and the three ViewModels it hosts.
@SuppressLint("ComposeViewModelForwarding")
@Composable
internal fun EntryDestination(
    graph: AppGraph,
    route: EntryRoute,
    backStack: NavBackStack<NavKey>,
    modifier: Modifier = Modifier,
    entryViewModel: EntryViewModel = viewModel { (graph as EntryGraph).entryViewModelFactory.create(route.key()) },
    suggestionsViewModel: EntrySuggestionsViewModel =
        viewModel { (graph as EntryGraph).entrySuggestionsViewModelFactory.create(route.key()) },
    trackingViewModel: TrackingSheetViewModel =
        viewModel { (graph as TrackingGraph).trackingSheetViewModelFactory.create(route.key()) },
) {
    val trackingState by trackingViewModel.state.collectAsStateWithLifecycle()
    var isTrackingOpen by rememberSaveable { mutableStateOf(false) }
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

    EntryScreen(
        viewModel = entryViewModel,
        suggestionsViewModel = suggestionsViewModel,
        onChapterClick = { chapterPath, kind ->
            backStack.add(readerRoute(route = route, chapterPath = chapterPath, kind = kind))
        },
        onMigrate = { backStack.add(MigrationRoute(sourceId = route.sourceId, path = route.path)) },
        modifier = modifier,
        onSearch = { query, sourceName ->
            val search =
                sourceName?.let { name ->
                    SourceRoute(
                        sourceId = route.sourceId,
                        name = name,
                        search = SearchHistoryEntry(id = 0L, query = query, sourceId = route.sourceId),
                    )
                }

            backStack.add(search ?: GlobalSearchRoute(query))
        },
        tracking = tracking,
        onSuggestionOpen = { key -> backStack.add(EntryRoute(sourceId = key.sourceId, path = key.path)) },
    )

    if (isTrackingOpen) {
        TrackingSheet(
            viewModel = trackingViewModel,
            actions =
                remember(trackingViewModel, backStack) {
                    TrackingSheetActions(
                        onEvent = trackingViewModel::onEvent,
                        onLogin = {
                            isTrackingOpen = false
                            backStack.add(SettingsRoute(section = SettingsSection.TRACKING))
                        },
                    )
                },
            onDismiss = { isTrackingOpen = false },
        )
    }
}

private fun EntryRoute.key(): WorkKey = WorkKey(sourceId = sourceId, path = path)
