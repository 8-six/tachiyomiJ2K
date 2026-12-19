package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey

/** One work of the batch and the destination the user kept for it; a null [destination] skips the work. */
data class MigrationBatchSelection(
    val source: WorkKey,
    val destination: WorkKey?,
)
