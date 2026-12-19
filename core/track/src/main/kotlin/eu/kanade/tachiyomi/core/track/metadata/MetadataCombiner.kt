package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.Field
import kotlin.coroutines.cancellation.CancellationException

/**
 * Asks the trackers of a series for its details in turn and combines what they say: the first tracker that has a
 * detail provides it. Only as many trackers are asked as it takes.
 */
object MetadataCombiner {
    /** A tracker to ask, with [fields], the details it may provide according to the settings. */
    data class Source<T>(
        val tracker: T,
        val fields: Set<Field>,
    )

    /**
     * What the trackers said together in [metadata], null if none could be asked, and in [failures] which trackers
     * couldn't be asked and why, by the id [combine]'s `idOf` gave.
     */
    data class Result(
        val metadata: TrackWorkMetadata?,
        val failures: List<Pair<Int, String>>,
    )

    /**
     * @param T the trackers, or whatever stands for them.
     * @param sources in the order they should be asked.
     * @param wanted the details that are to be synced at all.
     * @param fillGaps whether trackers after the first are asked for what the first lacks. If not, only one is asked.
     * @param wantAllCovers whether every tracker with a cover is asked, as the best of all covers is wanted and not
     *   the first. Trackers are then asked even when everything else is there already.
     * @param idOf the id that failures are reported by.
     * @param fetch gets the details of a tracker, already limited to what it may provide. Its failure is kept in
     *   [Result.failures] and doesn't stop the others; a cancellation is never caught.
     */
    @Suppress(
        "LongParameterList", // J2K's signature: every flag is a separate setting of the user's.
        "TooGenericExceptionCaught", // Any tracker failure is reported and the others still run; cancellation isn't.
    )
    suspend fun <T> combine(
        sources: List<Source<T>>,
        wanted: Set<Field>,
        fillGaps: Boolean,
        wantAllCovers: Boolean,
        idOf: (T) -> Int,
        fetch: suspend (T) -> TrackWorkMetadata,
    ): Result {
        var merged: TrackWorkMetadata? = null
        val failures = mutableListOf<Pair<Int, String>>()
        var hasAskedOne = false

        for (source in sources) {
            // What this tracker could add that isn't there yet.
            val missing = wanted.filter { merged?.has(it) != true }.toSet()
            val isCoverWanted = wantAllCovers && Field.COVER in wanted && Field.COVER in source.fields
            val isUseful = isCoverWanted || source.fields.any { it in missing }
            // Without filling gaps the first one is all there is, apart from covers if they are compared.
            val isSkipped = hasAskedOne && !fillGaps && !isCoverWanted

            if (isUseful && !isSkipped) {
                try {
                    val metadata = fetch(source.tracker)

                    merged = merged?.fillGapsFrom(metadata) ?: metadata
                    hasAskedOne = true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failures += idOf(source.tracker) to (e.message ?: e.javaClass.simpleName)
                }
            }
        }

        return Result(metadata = merged, failures = failures)
    }
}
