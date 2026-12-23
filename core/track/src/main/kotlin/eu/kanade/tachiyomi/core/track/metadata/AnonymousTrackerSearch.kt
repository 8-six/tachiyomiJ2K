package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackService
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.ConcurrentHashMap
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.coroutines.cancellation.CancellationException

/**
 * Finds a work on trackers that give details without an account, by its title. Only an exact title match is taken,
 * so another series' details are never synced. A match, or that there is none, is kept while the app runs, as J2K
 * does; a failed search is tried again next time.
 */
internal class AnonymousTrackerSearch {
    private val logger = Logger.getLogger(AnonymousTrackerSearch::class.java.name)
    private val matches = ConcurrentHashMap<String, Match>()

    /** The entry of each of [services] whose title is one of [titles], searched by [query]. */
    suspend fun find(
        key: WorkKey,
        services: List<TrackService>,
        query: String,
        titles: Set<String>,
    ): List<Pair<Track, TrackService>> {
        val normalized = titles.map(::normalize).filter { it.isNotEmpty() }.toSet()

        return coroutineScope {
            val searches =
                services.map { service ->
                    async {
                        match(key = key, service = service, query = query, titles = normalized)?.let { it to service }
                    }
                }

            searches.awaitAll().filterNotNull()
        }
    }

    private suspend fun match(
        key: WorkKey,
        service: TrackService,
        query: String,
        titles: Set<String>,
    ): Track? {
        val id = "${key.sourceId}:${key.path}:${service.id}"
        val cached = matches[id]

        return if (cached != null) {
            cached.track
        } else {
            search(id = id, service = service, query = query, titles = titles)
        }
    }

    // A tracker's parser may throw anything for a reply it doesn't expect; one tracker must not stop the others.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun search(
        id: String,
        service: TrackService,
        query: String,
        titles: Set<String>,
    ): Track? =
        try {
            val found =
                service
                    .search(query)
                    .firstOrNull { normalize(it.track.title) in titles }
                    ?.run { track.copy(syncId = service.id) }

            matches[id] = Match(found)
            found
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Tracker ${service.id} could not be searched for details", error)
            null
        }

    private fun normalize(title: String): String = title.lowercase().filter { it.isLetterOrDigit() }

    // A search result, or that there was none; the map can't hold null.
    private data class Match(
        val track: Track?,
    )
}
