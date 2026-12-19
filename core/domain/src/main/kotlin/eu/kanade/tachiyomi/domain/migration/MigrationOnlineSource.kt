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

    /** A search limited to the picked sources; a lookup without source choice searches them all. */
    suspend fun search(request: MigrationOnlineSearchRequest): MigrationOnlineSearchResult =
        search(
            title = request.query,
            author = request.author,
            kind = request.kind,
            excludedSourceId = request.excludedSourceId,
        )

    /** The installed sources of [kind], for the target source picker. */
    fun sources(kind: MediaKind): List<MigrationSourceOption> = emptyList()

    suspend fun fetch(candidate: MigrationOnlineCandidate): MigrationOnlineDestination?
}
