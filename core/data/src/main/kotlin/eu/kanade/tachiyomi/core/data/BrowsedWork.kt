package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * A work as a source lists it while browsing: enough to open its details before it joins the library. [memo] is the
 * JSON object the extension keeps with the work, or null when it sent none.
 */
data class BrowsedWork(
    val key: WorkKey,
    val title: String,
    val kind: MediaKind,
    val thumbnailUrl: String? = null,
    val memo: String? = null,
)
