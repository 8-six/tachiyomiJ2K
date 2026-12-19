package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationFlags
import eu.kanade.tachiyomi.domain.migration.MigrationMode

internal data class PlanRequest(
    val source: WorkKey,
    val destination: WorkKey,
    val mode: MigrationMode,
    val now: Long,
    val flags: MigrationFlags = MigrationFlags(),
)
