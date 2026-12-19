package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One work's overrides before a bulk edit. [custom] is null when the work had no override row; the cover is not
 * kept because a bulk edit never changes or drops it.
 */
data class WorkEditBackup(
    val key: WorkKey,
    val custom: WorkCustomInfo?,
    val viewerFlags: Long,
)
