package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchRequest
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchResult
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import eu.kanade.tachiyomi.domain.migration.MigrationSourceOption

/** A fake set of installed sources: search results by query and destinations by candidate path. */
internal class ScriptedOnlineSource(
    private val results: Map<String, List<MigrationOnlineCandidate>> = emptyMap(),
    private val destinations: Map<String, MigrationOnlineDestination> = emptyMap(),
    private val options: List<MigrationSourceOption> =
        results.values
            .flatten()
            .map { candidate -> candidate.key.sourceId }
            .distinct()
            .map { id -> MigrationSourceOption(id = id, name = "Source $id") },
    private val failedSources: Int = 0,
) : MigrationOnlineSource {
    val requests = mutableListOf<MigrationOnlineSearchRequest>()
    val fetched = mutableListOf<String>()

    override suspend fun search(
        title: String,
        author: String?,
        kind: MediaKind,
        excludedSourceId: Long,
    ): MigrationOnlineSearchResult =
        search(
            MigrationOnlineSearchRequest(
                query = title,
                author = author,
                kind = kind,
                excludedSourceId = excludedSourceId,
            ),
        )

    override suspend fun search(request: MigrationOnlineSearchRequest): MigrationOnlineSearchResult {
        requests += request
        val picked = request.sourceIds
        val found =
            results[request.query].orEmpty().filter { candidate ->
                (request.isOwnSourceSearched || candidate.key.sourceId != request.excludedSourceId) &&
                    (picked == null || candidate.key.sourceId in picked)
            }

        return MigrationOnlineSearchResult(candidates = found, failedSources = failedSources)
    }

    override fun sources(kind: MediaKind): List<MigrationSourceOption> = options

    override suspend fun fetch(candidate: MigrationOnlineCandidate): MigrationOnlineDestination? {
        fetched += candidate.key.path

        return destinations[candidate.key.path]
    }
}
