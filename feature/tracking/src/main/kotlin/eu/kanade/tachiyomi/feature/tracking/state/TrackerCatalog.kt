package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackService

/**
 * Every tracker of the app in J2K's order, with the installed sources that enhanced trackers depend on.
 * [order] is the user's tracker order, read each time it is asked for, as tracker ids.
 */
class TrackerCatalog(
    val services: List<TrackService>,
    val sources: TrackerSources,
    private val order: () -> List<Int> = { emptyList() },
) {
    fun service(syncId: Int): TrackService? = services.firstOrNull { it.id == syncId }

    /** [services] in the user's order; trackers the order doesn't name keep their place after the named ones. */
    fun ordered(): List<TrackService> {
        val ranks = order().withIndex().associate { (rank, id) -> id to rank }

        return services.sortedBy { ranks[it.id] ?: Int.MAX_VALUE }
    }
}
