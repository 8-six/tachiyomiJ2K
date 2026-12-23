package eu.kanade.tachiyomi.feature.recents

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpdatesViewModel

/** Merged into the app graph; the navigation entries read the ViewModels from it. */
@ContributesTo(AppScope::class)
interface RecentsGraph {
    val historyViewModel: HistoryViewModel
    val updatesViewModel: UpdatesViewModel
    val upcomingViewModel: UpcomingViewModel
    val recentsViewModel: RecentsViewModel
    val recentsOptionsViewModel: RecentsOptionsViewModel
}
