package eu.kanade.tachiyomi.core.track.suwayomi

import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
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
 * Suwayomi, the user's own Tachidesk server, which tracks what is read through the Tachidesk source. The
 * server address and Basic login are that source's settings, read through [sourceSettings].
 *
 * The app must pass a [client] without DNS over HTTPS, as J2K built it with `Dns.SYSTEM`: the server is
 * usually on a local address that a DoH resolver can't answer.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService and EnhancedTrackService.
class Suwayomi(
    credentials: TrackCredentials,
    client: OkHttpClient,
    sourceSettings: EnhancedSourceSettings,
) : TrackService(TrackerIds.SUWAYOMI, credentials),
    EnhancedTrackService {
    private val api = TachideskApi(client = client, sourceSettings = sourceSettings)

    override val name: String = "Suwayomi"

    override val statuses: List<Int> = listOf(UNREAD, READING, COMPLETED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = UNREAD

    override val acceptedSources: List<String> = listOf("eu.kanade.tachiyomi.extension.all.tachidesk.Tachidesk")

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            UNREAD -> TrackStatusLabel.UNREAD
            READING -> TrackStatusLabel.READING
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

    override fun scoreList(): List<String> = emptyList()

    override fun displayScore(track: Track): String = ""

    /**
     * Marks the server's chapters read up to the last read chapter of [track]. The caller applies
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo] first, as J2K's add did with `updateNewTrackInfo`;
     * a status it left unset becomes reading, as J2K set it before that.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else READING

        return sync(track.copy(status = status))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track = sync(updateTrackStatus(track = track, setToReadStatus = setToRead))

    /** The server's entry needs no binding: the Tachidesk work URL already names it. */
    override suspend fun bind(track: Track): Track = track

    /** Suwayomi only matches works of the Tachidesk source; J2K left search unimplemented and threw. */
    override suspend fun search(query: String): List<TrackSearch> = emptyList()

    override suspend fun refresh(track: Track): Track {
        val remoteTrack = api.getTrackSearch(track.trackingUrl).track

        return track.withPersonalFrom(remoteTrack).copy(totalChapters = remoteTrack.totalChapters)
    }

    /** The server's own login is the Tachidesk source's; these dummy credentials only mark the tracker as on. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        loginNoop()
    }

    override fun loginNoop() {
        saveCredentials(username = DUMMY_USERNAME, password = DUMMY_PASSWORD)
    }

    /** Null on any failure to read the entry, as J2K's match. */
    override suspend fun match(workUrl: String): TrackSearch? =
        try {
            api.getTrackSearch(workUrl)
        } catch (_: IOException) {
            null
        }

    private suspend fun sync(track: Track): Track {
        val remoteTrack = api.updateProgress(track)

        // J2K returned the entry it read back without the local ids of the track; the caller needs them.
        return remoteTrack.copy(
            id = track.id,
            workId = track.workId,
            mediaId = track.mediaId,
            libraryId = track.libraryId,
        )
    }

    companion object {
        const val UNREAD = 1
        const val READING = 2
        const val COMPLETED = 3

        private const val DUMMY_USERNAME = "user"
        private const val DUMMY_PASSWORD = "pass"
    }
}
