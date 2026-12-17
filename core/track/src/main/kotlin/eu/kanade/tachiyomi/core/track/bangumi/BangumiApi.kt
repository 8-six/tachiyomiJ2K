package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Bangumi's v0 API. Calls go through [interceptor], which adds the token; only the token exchange
 * uses the bare [client].
 */
class BangumiApi(
    private val client: OkHttpClient,
    interceptor: BangumiInterceptor,
    private val oauthClient: OAuthClient,
    apiUrl: String = API_URL,
    private val oauthUrl: String = OAUTH_URL,
) {
    private val apiUrl: HttpUrl = apiUrl.toHttpUrl()

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    /** Adds or updates [track] in the user's collection: Bangumi's POST does both. */
    suspend fun addLibManga(track: Track): Track {
        val body =
            buildJsonObject {
                put(key = "type", value = track.toApiStatus())
                put(
                    key = "rate",
                    value = track.score.toInt().coerceIn(minimumValue = MIN_RATE, maximumValue = MAX_RATE),
                )
                put(key = "ep_status", value = track.lastChapterRead.toInt())
                put(key = "private", value = track.isPrivate)
            }.toString().toRequestBody(APP_JSON)

        val request =
            Request
                .Builder()
                .url(url("v0/users/-/collections/${track.mediaId}"))
                .post(body)
                .build()

        authClient.awaitSuccess(syncId = TrackerIds.BANGUMI, request = request).close()

        return track
    }

    /** Manga subjects matching [search], best match first. */
    suspend fun search(search: String): List<TrackSearch> {
        val body =
            buildJsonObject {
                put(key = "keyword", value = search)
                put(key = "sort", value = "match")
                putJsonObject("filter") {
                    putJsonArray("type") { add(SUBJECT_TYPE_BOOK) }
                }
            }.toString().toRequestBody(APP_JSON)

        val url =
            url("v0/search/subjects")
                .newBuilder()
                .addQueryParameter(name = "limit", value = SEARCH_LIMIT.toString())
                .build()

        val request =
            Request
                .Builder()
                .url(url)
                .post(body)
                .build()

        return authClient
            .awaitSuccess(syncId = TrackerIds.BANGUMI, request = request)
            .parseAs<SearchResult>(TrackerIds.BANGUMI)
            .data
            .filter { it.platform == null || it.platform == PLATFORM_MANGA }
            .map { it.toTrackSearch() }
    }

    /** [track] with the user's collection entry of its subject, or null when it isn't collected. */
    suspend fun statusLibManga(
        track: Track,
        username: String,
    ): Track? {
        val url =
            apiUrl
                .newBuilder()
                .addPathSegments("v0/users")
                .addPathSegment(username)
                .addPathSegment("collections")
                .addPathSegment(track.mediaId.toString())
                .build()

        val request =
            Request
                .Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .build()

        val collection =
            try {
                authClient
                    .awaitSuccess(syncId = TrackerIds.BANGUMI, request = request)
                    .parseAs<CollectionResponse>(TrackerIds.BANGUMI)
            } catch (error: TrackerException.Http) {
                if (error.code == HTTP_NOT_FOUND) return null

                throw error
            }

        return track.copy(
            status = collection.trackStatus(),
            lastChapterRead = (collection.epStatus ?: 0).toFloat(),
            score = (collection.rate ?: 0).toFloat(),
            totalChapters = collection.subject?.eps ?: 0,
            isPrivate = collection.isPrivate,
        )
    }

    /** A subject as Bangumi sends it, for [BangumiMetadata]. */
    suspend fun getSubject(subjectId: Long): JsonObject {
        val request = Request.Builder().url(url("v0/subjects/$subjectId")).build()

        return authClient
            .awaitSuccess(syncId = TrackerIds.BANGUMI, request = request)
            .parseAs<JsonObject>(TrackerIds.BANGUMI)
    }

    suspend fun getCurrentUser(): User {
        val request = Request.Builder().url(url("v0/me")).build()

        return authClient
            .awaitSuccess(syncId = TrackerIds.BANGUMI, request = request)
            .parseAs<User>(TrackerIds.BANGUMI)
    }

    /** Exchanges the authorization [code] for a token. */
    suspend fun accessToken(code: String): OAuth {
        val request =
            tokenRequest(
                oauthClient = oauthClient,
                oauthUrl = oauthUrl,
                grantType = "authorization_code",
                grant = "code" to code,
            )

        return client
            .awaitSuccess(syncId = TrackerIds.BANGUMI, request = request)
            .parseAs<OAuth>(TrackerIds.BANGUMI)
    }

    private fun url(path: String): HttpUrl = apiUrl.newBuilder().addPathSegments(path).build()

    companion object {
        const val API_URL = "https://api.bgm.tv"
        const val OAUTH_URL = "https://bgm.tv/oauth/access_token"
        const val LOGIN_URL = "https://bgm.tv/oauth/authorize"
        const val REDIRECT_URL = "tachiyomij2k://bangumi-auth"

        private const val MIN_RATE = 0
        private const val MAX_RATE = 10
        private const val SEARCH_LIMIT = 20
        private const val HTTP_NOT_FOUND = 404

        // Bangumi's subject type 1 is books, which holds manga.
        private const val SUBJECT_TYPE_BOOK = 1

        // Book subjects of another platform (novels, art books) aren't manga.
        private const val PLATFORM_MANGA = "漫画"

        private val APP_JSON = "application/json".toMediaType()

        /** The page where the user allows the app, which redirects with a code and [state]. */
        fun authUrl(
            oauthClient: OAuthClient,
            state: String,
            loginUrl: String = LOGIN_URL,
        ): String =
            loginUrl
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter(name = "client_id", value = oauthClient.clientId)
                .addQueryParameter(name = "response_type", value = "code")
                .addQueryParameter(name = "redirect_uri", value = REDIRECT_URL)
                .addQueryParameter(name = "state", value = state)
                .build()
                .toString()

        /** The request that trades [token], the refresh token, for a new token. */
        fun refreshTokenRequest(
            oauthClient: OAuthClient,
            token: String,
            oauthUrl: String = OAUTH_URL,
        ): Request =
            tokenRequest(
                oauthClient = oauthClient,
                oauthUrl = oauthUrl,
                grantType = "refresh_token",
                grant = "refresh_token" to token,
            )

        // J2K's token form: the grant, the client, the grant's own field and the redirect, in this order.
        private fun tokenRequest(
            oauthClient: OAuthClient,
            oauthUrl: String,
            grantType: String,
            grant: Pair<String, String>,
        ): Request {
            val body =
                FormBody
                    .Builder()
                    .add(name = "grant_type", value = grantType)
                    .add(name = "client_id", value = oauthClient.clientId)
                    .add(name = "client_secret", value = oauthClient.clientSecret)
                    .add(name = grant.first, value = grant.second)
                    .add(name = "redirect_uri", value = REDIRECT_URL)
                    .build()

            return Request
                .Builder()
                .url(oauthUrl)
                .post(body)
                .build()
        }
    }
}
