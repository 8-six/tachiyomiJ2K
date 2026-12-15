package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.migration.ScoredMigrationCandidate

data class MigrationCandidates(
    val sourceTitle: String,
    val sourceKind: MediaKind,
    val candidates: List<ScoredMigrationCandidate>,
)
