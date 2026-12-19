package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.WorkKey

data class MigrationBatchResult(
    val source: WorkKey,
    val outcome: MigrationBatchOutcome,
)
