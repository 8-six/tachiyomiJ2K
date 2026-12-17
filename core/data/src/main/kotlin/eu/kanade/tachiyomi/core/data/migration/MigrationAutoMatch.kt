package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate

/** What the automatic search of one work found; [alternatives] feed "Search manually". */
sealed interface MigrationAutoMatch {
    data class Found(
        val destination: MigrationOnlineCandidate,
        val chapterCount: Int,
        val alternatives: List<MigrationOnlineCandidate>,
        val failedSources: Int,
    ) : MigrationAutoMatch

    data class NotFound(
        val alternatives: List<MigrationOnlineCandidate>,
        val failedSources: Int,
    ) : MigrationAutoMatch

    data object Missing : MigrationAutoMatch
}
