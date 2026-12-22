package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Asks trackers for a work's details and covers at the same time, for the editor's offers. */
internal object TrackerLookup {
    /** What [service] said; [isFailed] when either call failed, and what the other one gave stays. */
    data class Answer(
        val service: TrackService,
        val details: TrackWorkMetadata?,
        val covers: List<CoverCandidate>,
        val isFailed: Boolean,
    )

    suspend fun ask(sources: List<Pair<Track, TrackService>>): List<Answer> =
        coroutineScope {
            val answers =
                sources.map { (track, service) ->
                    async {
                        val details = async { attempt { service.metadata(track).withCoverSource(service.id) } }
                        val covers = attempt { service.covers(track).map { cover -> cover.copy(source = service.id) } }
                        val found = details.await()

                        Answer(
                            service = service,
                            details = found,
                            covers = covers.orEmpty(),
                            isFailed = found == null || covers == null,
                        )
                    }
                }

            answers.awaitAll()
        }

    // Null when the tracker failed. A broken answer fails like a lost connection: neither may stop the editor.
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private suspend fun <T : Any> attempt(call: suspend () -> T): T? =
        try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
}
