@file:Suppress(
    "BooleanPropertyNaming", // Capability flags keep the names of J2K and SPEC, such as supportsNovels.
    "TooManyFunctions", // The whole tracker contract of J2K's TrackService.
)

package eu.kanade.tachiyomi.core.track

import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.domain.library.TrackingStatus

/**
 * One tracker. Implementations keep J2K's endpoints, payloads and status, score and date mappings.
 *
 * Every call that talks to the tracker is cancellable and throws [TrackerException] for what the
 * tracker refused, or an [java.io.IOException] when the network failed.
 */
abstract class TrackService(
    val id: Int,
    protected val credentials: TrackCredentials,
) {
    /** The tracker's name, a brand name shown as is. */
    abstract val name: String

    open val supportsReadingDates: Boolean = false

    open val supportsPrivateTracking: Boolean = false

    /** Whether the tracker tracks novels too. Only these trackers are offered for a novel. */
    open val supportsNovels: Boolean = false

    /** Whether an entry can be deleted from the user's list on the tracker. */
    open val canRemoveFromService: Boolean = false

    /** Whether [metadata] is implemented by this tracker. */
    open val supportsMetadata: Boolean = false

    /** Whether [search] and [metadata] also work without an account, so details can be synced when not logged in. */
    open val supportsAnonymousMetadata: Boolean = false

    /** Whether [recommendations] is implemented by this tracker. */
    open val supportsRecommendations: Boolean = false

    /** Whether [relations] is implemented by this tracker. */
    open val supportsRelations: Boolean = false

    /** The statuses in the order the picker shows them. */
    abstract val statuses: List<Int>

    abstract val completedStatus: Int

    abstract val readingStatus: Int

    abstract val planningStatus: Int

    open val onHoldStatus: Int = NO_STATUS

    open val droppedStatus: Int = NO_STATUS

    open val rereadingStatus: Int = NO_STATUS

    val username: String
        get() = credentials.username(id)

    protected val password: String
        get() = credentials.password(id)

    open val isLogged: Boolean
        get() = username.isNotEmpty() && password.isNotEmpty()

    abstract fun statusLabel(status: Int): TrackStatusLabel?

    /** The status in the library's own terms, for grouping and filtering by tracking status. */
    abstract fun globalStatus(status: Int): TrackingStatus?

    abstract fun scoreList(): List<String>

    open fun indexToScore(index: Int): Float = index.toFloat()

    open fun get10PointScore(score: Float): Float = score

    abstract fun displayScore(track: Track): String

    abstract suspend fun add(track: Track): Track

    abstract suspend fun update(
        track: Track,
        setToRead: Boolean = false,
    ): Track

    abstract suspend fun bind(track: Track): Track

    abstract suspend fun search(query: String): List<TrackSearch>

    /** Searches for [query]; with [novel], novels instead of manga. A tracker without novels searches manga. */
    open suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> = search(query)

    abstract suspend fun refresh(track: Track): Track

    /** The series the tracker recommends for [track], for the work page's suggestions. Works without an account. */
    open suspend fun recommendations(track: Track): List<TrackSearch> = emptyList()

    /** The sequels, prequels and other series the tracker relates to [track]'s. Works without an account. */
    open suspend fun relations(track: Track): List<TrackRelation> = emptyList()

    /**
     * The series information of a tracked entry, so the work's details can be filled in or synced. Only trackers
     * that [supportsMetadata] implement it; the others throw [UnsupportedOperationException].
     */
    open suspend fun metadata(track: Track): TrackWorkMetadata = throw UnsupportedOperationException()

    /**
     * Every cover the tracker has for [track]'s series, for the editor to offer. Only the one [metadata] gives, unless
     * the tracker keeps more.
     */
    open suspend fun covers(track: Track): List<TrackWorkMetadata.CoverCandidate> = metadata(track).coverCandidates()

    abstract suspend fun login(
        username: String,
        password: String,
    )

    open suspend fun removeFromService(track: Track): Boolean = false

    open fun logout() {
        credentials.clear(id)
    }

    /** [track] with its status moved on by reading, as J2K's `updateTrackStatus`. */
    fun updateTrackStatus(
        track: Track,
        setToReadStatus: Boolean,
        setToComplete: Boolean = false,
        mustReadToComplete: Boolean = false,
    ): Track {
        val read =
            if (setToReadStatus && track.status == planningStatus && track.lastChapterRead != 0f) {
                track.copy(status = readingStatus)
            } else {
                track
            }

        // A finished reread completes the entry again too.
        val isCompletable =
            !mustReadToComplete || read.status == readingStatus || read.status == rereadingStatus
        val isFinished = read.totalChapters != 0 && read.lastChapterRead.toInt() == read.totalChapters

        return if (setToComplete && isCompletable && isFinished) read.copy(status = completedStatus) else read
    }

    protected fun saveCredentials(
        username: String,
        password: String,
    ) {
        credentials.saveCredentials(id, username, password)
    }

    companion object {
        /** A status the tracker doesn't have. */
        const val NO_STATUS = -1
    }
}
