package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate

data class ScoredMigrationOnlineCandidate(
    val candidate: MigrationOnlineCandidate,
    val score: Double,
)
