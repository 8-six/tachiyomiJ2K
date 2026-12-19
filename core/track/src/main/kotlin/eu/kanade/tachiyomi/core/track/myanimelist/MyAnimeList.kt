package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackRecommendations
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata
import eu.kanade.tachiyomi.core.track.oauth.OAuthRedirect
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

/**
 * MyAnimeList, logged in with OAuth (authorization code with plain PKCE). Its list keeps manga, light
 * novels and novels together, so it tracks novels too. [metadataOptions] gives the user's current choices for
 * [metadata], which J2K read from its preferences.
 */
@Suppress("TooManyFunctions") // The whole tracker contract of J2K's TrackService.
class MyAnimeList(
    credentials: TrackCredentials,
    client: OkHttpClient,
    apiUrl: HttpUrl = MyAnimeListApi.BASE_API_URL.toHttpUrl(),
    oauthUrl: HttpUrl = MyAnimeListApi.BASE_OAUTH_URL.toHttpUrl(),
    private val metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : TrackService(TrackerIds.MYANIMELIST, credentials),
    OAuthTracker {
    private val api =
        MyAnimeListApi(client = client, credentials = credentials, baseApiUrl = apiUrl, baseOAuthUrl = oauthUrl)

    override val name: String = "MyAnimeList"

    override val supportsReadingDates: Boolean = true

    override val supportsNovels: Boolean = true

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    override val supportsAnonymousMetadata: Boolean = true

    override val supportsRecommendations: Boolean = true

    override val statuses: List<Int> = listOf(READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    override val redirectUri: String = "tachiyomij2k://myanimelist-auth"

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

        return api.updateItem(track.copy(status = status, score = DEFAULT_SCORE.toFloat()))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val moved = updateTrackStatus(track = track, setToReadStatus = setToRead)

        return api.updateItem(moved)
    }

    override suspend fun bind(track: Track): Track {
        val item = api.findListItem(track)

        return if (item.isListed) update(item.track) else add(item.track)
    }

    override suspend fun removeFromService(track: Track): Boolean = api.remove(track)

    override suspend fun search(query: String): List<TrackSearch> {
        val id = if (query.startsWith(SEARCH_ID_PREFIX)) query.substringAfter(SEARCH_ID_PREFIX).toIntOrNull() else null

        return when {
            id != null -> listOf(api.getMangaDetails(id.toLong()))
            query.startsWith(SEARCH_LIST_PREFIX) -> api.findListItems(query.substringAfter(SEARCH_LIST_PREFIX))
            else -> api.search(query)
        }
    }

    /** Searches by id (`id:`) or in the user's list (`my:`) find any type, so only a plain search looks for novels. */
    override suspend fun search(
        query: String,
        novel: Boolean,
    ): List<TrackSearch> {
        val isPlain = !query.startsWith(SEARCH_ID_PREFIX) && !query.startsWith(SEARCH_LIST_PREFIX)

        return if (novel && isPlain) api.search(query = query, novel = true) else search(query)
    }

    /** MyAnimeList's details of [track]'s manga. Works logged out. */
    override suspend fun metadata(track: Track): TrackWorkMetadata =
        MyAnimeListMetadata.parse(manga = api.getMangaMetadataJson(track.mediaId), options = metadataOptions())

    override suspend fun recommendations(track: Track): List<TrackSearch> =
        TrackRecommendations.myAnimeList(syncId = id, manga = api.getRecommendationsJson(track.mediaId))

    override suspend fun refresh(track: Track): Track {
        val item = api.findListItem(track)

        return if (item.isListed) item.track else add(item.track)
    }

    /** MyAnimeList logs in in the browser only: use [authorizationUrl] and [completeLogin]. */
    override suspend fun login(
        username: String,
        password: String,
    ): Unit = throw TrackerException.OAuthFailed(syncId = id, reason = "MyAnimeList logs in in the browser")

    override fun authorizationUrl(request: OAuthRequest): String = api.authUrl(request)

    /** Exchanges the code of [redirect] for a token and saves the user name; a failed exchange logs out, as in J2K. */
    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        val params = OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        val code =
            params["code"]?.takeIf { it.isNotEmpty() }
                ?: throw TrackerException.OAuthFailed(syncId = id, reason = "no code")
        var isLoggedIn = false

        try {
            val oauth = api.getAccessToken(authCode = code, codeVerifier = request.codeVerifier)

            api.setAuth(oauth)
            saveCredentials(username = api.getCurrentUser(), password = oauth.accessToken)
            isLoggedIn = true
        } finally {
            // Also when cancelled: the token the interceptor already holds must not outlive a failed login.
            if (!isLoggedIn) {
                logout()
            }
        }
    }

    override fun logout() {
        super.logout()
        api.setAuth(null)
    }

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val ON_HOLD = 3
        const val DROPPED = 4
        const val PLAN_TO_READ = 6
        const val REREADING = 7

        const val DEFAULT_STATUS = READING
        const val DEFAULT_SCORE = 0

        const val BASE_URL = "https://myanimelist.net"

        private const val MIN_SCORE = 0
        private const val MAX_SCORE = 10

        private const val SEARCH_ID_PREFIX = "id:"
        private const val SEARCH_LIST_PREFIX = "my:"
    }
}
