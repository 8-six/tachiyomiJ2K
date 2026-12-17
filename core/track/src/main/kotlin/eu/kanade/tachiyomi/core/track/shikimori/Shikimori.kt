package eu.kanade.tachiyomi.core.track.shikimori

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
import okhttp3.OkHttpClient

/**
 * Shikimori, as J2K's `Shikimori`. Logs in with OAuth (authorization code); the user name is the
 * Shikimori user id and the password is the access token, as J2K stores them.
 *
 * [oauthClient] carries the app's client id and secret; without them login is
 * [TrackerException.NotConfigured]. [baseUrl] and [clock] are for tests.
 */
@Suppress("TooManyFunctions") // The whole TrackService and OAuthTracker contract of J2K's Shikimori.
class Shikimori(
    credentials: TrackCredentials,
    client: OkHttpClient,
    private val oauthClient: OAuthClient,
    userAgent: String = DEFAULT_USER_AGENT,
    baseUrl: String = BASE_URL,
    clock: () -> Long = System::currentTimeMillis,
) : TrackService(TrackerIds.SHIKIMORI, credentials),
    OAuthTracker {
    override val name: String = "Shikimori"

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    override val statuses: List<Int> = listOf(READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ, REREADING)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    override val rereadingStatus: Int = REREADING

    override val redirectUri: String = REDIRECT_URI

    private val api =
        ShikimoriApi(
            client = client,
            oauthClient = oauthClient,
            credentials = credentials,
            userAgent = userAgent,
            baseUrl = baseUrl,
            clock = clock,
        )

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            COMPLETED -> TrackStatusLabel.COMPLETED
            ON_HOLD -> TrackStatusLabel.ON_HOLD
            DROPPED -> TrackStatusLabel.DROPPED
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            REREADING -> TrackStatusLabel.REREADING
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            COMPLETED -> TrackingStatus.COMPLETED
            ON_HOLD -> TrackingStatus.ON_HOLD
            DROPPED -> TrackingStatus.DROPPED
            PLAN_TO_READ -> TrackingStatus.PLANNED
            REREADING -> TrackingStatus.REREADING
            else -> null
        }

    override fun scoreList(): List<String> = (MIN_SCORE..MAX_SCORE).map(Int::toString)

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val updated = updateTrackStatus(track, setToReadStatus = setToRead, setToComplete = true)

        return api.updateLibManga(track = updated, userId = username)
    }

    /**
     * Adds [track] with J2K's default score and status. J2K starts the track from the library in here;
     * callers do that first with `withNewTrackInfo`, so a completed or planned status it set is kept and
     * any other becomes the default, as J2K's order of the two steps gives.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status == COMPLETED || track.status == PLAN_TO_READ) track.status else DEFAULT_STATUS

        return api.addLibManga(track = track.copy(score = DEFAULT_SCORE, status = status), userId = username)
    }

    /** Binds [track] to its entry in the user's list, or adds it; callers start a new track with `withNewTrackInfo`. */
    override suspend fun bind(track: Track): Track {
        val remoteTrack = api.findLibManga(track = track, userId = username)

        return if (remoteTrack != null) {
            update(track.withPersonalFrom(remoteTrack).copy(libraryId = remoteTrack.libraryId))
        } else {
            add(track)
        }
    }

    /** The manga's details with its authors and artists; needs a login, as in J2K. */
    override suspend fun metadata(track: Track): TrackWorkMetadata {
        val (manga, roles) = api.getMangaWithRoles(track.mediaId)

        return ShikimoriMetadata.parse(manga = manga, roles = roles, baseUrl = api.baseUrl)
    }

    override suspend fun removeFromService(track: Track): Boolean = api.remove(track = track, userId = username)

    override suspend fun search(query: String): List<TrackSearch> = api.search(query)

    /** [track] with the user's entry on Shikimori; unchanged when the entry isn't there, as in J2K. */
    override suspend fun refresh(track: Track): Track {
        val remoteTrack = api.findLibManga(track = track, userId = username) ?: return track

        return track.withPersonalFrom(remoteTrack).copy(totalChapters = remoteTrack.totalChapters)
    }

    /** Logs in with an authorization code, given as [password] as in J2K. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        loginWithCode(password)
    }

    override fun authorizationUrl(request: OAuthRequest): String {
        requireConfigured()

        return api.authUrl(state = request.state).toString()
    }

    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        requireConfigured()

        val params = OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        val code = params["code"]?.takeIf { it.isNotEmpty() } ?: throw TrackerException.OAuthFailed(id, "missing code")

        loginWithCode(code)
    }

    override fun logout() {
        api.newAuth(null)
        super.logout()
    }

    private suspend fun loginWithCode(code: String) {
        requireConfigured()

        // As J2K's login(code), any failure logs out before it is thrown.

        var isLoggedIn = false

        try {
            val oauth = api.accessToken(code)

            api.newAuth(oauth)

            val user = api.getCurrentUser()

            saveCredentials(username = user.toString(), password = oauth.accessToken)
            isLoggedIn = true
        } finally {
            if (!isLoggedIn) {
                logout()
            }
        }
    }

    private fun requireConfigured() {
        if (!oauthClient.isConfigured) {
            throw TrackerException.NotConfigured(id)
        }
    }

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val ON_HOLD = 3
        const val DROPPED = 4
        const val PLAN_TO_READ = 5
        const val REREADING = 6

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0f

        /** J2K's redirect, which its login activity catches. */
        const val REDIRECT_URI = "tachiyomi://shikimori-auth"

        const val BASE_URL = "https://shikimori.one"

        /** J2K's User-Agent for Shikimori, without an app version. */
        const val DEFAULT_USER_AGENT = "Tachiyomi"

        private const val MIN_SCORE = 0
        private const val MAX_SCORE = 10
    }
}
