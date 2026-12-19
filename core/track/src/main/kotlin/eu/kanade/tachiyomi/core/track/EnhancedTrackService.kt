package eu.kanade.tachiyomi.core.track

/**
 * A tracker tied to one kind of source, as J2K's `EnhancedTrackService`: it never asks the user to pick
 * a match, since the source's own work URL names the remote entry. Sources are named by their fully
 * qualified class name, which the app reads from the installed source.
 */
interface EnhancedTrackService {
    /** Fully qualified class names of the sources this tracker works with. */
    val acceptedSources: List<String>

    /** Whether the source of class [sourceClassName] works with this tracker. */
    fun accepts(sourceClassName: String?): Boolean = sourceClassName != null && sourceClassName in acceptedSources

    /** Turns the tracker on without credentials of its own, as J2K's `loginNoop`. */
    fun loginNoop()

    /** The remote entry of the work at [workUrl], or null when the source's server has none or can't be reached. */
    suspend fun match(workUrl: String): TrackSearch?

    /** Whether [track] belongs to the work at [workUrl] of the source of class [sourceClassName]. */
    fun isTrackFrom(
        track: Track,
        workUrl: String,
        sourceClassName: String?,
    ): Boolean = track.trackingUrl == workUrl && accepts(sourceClassName)

    /**
     * [track] moved to the work at [workUrl] of the source of class [newSourceClassName], or null when
     * that source doesn't work with this tracker.
     */
    fun migrateTrack(
        track: Track,
        workUrl: String,
        newSourceClassName: String,
    ): Track? = if (accepts(newSourceClassName)) track.copy(trackingUrl = workUrl) else null
}
