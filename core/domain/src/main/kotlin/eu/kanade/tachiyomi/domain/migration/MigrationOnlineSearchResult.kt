package eu.kanade.tachiyomi.domain.migration

data class MigrationOnlineSearchResult(
    val candidates: List<MigrationOnlineCandidate>,
    val failedSources: Int,
)
