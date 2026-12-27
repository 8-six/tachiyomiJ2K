package eu.kanade.tachiyomi.core.data.migration

data class MigrationOnlineCandidates(
    val candidates: List<ScoredMigrationOnlineCandidate>,
    val failedSources: Int,
)
