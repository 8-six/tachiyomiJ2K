package eu.kanade.tachiyomi.domain.migration

import eu.kanade.tachiyomi.core.domain.MediaKind

/** Online lookup used by migration: searches installed sources and fetches one destination's details and chapters. */
interface MigrationOnlineSource {
    suspend fun search(
        title: String,
        author: String?,
        kind: MediaKind,
        excludedSourceId: Long,
    ): MigrationOnlineSearchResult

    suspend fun fetch(candidate: MigrationOnlineCandidate): MigrationOnlineDestination?
}
