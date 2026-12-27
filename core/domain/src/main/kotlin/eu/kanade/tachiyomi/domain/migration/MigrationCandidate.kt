package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

data class MigrationCandidate(
    val key: WorkKey,
    val title: String,
    val author: String?,
    val kind: MediaKind,
    val chapterCount: Int,
    val coverUrl: String? = null,
)
