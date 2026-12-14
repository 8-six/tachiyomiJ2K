package eu.kanade.tachiyomi.domain.migration

data class ScoredMigrationCandidate(
    val candidate: MigrationCandidate,
    val score: Double,
)
