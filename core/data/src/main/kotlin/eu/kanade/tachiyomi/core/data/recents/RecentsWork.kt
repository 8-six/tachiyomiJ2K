package eu.kanade.tachiyomi.core.data.recents

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The work shown on a Recents, History or Updates row, with its custom title when it has one. */
data class RecentsWork(
    val id: Long,
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val coverUrl: String?,
    val isFavorite: Boolean,
)
