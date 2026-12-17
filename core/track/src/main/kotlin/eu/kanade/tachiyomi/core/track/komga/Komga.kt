package eu.kanade.tachiyomi.core.track.komga

import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * Komga, the user's own comics server, tracked through the Komga source: the work URL of a series or
 * read list is the tracked entry, so the user never picks a match. There is no account of its own:
 * login only turns the tracker on, as in J2K.
 *
 * [client] must resolve names with the system DNS, never DNS over HTTPS, which can't reach a server
 * on a local address or a bare IP: J2K built this tracker's client with `Dns.SYSTEM`, so the app
 * passes such a client. Komga's authentication is left to that client too, as in J2K: this tracker
 * adds no header of its own.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService and EnhancedTrackService.
class Komga(
    credentials: TrackCredentials,
    client: OkHttpClient,
) : TrackService(TrackerIds.KOMGA, credentials),
    EnhancedTrackService {
    private val api = KomgaApi(client)

    override val name: String = "Komga"

    override val statuses: List<Int> = listOf(UNREAD, READING, COMPLETED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = UNREAD

    override val acceptedSources: List<String> = listOf(KOMGA_SOURCE)

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            UNREAD -> TrackStatusLabel.UNREAD
            READING -> TrackStatusLabel.CURRENTLY_READING
            COMPLETED -> TrackStatusLabel.COMPLETED
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            UNREAD -> TrackingStatus.PLANNED
            READING -> TrackingStatus.READING
            COMPLETED -> TrackingStatus.COMPLETED
            else -> null
        }

    /** Komga has no scores. */
    override fun scoreList(): List<String> = emptyList()

    override fun displayScore(track: Track): String = ""

    /**
     * Sends [track]'s progress and returns the entry as Komga then has it. The caller has already
     * started the track from the library with `withNewTrackInfo`, where J2K's `add` read the database
     * itself; the status is set to reading as J2K does, though Komga works it out from the progress.
     */
    override suspend fun add(track: Track): Track = api.updateProgress(track.copy(status = READING))

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track = api.updateProgress(updateTrackStatus(track = track, setToReadStatus = setToRead))

    /** The entry is the source's own work, so there is nothing to look up: [track] is bound as it is. */
    override suspend fun bind(track: Track): Track = track

    /** Komga is never searched: its entries come from [match]. J2K left this unimplemented; nothing is found. */
    override suspend fun search(query: String): List<TrackSearch> = emptyList()

    /** [track] with the progress, status and chapter count Komga has for it. */
    override suspend fun refresh(track: Track): Track {
        val remote = api.getTrackSearch(track.trackingUrl).track

        return track.withPersonalFrom(remote).copy(totalChapters = remote.totalChapters)
    }

    /** Turns the tracker on; the user name and password aren't used, as in J2K. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        loginNoop()
    }

    // isLogged checks that credentials are saved: dummy, unused ones turn the tracker on, as in J2K.
    override fun loginNoop() {
        saveCredentials(username = DUMMY_USERNAME, password = DUMMY_PASSWORD)
    }

    /**
     * The entry at [workUrl] with the user's progress, or null when it can't be read: the server is
     * unreachable or refuses, the answer is malformed or [workUrl] isn't a URL, as J2K's catch-all did.
     */
    override suspend fun match(workUrl: String): TrackSearch? =
        try {
            api.getTrackSearch(workUrl)
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    companion object {
        const val UNREAD = 1
        const val READING = 2
        const val COMPLETED = 3

        /** The class of the Komga source extension. */
        const val KOMGA_SOURCE = "eu.kanade.tachiyomi.extension.all.komga.Komga"

        private const val DUMMY_USERNAME = "user"
        private const val DUMMY_PASSWORD = "pass"
    }
}
