package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A work the source found for the details screen's suggestions row. */
data class EntrySuggestion(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val thumbnailUrl: String? = null,
)
