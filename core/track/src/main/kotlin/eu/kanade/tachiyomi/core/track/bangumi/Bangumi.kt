package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.OkHttpClient

/**
 * Bangumi (bgm.tv), logged in with an OAuth authorization code. The client id and secret come from
 * the build through [oauthClient]. `userAgent` is the app's whole User-Agent, as the companion's
 * `userAgent` builds J2K's. [metadataOptions] gives the user's current choices for [metadata], which J2K read from
 * its preferences.
 */
@Suppress(
    "TooManyFunctions", // J2K's whole TrackService contract plus its OAuth and token helpers.
    "LongParameterList", // The client and URLs J2K built in, plus the preferences J2K read itself.
)
class Bangumi(
    credentials: TrackCredentials,
    client: OkHttpClient,
    private val oauthClient: OAuthClient,
    userAgent: String,
    apiUrl: String = BangumiApi.API_URL,
    private val oauthUrl: String = BangumiApi.OAUTH_URL,
    private val metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : TrackService(TrackerIds.BANGUMI, credentials),
    OAuthTracker {
    override val name: String = "Bangumi"

    override val supportsPrivateTracking: Boolean = true

    override val supportsMetadata: Boolean = true

    override val statuses: List<Int> = listOf(READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    override val redirectUri: String = BangumiApi.REDIRECT_URL

    private val interceptor by lazy {
        BangumiInterceptor(bangumi = this, userAgent = userAgent) { refreshToken ->
            BangumiApi.refreshTokenRequest(oauthClient = oauthClient, token = refreshToken, oauthUrl = oauthUrl)
        }
    }

    private val api by lazy {
        BangumiApi(
            client = client,
            interceptor = interceptor,
            oauthClient = oauthClient,
            apiUrl = apiUrl,
            oauthUrl = oauthUrl,
        )
    }

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            COMPLETED -> TrackStatusLabel.COMPLETED
            ON_HOLD -> TrackStatusLabel.ON_HOLD
            DROPPED -> TrackStatusLabel.DROPPED
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            PLAN_TO_READ -> TrackingStatus.PLANNED
            COMPLETED -> TrackingStatus.COMPLETED
            ON_HOLD -> TrackingStatus.ON_HOLD
            DROPPED -> TrackingStatus.DROPPED
            else -> null
        }

    override fun scoreList(): List<String> = (MIN_SCORE..MAX_SCORE).map(Int::toString)

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    /**
     * Adds [track] to the user's collection. The caller starts it from the library first with
     * `withNewTrackInfo`, as J2K's `updateNewTrackInfo` did after setting the defaults here: so the
     * completed or planning status that set is kept, and any other status becomes J2K's default.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status == COMPLETED || track.status == PLAN_TO_READ) track.status else DEFAULT_STATUS

        return api.addLibManga(track.copy(score = DEFAULT_SCORE.toFloat(), status = status))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val updated = updateTrackStatus(track, setToReadStatus = setToRead, setToComplete = true)

        return api.addLibManga(updated)
    }

    /** Binds [track], taking the user's progress from Bangumi when the subject is already collected. */
    override suspend fun bind(track: Track): Track {
        val remoteTrack = api.statusLibManga(track = track, username = username)

        return if (remoteTrack != null) update(remoteTrack) else add(track)
    }

    override suspend fun search(query: String): List<TrackSearch> = api.search(query)

    /** The subject's details, with the title in the style the user prefers; needs a login, as in J2K. */
    override suspend fun metadata(track: Track): TrackWorkMetadata =
        BangumiMetadata.parse(subject = api.getSubject(track.mediaId), options = metadataOptions())

    override suspend fun refresh(track: Track): Track =
        api.statusLibManga(track = track, username = username) ?: throw TrackerException.NotFound(id)

    /** J2K's login form passes the authorization code as the password. */
    override suspend fun login(
        username: String,
        password: String,
    ) {
        login(code = password)
    }

    /** Trades the authorization [code] for a token and stores it; a failed login logs out. */
    suspend fun login(code: String) {
        if (!oauthClient.isConfigured) throw TrackerException.NotConfigured(id)

        var isLoggedIn = false

        try {
            val oauth = api.accessToken(code)

            interceptor.newAuth(oauth)

            // The username is the user id as a string until the user sets one; both work in paths.
            val currentUser = api.getCurrentUser()

            saveCredentials(username = currentUser.username, password = oauth.accessToken)
            isLoggedIn = true
        } finally {
            if (!isLoggedIn) logout()
        }
    }

    override fun authorizationUrl(request: OAuthRequest): String {
        if (!oauthClient.isConfigured) throw TrackerException.NotConfigured(id)

        return BangumiApi.authUrl(oauthClient = oauthClient, state = request.state)
    }

    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        val params = OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        val code = params["code"].orEmpty()

        if (code.isEmpty()) throw TrackerException.OAuthFailed(syncId = id, reason = "missing code")

        login(code = code)
    }

    override fun logout() {
        super.logout()
        interceptor.newAuth(null)
    }

    /** Stores [oauth] as J2K's track token. */
    fun saveToken(oauth: OAuth) {
        credentials.saveToken(id, TrackJson.encodeToString(OAuth.serializer(), oauth))
    }

    /** The stored token, or null when there is none or it can't be read. */
    fun restoreToken(): OAuth? {
        val stored = credentials.token(id)

        if (stored.isEmpty()) return null

        return try {
            TrackJson.decodeFromString(OAuth.serializer(), stored)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    companion object {
        const val PLAN_TO_READ = 1
        const val COMPLETED = 2
        const val READING = 3
        const val ON_HOLD = 4
        const val DROPPED = 5

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0

        private const val MIN_SCORE = 0
        private const val MAX_SCORE = 10

        /** J2K's User-Agent for Bangumi, built from the app's version and application id. */
        fun userAgent(
            versionName: String,
            applicationId: String,
        ): String = "Tachiyomi J2K/$versionName ($applicationId) (Android) (https://github.com/8-six/tachiyomiJ2K)"
    }
}
