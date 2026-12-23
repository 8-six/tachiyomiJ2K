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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * J2K's automatic match (`MigrationListController.runMigrations`). "First source" asks the picked sources one at a
 * time, in their order, and stops at the first one whose best title match loads with chapters. "Most chapters" asks
 * them all, three at a time, and keeps the longest. Only the winner is written.
 */
internal class MigrationAutoMatcher(
    private val onlineSource: MigrationOnlineSource,
    private val import: suspend (MigrationOnlineCandidate, MigrationOnlineDestination) -> Boolean,
) {
    suspend fun match(
        work: MigrationWorkSummary,
        options: MigrationSearchOptions,
    ): MigrationAutoMatch {
        val asked = askedSources(work = work, sourceIds = options.sourceIds)
        val search = Search(work = work, query = options.automaticQuery(work.title))
        val winner =
            if (options.isMostChapters) {
                mostChapters(search = search, sourceIds = asked)
            } else {
                firstLoaded(search = search, sourceIds = asked)
            }

        return if (winner == null) {
            MigrationAutoMatch.NotFound(alternatives = search.alternatives, failedSources = search.failedSources)
        } else {
            MigrationAutoMatch.Found(
                destination = winner.candidate,
                chapterCount = winner.destination.chapters.size,
                alternatives = search.alternatives,
                failedSources = search.failedSources,
            )
        }
    }

    // The work's own source is left out unless it is the only one picked, as J2K does.
    private fun askedSources(
        work: MigrationWorkSummary,
        sourceIds: List<Long>?,
    ): List<Long> {
        val picked = sourceIds ?: onlineSource.sources(work.kind).map { option -> option.id }

        return if (picked.size == 1) picked else picked - work.key.sourceId
    }

    private suspend fun firstLoaded(
        search: Search,
        sourceIds: List<Long>,
    ): Loaded? {
        for (sourceId in sourceIds) {
            val loaded = bestOf(search = search, sourceId = sourceId)?.let { candidate -> load(candidate) }

            if (loaded != null && import(loaded.candidate, loaded.destination)) return loaded
        }

        return null
    }

    private suspend fun mostChapters(
        search: Search,
        sourceIds: List<Long>,
    ): Loaded? {
        val permits = Semaphore(MAX_CONCURRENT_SOURCES)
        val loaded =
            coroutineScope {
                val tasks =
                    sourceIds.map { sourceId ->
                        async {
                            permits.withPermit {
                                bestOf(search = search, sourceId = sourceId)?.let { candidate -> load(candidate) }
                            }
                        }
                    }

                tasks.awaitAll().filterNotNull()
            }

        val winner = loaded.maxByOrNull { entry -> entry.destination.chapters.size }

        return winner?.takeIf { entry -> import(entry.candidate, entry.destination) }
    }

    private suspend fun bestOf(
        search: Search,
        sourceId: Long,
    ): MigrationOnlineCandidate? {
        val work = search.work
        val found =
            onlineSource.search(
                MigrationOnlineSearchRequest(
                    query = search.query,
                    author = work.author,
                    kind = work.kind,
                    excludedSourceId = work.key.sourceId,
                    sourceIds = listOf(sourceId),
                ),
            )
        val eligible = found.candidates.filter { candidate -> candidate.kind == work.kind && candidate.key != work.key }
        // J2K takes the only result of a source whatever its title: sites answer to alternative titles too.
        val ranked = if (found.candidates.size == 1) eligible else rank(work = work, eligible = eligible)

        search.record(candidates = ranked, failed = found.failedSources)

        return ranked.firstOrNull()
    }

    private fun rank(
        work: MigrationWorkSummary,
        eligible: List<MigrationOnlineCandidate>,
    ): List<MigrationOnlineCandidate> {
        val byKey = eligible.associateBy { candidate -> candidate.key }

        val ranked =
            MigrationCandidateRanker.rank(
                queryTitle = work.title,
                queryAuthor = work.author,
                kind = work.kind,
                candidates = eligible.map(MigrationOnlineCandidate::toCandidate),
            )

        return ranked.mapNotNull { scored -> byKey[scored.candidate.key] }.distinctBy { candidate -> candidate.key }
    }

    private suspend fun load(candidate: MigrationOnlineCandidate): Loaded? =
        // J2K refuses a destination without chapters ("No chapters found, this series cannot be used for migration").
        onlineSource
            .fetch(candidate)
            ?.takeIf { destination -> destination.chapters.isNotEmpty() }
            ?.let { destination -> Loaded(candidate = candidate, destination = destination) }

    /** One work's search and what the asked sources answered so far. */
    private class Search(
        val work: MigrationWorkSummary,
        val query: String,
    ) {
        private val found = MutableStateFlow(Answers())

        val alternatives: List<MigrationOnlineCandidate>
            get() = found.value.candidates

        val failedSources: Int
            get() = found.value.failed

        fun record(
            candidates: List<MigrationOnlineCandidate>,
            failed: Int,
        ) {
            found.update { answers ->
                Answers(candidates = answers.candidates + candidates, failed = answers.failed + failed)
            }
        }
    }

    private data class Answers(
        val candidates: List<MigrationOnlineCandidate> = emptyList(),
        val failed: Int = 0,
    )

    private data class Loaded(
        val candidate: MigrationOnlineCandidate,
        val destination: MigrationOnlineDestination,
    )

    private companion object {
        const val MAX_CONCURRENT_SOURCES = 3
    }
}

/** The ranker reads titles and authors only; an online result has no chapter list yet. */
internal fun MigrationOnlineCandidate.toCandidate(): MigrationCandidate =
    MigrationCandidate(key = key, title = title, author = author, kind = kind, chapterCount = 0)
