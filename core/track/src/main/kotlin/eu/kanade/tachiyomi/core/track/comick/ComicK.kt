package eu.kanade.tachiyomi.core.track.comick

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
import java.io.IOException

/**
 * ComicK (https://comick.dev), through its official Library API, logged in with OAuth (authorization code with S256
 * PKCE) as Houri's app, see [ComicKApi]. [userAgent] is the app's, as [userAgent] in the companion builds it.
 * [metadataOptions] gives the user's current choices for [metadata], J2K's `metadataOptions()` preferences.
 */
@Suppress(
    "TooManyFunctions", // The whole tracker contract of J2K's TrackService.
    "LongParameterList", // Each of ComicK's servers can be pointed elsewhere, and the preferences are passed in.
)
class ComicK(
    credentials: TrackCredentials,
    client: OkHttpClient,
    userAgent: String,
    oauthUrl: HttpUrl = ComicKApi.OAUTH_URL.toHttpUrl(),
    resourceUrl: HttpUrl = ComicKApi.RESOURCE_URL.toHttpUrl(),
    catalogUrl: HttpUrl = ComicKApi.CATALOG_URL.toHttpUrl(),
    private val metadataOptions: () -> MetadataOptions = { MetadataOptions() },
) : TrackService(TrackerIds.COMICK, credentials),
    OAuthTracker {
    private val api =
        ComicKApi(
            baseClient = client,
            credentials = credentials,
            userAgent = userAgent,
            onSessionExpired = { logout() },
            baseOAuthUrl = oauthUrl,
            baseResourceUrl = resourceUrl,
            baseCatalogUrl = catalogUrl,
        )

    override val name: String = "ComicK"

    override val canRemoveFromService: Boolean = true

    override val supportsMetadata: Boolean = true

    // The details and recommendations come from ComicK's public catalog.
    override val supportsAnonymousMetadata: Boolean = true

    override val supportsRecommendations: Boolean = true

    override val statuses: List<Int> = listOf(READING, COMPLETED, ON_HOLD, PLAN_TO_READ, DROPPED)

    override val completedStatus: Int = COMPLETED

    override val readingStatus: Int = READING

    override val planningStatus: Int = PLAN_TO_READ

    override val onHoldStatus: Int = ON_HOLD

    override val droppedStatus: Int = DROPPED

    override val redirectUri: String = ComicKApi.REDIRECT_URI

    override fun statusLabel(status: Int): TrackStatusLabel? =
        when (status) {
            READING -> TrackStatusLabel.READING
            COMPLETED -> TrackStatusLabel.COMPLETED
            ON_HOLD -> TrackStatusLabel.PAUSED
            PLAN_TO_READ -> TrackStatusLabel.PLAN_TO_READ
            DROPPED -> TrackStatusLabel.DROPPED
            else -> null
        }

    override fun globalStatus(status: Int): TrackingStatus? =
        when (status) {
            READING -> TrackingStatus.READING
            COMPLETED -> TrackingStatus.COMPLETED
            ON_HOLD -> TrackingStatus.ON_HOLD
            PLAN_TO_READ -> TrackingStatus.PLANNED
            DROPPED -> TrackingStatus.DROPPED
            else -> null
        }

    /** 1 to 10, and "-" for not rated. */
    override fun scoreList(): List<String> =
        (NO_SCORE..MAX_SCORE).map { if (it == NO_SCORE) NO_SCORE_LABEL else it.toString() }

    override fun displayScore(track: Track): String = track.score.toInt().toString()

    /**
     * Adds [track] to the user's library with no rating. The caller applies
     * [eu.kanade.tachiyomi.core.track.withNewTrackInfo] first, as J2K's add did with `updateNewTrackInfo`; a status
     * it left unset becomes reading.
     */
    override suspend fun add(track: Track): Track {
        val status = if (track.status in statuses) track.status else READING

        return api.addLibManga(track.copy(status = status, score = NO_SCORE.toFloat()))
    }

    override suspend fun update(
        track: Track,
        setToRead: Boolean,
    ): Track {
        val moved =
            updateTrackStatus(
                track = track,
                setToReadStatus = setToRead,
                setToComplete = true,
                mustReadToComplete = false,
            )

        return api.updateLibManga(moved)
    }

    /** Takes what ComicK has for an entry already in the library, or adds [track] as [add] does. */
    override suspend fun bind(track: Track): Track {
        val remote = api.findLibManga(track) ?: return add(track)

        return update(track.withPersonalFrom(remote).copy(title = remote.title))
    }

    /** Whether ComicK deleted the entry; false on any failure, as in J2K. */
    override suspend fun removeFromService(track: Track): Boolean =
        try {
            api.deleteLibManga(track)
            true
        } catch (_: IOException) {
            false
        } catch (_: IllegalArgumentException) {
            // A media id that isn't a HID has no entry to delete.
            false
        }

    /** Searches manga titles, or looks one up by its HID with `id:<hid>`. */
    override suspend fun search(query: String): List<TrackSearch> {
        if (query.startsWith(SEARCH_ID_PREFIX)) {
            val hid = query.substringAfter(SEARCH_ID_PREFIX).trim()

            return listOfNotNull(api.getMangaDetails(hid))
        }

        return api.search(query)
    }

    /** [track] with what ComicK has in the library; [TrackerException.NotFound] when the entry is gone. */
    override suspend fun refresh(track: Track): Track {
        val remote = api.findLibManga(track) ?: throw TrackerException.NotFound(id)

        return track.withPersonalFrom(remote).copy(title = remote.title)
    }

    /**
     * The titles ComicK's readers recommend for [track]'s, best voted first. Works without an account;
     * [TrackerException.NotFound] when the media id is no HID.
     */
    override suspend fun recommendations(track: Track): List<TrackSearch> =
        TrackRecommendations.comicK(syncId = id, response = api.getCatalogComic(hidOf(track)))

    /**
     * The details of [track]'s title from the public catalog, which has the covers with their size, following
     * [metadataOptions]. Works without an account; [TrackerException.NotFound] when the media id is no HID.
     */
    override suspend fun metadata(track: Track): TrackWorkMetadata =
        ComicKMetadata.parse(
            response = api.getCatalogComic(hidOf(track)),
            options = metadataOptions(),
            trackerId = id,
        )

    /** ComicK logs in in the browser only: use [authorizationUrl] and [completeLogin]. */
    override suspend fun login(
        username: String,
        password: String,
    ): Unit = throw TrackerException.OAuthFailed(syncId = id, reason = "ComicK logs in in the browser")

    override fun authorizationUrl(request: OAuthRequest): String = api.authUrl(request)

    /**
     * Exchanges the code of [redirect] for tokens and saves the user name (or id when it has none). Like J2K, a
     * failed exchange logs out; a redirect that doesn't match [request] fails first and leaves the login alone.
     */
    override suspend fun completeLogin(
        redirect: String,
        request: OAuthRequest,
    ) {
        // Checked before the try: a forged redirect must not log out the account already signed in.
        val params = OAuthRedirect.parse(syncId = id, redirect = redirect, redirectUri = redirectUri, request = request)
        var isLoggedIn = false

        try {
            val code =
                params["code"]?.takeIf { it.isNotEmpty() }
                    ?: throw TrackerException.OAuthFailed(syncId = id, reason = "no code")
            val oauth = api.getAccessToken(code = code, codeVerifier = request.codeVerifier)

            api.setAuth(oauth)
            val user = api.getCurrentUser()

            saveCredentials(username = user.username ?: user.id, password = oauth.accessToken)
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

    // J2K throws on such an id; no request could find it.
    private fun hidOf(track: Track): String = track.mediaId.toHidOrNull() ?: throw TrackerException.NotFound(id)

    companion object {
        const val READING = 1
        const val COMPLETED = 2
        const val ON_HOLD = 3
        const val PLAN_TO_READ = 4
        const val DROPPED = 5

        private const val NO_SCORE = 0
        private const val MAX_SCORE = 10
        private const val NO_SCORE_LABEL = "-"

        private const val SEARCH_ID_PREFIX = "id:"

        /** J2K's User-Agent for ComicK, from the app's version name, application id and commit. */
        fun userAgent(
            versionName: String,
            applicationId: String,
            commitSha: String,
        ): String =
            "Tachiyomi J2K/$versionName ($applicationId $commitSha) (Android) (https://github.com/8-six/tachiyomiJ2K)"
    }
}
