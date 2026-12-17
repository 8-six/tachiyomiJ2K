package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackService

/** Every tracker of the app in J2K's order, with the installed sources that enhanced trackers depend on. */
class TrackerCatalog(
    val services: List<TrackService>,
    val sources: TrackerSources,
) {
    fun service(syncId: Int): TrackService? = services.firstOrNull { it.id == syncId }
}
