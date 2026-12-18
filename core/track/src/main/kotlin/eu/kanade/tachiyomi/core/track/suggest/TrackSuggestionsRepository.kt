package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.sync.toTrack
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level
import java.util.logging.Logger

/**
 * What the trackers recommend for a work and the series they relate to it, as J2K's details page and suggestions
 * screen ask them: the trackers it is tracked with, and the account-less ones whose entry has its exact title.
 *
 * Answers are kept in memory and in [cache], and a cached answer shows even when [isNetworkAllowed] is false. An
 * answer is cached only when every tracker asked answered, so a passing failure is asked again next time. Trackers
 * come in [services] order.
 */
class TrackSuggestionsRepository(
    private val services: List<TrackService>,
    private val tracking: TrackingRepository,
    private val cache: TrackSuggestionsCache,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val logger = Logger.getLogger(TrackSuggestionsRepository::class.java.name)

    private val memory = ConcurrentHashMap<String, List<TrackSuggestion>>()

    // A title search's answer per work and tracker, a miss too, so a tracker is searched once per work and run.
    private val matches = ConcurrentHashMap<String, Match>()

    /** The trackers with recommendations for [work]; offline, the ones known so far or cached. */
    suspend fun recommenders(
        work: TrackSuggestionWork,
        isNetworkAllowed: Boolean,
    ): List<TrackService> {
        val found = sources(work = work, isNetworkAllowed = isNetworkAllowed) { it.supportsRecommendations }
        val cached =
            services.filter { service ->
                service.supportsRecommendations &&
                    found.none { it.service.id == service.id } &&
                    stored(cacheKey(work.key, recommendationsName(service.id))) != null
            }

        return services.filter { service -> service in cached || found.any { it.service.id == service.id } }
    }

    /** What tracker [syncId] recommends for [work]; null when it can't be asked now or it failed. */
    suspend fun recommendations(
        work: TrackSuggestionWork,
        syncId: Int,
        isNetworkAllowed: Boolean,
    ): List<TrackSuggestion>? {
        val key = cacheKey(work.key, recommendationsName(syncId))

        return stored(key) ?: if (isNetworkAllowed) askRecommendations(work, syncId)?.also { store(key, it) } else null
    }

    /**
     * Every tracker's recommendations taken in turns, for the details page's row; null when none could be asked or
     * cached.
     */
    suspend fun allRecommendations(
        work: TrackSuggestionWork,
        isNetworkAllowed: Boolean,
    ): List<TrackSuggestion>? {
        val lists =
            coroutineScope {
                recommenders(work = work, isNetworkAllowed = isNetworkAllowed)
                    .map { service -> async { recommendations(work, service.id, isNetworkAllowed) } }
                    .awaitAll()
            }.filterNotNull()

        return if (lists.isEmpty()) null else TrackSuggestionMerge.interleave(lists)
    }

    /** The series AniList and MangaBaka relate to [work]; null when they can't be asked now or every one failed. */
    suspend fun relations(
        work: TrackSuggestionWork,
        isNetworkAllowed: Boolean,
    ): List<TrackSuggestion>? {
        val key = cacheKey(work.key, RELATIONS)

        return stored(key) ?: if (isNetworkAllowed) askRelations(work = work, key = key) else null
    }

    private suspend fun askRecommendations(
        work: TrackSuggestionWork,
        syncId: Int,
    ): List<TrackSuggestion>? {
        val source =
            sources(work = work, isNetworkAllowed = true) { it.id == syncId && it.supportsRecommendations }
                .firstOrNull()

        return source?.let {
            ask(it.service) { TrackSuggestionMerge.recommendations(work.titles, it.service.recommendations(it.track)) }
        }
    }

    private suspend fun askRelations(
        work: TrackSuggestionWork,
        key: String,
    ): List<TrackSuggestion>? {
        val answers =
            coroutineScope {
                sources(work = work, isNetworkAllowed = true) { it.supportsRelations }
                    .filter { source -> source.track.mediaId > 0 }
                    .map { source -> async { ask(source.service) { source.service.relations(source.track) } } }
                    .awaitAll()
            }

        val found = TrackSuggestionMerge.relations(work.titles, answers.filterNotNull())

        return when {
            answers.none { it == null } -> found.also { store(key, it) }
            answers.all { it == null } -> null
            else -> found
        }
    }

    private suspend fun sources(
        work: TrackSuggestionWork,
        isNetworkAllowed: Boolean,
        isWanted: (TrackService) -> Boolean,
    ): List<Source> {
        val tracked =
            tracking.getTracking(work.key).mapNotNull { record ->
                services
                    .firstOrNull { it.id == record.syncId && isWanted(it) }
                    ?.let { service -> Source(track = record.toTrack(), service = service) }
            }

        val untracked =
            services.filter { service ->
                service.supportsAnonymousMetadata && isWanted(service) && tracked.none { it.service.id == service.id }
            }

        val matched =
            if (work.isLocal || untracked.isEmpty()) {
                emptyList()
            } else {
                coroutineScope {
                    untracked.map { service -> async { match(work, service, isNetworkAllowed) } }.awaitAll()
                }.filterNotNull()
            }

        return (tracked + matched).sortedBy { source -> services.indexOf(source.service) }
    }

    // J2K takes a tracker's entry only on an exact title match, so another series' suggestions never show.
    private suspend fun match(
        work: TrackSuggestionWork,
        service: TrackService,
        isNetworkAllowed: Boolean,
    ): Source? {
        val key = "${cacheKey(work.key, "")}${service.id}"
        val titles =
            work.titles
                .map(TrackSuggestionMerge::normalized)
                .filter { it.isNotEmpty() }
                .toSet()
        val query = work.titles.firstOrNull { it.isNotBlank() }
        val known = matches[key]

        val match =
            when {
                known != null -> {
                    known
                }

                !isNetworkAllowed || query == null -> {
                    null
                }

                else -> {
                    ask(service) {
                        Match(service.search(query).firstOrNull { it.track.title.isNamedIn(titles) })
                    }
                }
            }

        match?.let { matches[key] = it }

        return match?.found?.let { found -> Source(track = found.track.copy(syncId = service.id), service = service) }
    }

    private suspend fun <T> ask(
        service: TrackService,
        call: suspend () -> T,
    ): T? =
        try {
            call()
        } catch (error: IOException) {
            logger.log(Level.WARNING, "Suggestions of tracker ${service.id} failed", error)
            null
        }

    private suspend fun stored(key: String): List<TrackSuggestion>? =
        memory[key] ?: withContext(ioDispatcher) { cache.read(key) }?.also { memory[key] = it }

    private suspend fun store(
        key: String,
        items: List<TrackSuggestion>,
    ) {
        memory[key] = items
        withContext(ioDispatcher) { cache.write(key, items) }
    }

    private data class Source(
        val track: Track,
        val service: TrackService,
    )

    private data class Match(
        val found: TrackSearch?,
    )

    private companion object {
        const val RELATIONS = "relations"

        const val HASH_CHARS = 16

        fun recommendationsName(syncId: Int): String = "tracker_$syncId"

        fun String.isNamedIn(titles: Set<String>): Boolean = TrackSuggestionMerge.normalized(this) in titles

        // A work's path can hold any character, so the file name takes a hash of it.
        fun cacheKey(
            key: WorkKey,
            name: String,
        ): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(key.path.toByteArray())
            val hash = digest.joinToString("") { byte -> "%02x".format(byte) }.take(HASH_CHARS)

            return "${key.sourceId}_${hash}_$name"
        }
    }
}
