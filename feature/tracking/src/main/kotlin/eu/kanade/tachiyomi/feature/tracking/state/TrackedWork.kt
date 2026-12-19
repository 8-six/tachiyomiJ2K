package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.track.NewTrackInfo

/** What tracking needs of the work: its title to search, its kind and what the reader has read of it. */
data class TrackedWork(
    val title: String,
    val kind: MediaKind,
    val readInfo: NewTrackInfo,
)
