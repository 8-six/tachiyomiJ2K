package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.AnilistRateLimit
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * ComicK's Library API (https://comick.dev/docs): OAuth 2.0 authorization code with S256 PKCE, and the user's library
 * under [baseResourceUrl]. Like J2K it signs in with Houri's registered public client, see [CLIENT_ID]. The details of
 * a title come from ComicK's public catalog under [baseCatalogUrl], which needs no account.
 */
@Suppress(
    "TooManyFunctions", // One function per call of J2K's ComicKApi, plus the request builders they share.
    "LongParameterList", // Each of ComicK's three servers can be pointed elsewhere, for the tests.
)
internal class ComicKApi(
    baseClient: OkHttpClient,
    credentials: TrackCredentials,
    private val userAgent: String,
    onSessionExpired: () -> Unit,
    private val baseOAuthUrl: HttpUrl = OAUTH_URL.toHttpUrl(),
    private val baseResourceUrl: HttpUrl = RESOURCE_URL.toHttpUrl(),
    private val baseCatalogUrl: HttpUrl = CATALOG_URL.toHttpUrl(),
) {
    private val tokenUrl = baseOAuthUrl.newBuilder().addPathSegment("token").build()

    @Suppress("MissingUseCall") // The header interceptor hands the response on; its caller closes it.
    private val client =
        baseClient
            .newBuilder()
            // ComicK allows 60 requests a minute for an app and user; this leaves some room, as in J2K.
            .addInterceptor(AnilistRateLimit(permits = RATE_LIMIT_PERMITS, periodMillis = RATE_LIMIT_PERIOD_MILLIS))
            .addInterceptor { chain -> chain.proceed(withAppHeaders(chain.request())) }
            .build()

    private val interceptor =
        ComicKInterceptor(
            credentials = credentials,
            refreshTokenRequest = ::refreshTokenRequest,
            onSessionExpired = onSessionExpired,
        )

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    fun authUrl(request: OAuthRequest): String =
        baseOAuthUrl
            .newBuilder()
            .addPathSegment("authorize")
            .addQueryParameter(name = "response_type", value = "code")
            .addQueryParameter(name = CLIENT_ID_PARAM, value = CLIENT_ID)
            .addQueryParameter(name = REDIRECT_URI_PARAM, value = REDIRECT_URI)
            .addQueryParameter(name = "scope", value = SCOPES)
            .addQueryParameter(name = RESOURCE_PARAM, value = RESOURCE_URL)
            .addQueryParameter(name = "state", value = request.state)
            .addQueryParameter(name = "code_challenge", value = request.codeChallenge)
            .addQueryParameter(name = "code_challenge_method", value = "S256")
            .build()
            .toString()

    fun setAuth(oauth: ComickOAuth?) {
        interceptor.setAuth(oauth)
    }

    /**
     * Trades the code of the login for tokens. Without `offline_access` or `library:write` the login is
     * [TrackerException.OAuthFailed], as J2K's `ComickMissingScopesException`.
     */
    suspend fun getAccessToken(
        code: String,
        codeVerifier: String,
    ): ComickOAuth {
        val body =
            FormBody
                .Builder()
                .add(name = GRANT_TYPE_PARAM, value = "authorization_code")
                .add(name = CLIENT_ID_PARAM, value = CLIENT_ID)
                .add(name = "code", value = code)
                .add(name = REDIRECT_URI_PARAM, value = REDIRECT_URI)
                .add(name = "code_verifier", value = codeVerifier)
                .add(name = RESOURCE_PARAM, value = RESOURCE_URL)
                .build()
        val request =
            Request
                .Builder()
                .url(tokenUrl)
                .post(body)
                .build()
        val oauth = client.awaitSuccess(SYNC_ID, request).parseAs<ComickOAuth>(SYNC_ID)

        if (oauth.refreshToken.isNullOrBlank()) {
            throw TrackerException.OAuthFailed(syncId = SYNC_ID, reason = "permission for offline access is required")
        }

        // It's off by default, so it's easily forgotten.
        if (!oauth.scope.contains(LIBRARY_WRITE_SCOPE)) {
            throw TrackerException
                .OAuthFailed(syncId = SYNC_ID, reason = "permission to change the library is required")
        }

        return oauth
    }

    /** The public profile of the connected user. */
    suspend fun getCurrentUser(): ComickUser =
        authClient.awaitSuccess(SYNC_ID, getRequest(resourceUrl().addPathSegment("me").build())).parseAs(SYNC_ID)

    /** Searches manga titles to track. */
    suspend fun search(query: String): List<TrackSearch> {
        val url =
            resourceUrl()
                .addPathSegment("titles")
                // ComicK answers 400 to a query over 100 characters.
                .addQueryParameter(name = "q", value = query.take(MAX_QUERY_LENGTH))
                .addQueryParameter(name = "media_type", value = "manga")
                .addQueryParameter(name = "limit", value = SEARCH_LIMIT.toString())
                .build()

        val result = authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<ComickSearchResult>(SYNC_ID)

        return result.data.map { it.toTrackSearch(SYNC_ID) }
    }

    /** A title by its HID, to bind to it, or null when ComicK has none. */
    suspend fun getMangaDetails(hid: String): TrackSearch? {
        val url =
            resourceUrl()
                .addPathSegment("titles")
                .addPathSegment(hid)
                .build()

        val result =
            orNullWhenNotFound {
                authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<ComickTitleLookupResult>(SYNC_ID)
            }

        return result?.run { data.toTrackSearch(SYNC_ID) }
    }

    /**
     * Everything the public catalog has about the title [hid], for [ComicKMetadata] and the recommendations. The
     * catalog needs no account, so the token is never sent, and unlike the Library API it lists the covers with their
     * size.
     */
    suspend fun getCatalogComic(hid: String): JsonObject {
        val url =
            baseCatalogUrl
                .newBuilder()
                .addPathSegment(CATALOG_VERSION)
                .addPathSegment("comic")
                .addPathSegment(hid)
                // The catalog's addresses end with a slash.
                .addPathSegment("")
                .build()

        return client.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<JsonObject>(SYNC_ID)
    }

    /** The library entry of [track]'s title, or null if the user doesn't follow it. */
    suspend fun findLibManga(track: Track): Track? {
        val request = getRequest(libraryUrl(track.mediaId))
        val entry =
            orNullWhenNotFound { authClient.awaitSuccess(SYNC_ID, request).parseAs<ComickLibraryEntry>(SYNC_ID) }

        return entry?.toTrack(SYNC_ID)
    }

    /**
     * Adds (or replaces) the library entry of [track]. A status is required; fields that aren't sent are kept by
     * ComicK. Nothing more than what was sent comes back, so [track] is returned as it is.
     */
    suspend fun addLibManga(track: Track): Track {
        val body =
            buildJsonObject {
                put(key = STATUS, value = track.status.toApiListStatus())
                // Ratings are 1 to 10, null clears it; 0 is "not rated" here.
                put(key = RATING, value = track.score.toInt().takeIf { it > 0 })

                // The number is a string in the API, null clears it.
                if (track.lastChapterRead > 0) {
                    putJsonObject(PROGRESS) { put(key = NUMBER, value = track.lastChapterRead.toString()) }
                } else {
                    put(key = PROGRESS, value = null)
                }
            }

        val request =
            Request
                .Builder()
                .url(libraryUrl(track.mediaId))
                .put(body.toString().toRequestBody(JsonMediaType))
                .build()

        authClient.awaitSuccess(SYNC_ID, request).close()

        return track
    }

    /**
     * Sends the status, rating and progress of [track]; ComicK answers 404 if the entry doesn't exist. The answer is
     * the entry as ComicK saved it, so those three fields are taken from it: a value the server didn't accept doesn't
     * stay shown as saved. Everything else isn't in it and stays as [track] has it.
     */
    @Suppress("MissingUseCall") // parseAs closes the response.
    suspend fun updateLibManga(track: Track): Track {
        val body =
            buildJsonObject {
                put(key = RATING, value = track.score.toInt().takeIf { it > 0 })
                put(key = STATUS, value = track.status.toApiListStatus())
                putJsonObject(PROGRESS) { put(key = NUMBER, value = track.lastChapterRead.toString()) }
            }

        val request =
            Request
                .Builder()
                .url(libraryUrl(track.mediaId))
                .patch(body.toString().toRequestBody(JsonMediaType))
                .build()
        val response = authClient.awaitSuccess(SYNC_ID, request)
        // As in J2K, an answer that can't be read leaves the track as it was sent.
        val stored =
            try {
                response.parseAs<ComickLibraryEntry>(SYNC_ID).toTrack(SYNC_ID)
            } catch (_: IOException) {
                null
            }

        return stored
            ?.let { track.copy(status = it.status, lastChapterRead = it.lastChapterRead, score = it.score) }
            ?: track
    }

    suspend fun deleteLibManga(track: Track) {
        val request =
            Request
                .Builder()
                .url(libraryUrl(track.mediaId))
                .delete()
                .build()

        authClient.awaitSuccess(SYNC_ID, request).close()
    }

    private fun refreshTokenRequest(refreshToken: String): Request {
        val body =
            FormBody
                .Builder()
                .add(name = GRANT_TYPE_PARAM, value = "refresh_token")
                .add(name = CLIENT_ID_PARAM, value = CLIENT_ID)
                .add(name = "refresh_token", value = refreshToken)
                .add(name = RESOURCE_PARAM, value = RESOURCE_URL)
                .build()

        // It's sent from within the token interceptor, after the one that adds these headers.
        return withAppHeaders(
            Request
                .Builder()
                .url(tokenUrl)
                .post(body)
                .build(),
        )
    }

    private fun withAppHeaders(request: Request): Request =
        request
            .newBuilder()
            .header(name = "User-Agent", value = userAgent)
            .header(name = "Accept", value = "application/json")
            .build()

    private fun resourceUrl(): HttpUrl.Builder = baseResourceUrl.newBuilder()

    private fun libraryUrl(mediaId: Long): HttpUrl =
        resourceUrl()
            .addPathSegment("me")
            .addPathSegment("library")
            .addPathSegment(mediaId.toHid())
            .build()

    private fun getRequest(url: HttpUrl): Request = Request.Builder().url(url).build()

    private inline fun <T> orNullWhenNotFound(block: () -> T): T? =
        try {
            block()
        } catch (error: TrackerException.Http) {
            if (error.code == HTTP_NOT_FOUND) null else throw error
        }

    companion object {
        /**
         * The public client id of Houri (https://github.com/PineappleTwilight/houri), as J2K uses it. Houri registered
         * it as a public client for native apps (it has no secret) with `library:write`, and its callbacks are the
         * only ones ComicK accepts for it, so the app answers to [REDIRECT_URI] and ComicK shows Houri's name.
         */
        const val CLIENT_ID = "TNHNwmJiTpJcEmDvvBhkqjtSXMEtEFjU"

        /** ComicK wants a reverse domain scheme in the form of RFC 8252: a scheme and a path, no authority. */
        const val REDIRECT_URI = "app.houri:/comick-auth"

        const val OAUTH_URL = "https://comick.dev/api/auth/oauth2"

        /** ComicK's public catalog, the API of its website. */
        const val CATALOG_URL = "https://api.comick.dev"

        /** Where the images of covers are served from, see the `b2key` of a cover. */
        const val COVER_URL = "https://meo.comick.pictures"

        /** The Library API, which is also the OAuth `resource` the tokens are for. */
        const val RESOURCE_URL = "https://api.comick.dev/integrations/v1"

        const val LIBRARY_WRITE_SCOPE = "library:write"

        const val SCOPES = "library:read $LIBRARY_WRITE_SCOPE offline_access"

        private const val SYNC_ID = TrackerIds.COMICK

        private const val CATALOG_VERSION = "v1.0"

        private const val CLIENT_ID_PARAM = "client_id"

        private const val REDIRECT_URI_PARAM = "redirect_uri"

        private const val RESOURCE_PARAM = "resource"

        private const val GRANT_TYPE_PARAM = "grant_type"

        private const val STATUS = "status"

        private const val RATING = "rating"

        private const val PROGRESS = "progress"

        private const val NUMBER = "number"

        private const val RATE_LIMIT_PERMITS = 55

        private const val RATE_LIMIT_PERIOD_MILLIS = 60_000L

        private const val MAX_QUERY_LENGTH = 100

        private const val SEARCH_LIMIT = 20

        private const val HTTP_NOT_FOUND = 404
    }
}
