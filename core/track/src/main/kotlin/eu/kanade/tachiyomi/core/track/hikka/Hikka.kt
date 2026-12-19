package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.IOException

/**
 * Hikka, the Ukrainian manga list, logged in in the browser: Hikka redirects with a request
 * `reference` that is exchanged for a token with the client secret of [oauthClient]. The password slot
 * keeps the access token, as in J2K.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService.
class Hikka(
    credentials: TrackCredentials,
    client: OkHttpClient,
    oauthClient: OAuthClient,
    apiUrl: HttpUrl = HikkaApi.BASE_API_URL.toHttpUrl(),
    siteUrl: HttpUrl = HikkaApi.BASE_URL.toHttpUrl(),
) : TrackService(TrackerIds.HIKKA, credentials),
    OAuthTracker {
    private val api =
        HikkaApi(
            client = client,
            credentials = credentials,
            oauthClient = oauthClient,
            onExpired = ::logout,
            apiUrl = apiUrl,
            siteUrl = siteUrl,
        )

    override val name: String = "Hikka"

    override val supportsReadingDates: Boolean = true

    override val supportsMetadata: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val statuses: List<Int> = listOf(PLAN_TO_READ, COMPLETED, ON_HOLD, READING, DROPPED, REREADING)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    override val rereadingStatus: Int = REREADING

    override val redirectUri: String = "tachiyomij2k://hikka-auth"

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            COMPLETED -> TrackStatusLabel.COMPLETED
            ON_HOLD -> TrackStatusLabel.ON_HOLD
            DROPPED -> TrackStatusLabel.DROPPED
            REREADING -> TrackStatusLabel.REREADING
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            PLAN_TO_READ -> TrackingStatus.PLANNED
            COMPLETED -> TrackingStatus.COMPLETED
            ON_HOLD -> TrackingStatus.ON_HOLD
            DROPPED -> TrackingStatus.DROPPED
            REREADING -> TrackingStatus.REREADING
            else -> null
        }

    override fun scoreList(): List<String> = (MIN_SCORE..MAX_SCORE).map(Int::toString)

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    /**
     * Adds [track] to the user's list with a score of 0. The caller applies
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo] first, as J2K's add did with `updateNewTrackInfo`;
     * a status it left unset becomes reading.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else DEFAULT_STATUS

        return api.addUserManga(track.copy(status = status, score = DEFAULT_SCORE.toFloat()))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track =
        api.addUserManga(
            updateTrackStatus(track = track, setToReadStatus = setToRead, setToComplete = true),
        )

    /**
     * Sends back the user's entry when there is one, or adds [track]. A new entry keeps the progress
     * of [track]: J2K copied Hikka's empty progress over it and then rebuilt it from the library in
     * `add`, which in this port the caller has already done.
     */
    override suspend fun bind(track: Track): Track {
        val remoteTrack = api.getManga(track).track
        val read = api.getRead(track)
        val identified = track.copy(mediaId = remoteTrack.mediaId, libraryId = remoteTrack.libraryId)

        return if (read != null) {
            update(
                identified.withPersonalFrom(remoteTrack).copy(
                    score = read.score.toFloat(),
                    lastChapterRead = read.chapters.toFloat(),
                    startedReadingDate = secondsToMillis(read.startDate),
                    finishedReadingDate = secondsToMillis(read.endDate),
                ),
            )
        } else {
            add(identified)
        }
    }

    /** Whether Hikka deleted [track] from the list; false on any failure, as in J2K. */
    override suspend fun removeFromService(track: Track): Boolean =
        try {
            api.deleteUserManga(track)
            true
        } catch (_: IOException) {
            false
        }

    override suspend fun search(query: String): List<TrackSearch> = api.searchManga(query)

    /** What Hikka's page of the manga gives; needs a login, as in J2K. */
    override suspend fun metadata(track: Track): TrackWorkMetadata = HikkaMetadata.from(api.getManga(track))

    /** Throws [TrackerException.NotFound] when the manga is no longer in the user's list. */
    override suspend fun refresh(track: Track): Track {
        val remoteTrack = api.getManga(track).track
        val read = api.getRead(track) ?: throw TrackerException.NotFound(id)

        return track
            .withPersonalFrom(remoteTrack)
            .copy(totalChapters = remoteTrack.totalChapters)
            .withRead(read)
    }

    /** Hikka logs in in the browser only: use [authorizationUrl] and [completeLogin]. */
    override suspend fun login(
        username: String,
        password: String,
    ): Unit = throw TrackerException.OAuthFailed(syncId = id, reason = "Hikka logs in in the browser")

    /** Throws [TrackerException.NotConfigured] when the build has no client secret. */
    override fun authorizationUrl(request: OAuthRequest): String = api.authUrl(request)

    /**
     * Exchanges the `reference` of [redirect] for a token and saves the user name. A redirect without a
     * reference, or a login that fails part way, logs out, as in J2K. A redirect that doesn't match [request]
     * fails before that and leaves the current login alone.
     */
    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        // Hikka's own flow sends no state, so a redirect may come back without one; a different state still fails.
        val params =
            OAuthRedirect.parse(
                syncId = id,
                redirect = redirect,
                redirectUri = redirectUri,
                request = request,
                stateOptional = true,
            )
        var isLoggedIn = false

        try {
            val reference =
                params["reference"]?.takeIf { it.isNotEmpty() }
                    ?: throw TrackerException.OAuthFailed(syncId = id, reason = "no reference")
            val oauth = api.accessToken(reference)

            api.setAuth(oauth)
            saveCredentials(username = api.getCurrentUser().username, password = oauth.accessToken)
            isLoggedIn = true
        } finally {
            // Also when cancelled: the token the interceptor already holds must not outlive a failed login.
            if (!isLoggedIn) logout()
        }
    }

    override fun logout() {
        super.logout()
        api.setAuth(null)
    }

    companion object {
        const val READING = 0
        const val COMPLETED = 1
        const val ON_HOLD = 2
        const val DROPPED = 3
        const val PLAN_TO_READ = 4
        const val REREADING = 5

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0

        private const val MIN_SCORE = 0
        private const val MAX_SCORE = 10
    }
}
