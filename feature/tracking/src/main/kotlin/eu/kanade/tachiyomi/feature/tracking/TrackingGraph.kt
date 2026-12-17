package eu.kanade.tachiyomi.feature.tracking

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginSessions
import eu.kanade.tachiyomi.feature.tracking.state.TrackersViewModel
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetViewModelFactory

@ContributesTo(AppScope::class)
interface TrackingGraph {
    val trackingSheetViewModelFactory: TrackingSheetViewModelFactory

    val trackersViewModel: TrackersViewModel

    /** The browser logins in progress, which the app's redirect activity finishes. */
    val trackerLoginSessions: TrackerLoginSessions
}
