package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.Chapter

data class MigrationDestination(
    val candidate: MigrationCandidate,
    val chapters: List<Chapter> = emptyList(),
    val history: List<MigrationReadHistory> = emptyList(),
    val tracking: List<MigrationTracking> = emptyList(),
)
