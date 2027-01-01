package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

data class MigrationOnlineCandidate(
    val key: WorkKey,
    val sourceName: String,
    val title: String,
    val author: String?,
    val kind: MediaKind,
    val coverUrl: String? = null,
    /** The JSON object the extension keeps with the work, if it sent one. */
    val memo: String? = null,
)
