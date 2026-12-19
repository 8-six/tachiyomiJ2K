package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The work suggestions are found for. [titles] are its names, the shown one first; trackers it isn't tracked with
 * are matched by them, unless the work [isLocal], as in J2K.
 */
data class TrackSuggestionWork(
    val key: WorkKey,
    val titles: List<String>,
    val isLocal: Boolean = false,
)
