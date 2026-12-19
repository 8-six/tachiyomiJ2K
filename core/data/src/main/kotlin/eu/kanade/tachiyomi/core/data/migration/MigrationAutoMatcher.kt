package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.domain.migration.MigrationCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationCandidateRanker
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSearchRequest
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * J2K's automatic match (`MigrationListController.runMigrations`): the best title match of each picked source, in
 * source order. "First source" takes the first one whose details and chapters load; "most chapters" loads the best
 * match of every source, three at a time, and keeps the one with the most chapters. Only the winner is written.
 */
internal class MigrationAutoMatcher(
    private val onlineSource: MigrationOnlineSource,
    private val import: suspend (MigrationOnlineCandidate, MigrationOnlineDestination) -> Boolean,
) {
    suspend fun match(
        work: MigrationWorkSummary,
        options: MigrationSearchOptions,
    ): MigrationAutoMatch {
        val query = options.query?.run { trim().ifEmpty { null } } ?: work.title
        val found =
            onlineSource.search(
                MigrationOnlineSearchRequest(
                    query = query,
                    author = work.author,
                    kind = work.kind,
                    excludedSourceId = work.key.sourceId,
                    sourceIds = options.sourceIds,
                ),
            )
        val ranked = rank(query = query, work = work, found = found.candidates)
        val perSource = bestPerSource(ranked = ranked, sourceIds = options.sourceIds)
        val winner =
            if (options.isMostChapters) {
                mostChapters(perSource)
            } else {
                firstLoaded(perSource)
            }

        return if (winner == null) {
            MigrationAutoMatch.NotFound(alternatives = ranked, failedSources = found.failedSources)
        } else {
            MigrationAutoMatch.Found(
                destination = winner.candidate,
                chapterCount = winner.destination.chapters.size,
                alternatives = ranked,
                failedSources = found.failedSources,
            )
        }
    }

    private fun rank(
        query: String,
        work: MigrationWorkSummary,
        found: List<MigrationOnlineCandidate>,
    ): List<MigrationOnlineCandidate> {
        val eligible = found.filter { candidate -> candidate.kind == work.kind && candidate.key != work.key }
        val byKey = eligible.associateBy { candidate -> candidate.key }
        val pool =
            eligible.map { candidate ->
                MigrationCandidate(
                    key = candidate.key,
                    title = candidate.title,
                    author = candidate.author,
                    kind = candidate.kind,
                    chapterCount = 0,
                )
            }

        return MigrationCandidateRanker
            .rank(queryTitle = query, queryAuthor = work.author, kind = work.kind, candidates = pool)
            .mapNotNull { scored -> byKey[scored.candidate.key] }
            .distinctBy { candidate -> candidate.key }
    }

    private fun bestPerSource(
        ranked: List<MigrationOnlineCandidate>,
        sourceIds: List<Long>?,
    ): List<MigrationOnlineCandidate> {
        val best = ranked.distinctBy { candidate -> candidate.key.sourceId }

        return if (sourceIds == null) {
            best
        } else {
            best.sortedBy { candidate -> sourceIds.indexOf(candidate.key.sourceId).takeIf { it >= 0 } ?: Int.MAX_VALUE }
        }
    }

    private suspend fun firstLoaded(candidates: List<MigrationOnlineCandidate>): Loaded? {
        for (candidate in candidates) {
            val loaded = load(candidate)

            if (loaded != null && import(loaded.candidate, loaded.destination)) return loaded
        }

        return null
    }

    private suspend fun mostChapters(candidates: List<MigrationOnlineCandidate>): Loaded? {
        val semaphore = Semaphore(MAX_CONCURRENT_FETCHES)
        val loaded =
            coroutineScope {
                candidates
                    .map { candidate -> async { semaphore.withPermit { load(candidate) } } }
                    .awaitAll()
                    .filterNotNull()
            }

        val winner = loaded.maxByOrNull { entry -> entry.destination.chapters.size }

        return winner?.takeIf { entry -> import(entry.candidate, entry.destination) }
    }

    private suspend fun load(candidate: MigrationOnlineCandidate): Loaded? =
        // J2K refuses a destination without chapters ("No chapters found, this series cannot be used for migration").
        onlineSource
            .fetch(candidate)
            ?.takeIf { destination -> destination.chapters.isNotEmpty() }
            ?.let { destination -> Loaded(candidate = candidate, destination = destination) }

    private data class Loaded(
        val candidate: MigrationOnlineCandidate,
        val destination: MigrationOnlineDestination,
    )

    private companion object {
        const val MAX_CONCURRENT_FETCHES = 3
    }
}
