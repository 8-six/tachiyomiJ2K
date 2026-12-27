package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.ScoredMigrationCandidate

data class MigrationCandidates(
    val candidates: List<ScoredMigrationCandidate>,
)
