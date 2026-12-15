package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind

data class MigrationOnlineCandidates(
    val sourceTitle: String,
    val sourceKind: MediaKind,
    val candidates: List<ScoredMigrationOnlineCandidate>,
    val failedSources: Int,
)
