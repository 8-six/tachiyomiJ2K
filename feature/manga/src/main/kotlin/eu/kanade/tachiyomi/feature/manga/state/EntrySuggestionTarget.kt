package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Where a suggestion leads: a source's work opens its details, a tracker's entry searches every source by title. */
sealed interface EntrySuggestionTarget {
    data class Work(
        val key: WorkKey,
        val kind: MediaKind,
    ) : EntrySuggestionTarget

    data class Tracker(
        val trackerId: Int,
        val mediaId: Long,
    ) : EntrySuggestionTarget
}
