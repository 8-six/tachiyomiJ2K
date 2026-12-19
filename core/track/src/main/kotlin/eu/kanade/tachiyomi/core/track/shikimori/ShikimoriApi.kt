package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonArray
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
 * Shikimori's REST API, as J2K's `ShikimoriApi`. [baseUrl] is the site, [Shikimori.BASE_URL] unless a
 * test points it elsewhere; tracking and cover URLs are built on it too.
 */
@Suppress("TooManyFunctions") // J2K's ShikimoriApi calls, one function each, and their request builders.
internal class ShikimoriApi(
    private val client: OkHttpClient,
    private val oauthClient: OAuthClient,
    credentials: TrackCredentials,
    userAgent: String,
    baseUrl: String,
    clock: () -> Long,
) {
    /** The site, without a trailing slash: tracking, cover and image URLs are built on it. */
    val baseUrl = baseUrl.trimEnd('/')

    private val apiUrl = "${this.baseUrl}/api"

    private val oauthUrl = "${this.baseUrl}/oauth/token"

    private val interceptor =
        ShikimoriInterceptor(
            credentials = credentials,
            userAgent = userAgent,
            clock = clock,
            refreshRequest = ::refreshTokenRequest,
        )

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    /** Adds [track] to the list of the user [userId], or updates its entry: Shikimori's POST does both. */
    suspend fun addLibManga(
        track: Track,
        userId: String,
    ): Track {
        val payload =
            buildJsonObject {
                putJsonObject("user_rate") {
                    put(key = "user_id", value = userId)
                    put(key = "target_id", value = track.mediaId)
                    put(key = "target_type", value = TARGET_TYPE)
                    put(key = "chapters", value = track.lastChapterRead.toInt())
                    put(key = "score", value = track.score.toInt())
                    put(key = "status", value = toShikimoriStatus(track.status))
                }
            }

        val request =
            Request
                .Builder()
                .url("$apiUrl/v2/user_rates")
                .post(payload.toString().toRequestBody(JsonMediaType))
                .build()

        authClient.awaitSuccess(syncId = SYNC_ID, request = request).use { }

        return track
    }

    suspend fun updateLibManga(
        track: Track,
        userId: String,
    ): Track = addLibManga(track = track, userId = userId)

    suspend fun search(query: String): List<TrackSearch> {
        val url =
            "$apiUrl/mangas"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter(name = "order", value = "popularity")
                .addQueryParameter(name = "search", value = query)
                .addQueryParameter(name = "limit", value = SEARCH_LIMIT)
                .build()

        return authClient
            .awaitSuccess(syncId = SYNC_ID, request = Request.Builder().url(url).build())
            .parseAs<List<ShikimoriManga>>(SYNC_ID)
            .map(::toTrackSearch)
    }

    /**
     * Deletes the entry of [track] from the list of the user [userId]. As in J2K, any failure,
     * including an entry that isn't there, is false.
     */
    suspend fun remove(
        track: Track,
        userId: String,
    ): Boolean =
        try {
            val rate = userRates(mediaId = track.mediaId, userId = userId).lastOrNull()

            if (rate != null) {
                val request =
                    Request
                        .Builder()
                        .url("$apiUrl/v2/user_rates/${rate.id}")
                        .delete()
                        .build()

                authClient.awaitSuccess(syncId = SYNC_ID, request = request).use { }
            }

            rate != null
        } catch (_: IOException) {
            // J2K logs the failure and reports it as false; the caller keeps the local track.
            false
        }

    /** The entry of [track] in the list of the user [userId], or null when it isn't there. */
    suspend fun findLibManga(
        track: Track,
        userId: String,
    ): Track? {
        val manga =
            authClient
                .awaitSuccess(syncId = SYNC_ID, request = Request.Builder().url(mangaUrl(track.mediaId)).build())
                .parseAs<ShikimoriManga>(SYNC_ID)
        val rates = userRates(mediaId = track.mediaId, userId = userId)

        // J2K refuses this too: a work is in a list once.
        if (rates.size > 1) {
            throw TrackerException.InvalidResponse(SYNC_ID)
        }

        return rates.firstOrNull()?.let { rate -> toTrack(rate = rate, manga = manga, mediaId = track.mediaId) }
    }

    /**
     * A manga and the people who made it, for [ShikimoriMetadata]. The people are nice to have: when they can't be
     * loaded the manga is still worth keeping, as in J2K. Unlike J2K, which caught every exception there, a
     * cancellation is not taken for a failure.
     */
    suspend fun getMangaWithRoles(mediaId: Long): Pair<JsonObject, JsonArray> {
        val manga =
            authClient
                .awaitSuccess(syncId = SYNC_ID, request = Request.Builder().url(mangaUrl(mediaId)).build())
                .parseAs<JsonObject>(SYNC_ID)
        val rolesUrl = mangaUrl(mediaId).newBuilder().addPathSegment("roles").build()
        val roles =
            try {
                authClient
                    .awaitSuccess(syncId = SYNC_ID, request = Request.Builder().url(rolesUrl).build())
                    .parseAs<JsonArray>(SYNC_ID)
            } catch (_: IOException) {
                JsonArray(emptyList())
            }

        return manga to roles
    }

    suspend fun getCurrentUser(): Int {
        val request = Request.Builder().url("$apiUrl/users/whoami").build()

        val user = authClient.awaitSuccess(syncId = SYNC_ID, request = request).parseAs<ShikimoriUser>(SYNC_ID)

        return user.id
    }

    /** Exchanges the authorization [code] for a token, without the token interceptor. */
    suspend fun accessToken(code: String): ShikimoriOAuth {
        val request =
            tokenRequest(
                grantType = "authorization_code",
                params = listOf("code" to code, "redirect_uri" to Shikimori.REDIRECT_URI),
            )

        return client.awaitSuccess(syncId = SYNC_ID, request = request).parseAs<ShikimoriOAuth>(SYNC_ID)
    }

    /** Uses [oauth] for the API from now on and stores it; null forgets it. */
    fun newAuth(oauth: ShikimoriOAuth?) {
        interceptor.newAuth(oauth)
    }

    fun authUrl(state: String): HttpUrl =
        "$baseUrl/oauth/authorize"
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter(name = "client_id", value = oauthClient.clientId)
            .addQueryParameter(name = "redirect_uri", value = Shikimori.REDIRECT_URI)
            .addQueryParameter(name = "response_type", value = "code")
            .addQueryParameter(name = "state", value = state)
            .build()

    private fun mangaUrl(mediaId: Long): HttpUrl =
        "$apiUrl/mangas".toHttpUrl().newBuilder().addPathSegment(mediaId.toString()).build()

    private suspend fun userRates(
        mediaId: Long,
        userId: String,
    ): List<ShikimoriUserRate> {
        val url =
            "$apiUrl/v2/user_rates"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter(name = "user_id", value = userId)
                .addQueryParameter(name = "target_id", value = mediaId.toString())
                .addQueryParameter(name = "target_type", value = TARGET_TYPE)
                .build()

        return authClient
            .awaitSuccess(syncId = SYNC_ID, request = Request.Builder().url(url).build())
            .parseAs<List<ShikimoriUserRate>>(SYNC_ID)
    }

    private fun refreshTokenRequest(refreshToken: String): Request =
        tokenRequest(grantType = "refresh_token", params = listOf("refresh_token" to refreshToken))

    private fun tokenRequest(
        grantType: String,
        params: List<Pair<String, String>>,
    ): Request {
        val body =
            FormBody
                .Builder()
                .add(name = "grant_type", value = grantType)
                .add(name = "client_id", value = oauthClient.clientId)
                .add(name = "client_secret", value = oauthClient.clientSecret)

        params.forEach { (name, value) -> body.add(name = name, value = value) }

        return Request
            .Builder()
            .url(oauthUrl)
            .post(body.build())
            .build()
    }

    private fun toTrackSearch(manga: ShikimoriManga): TrackSearch =
        TrackSearch(
            track =
                Track(
                    syncId = SYNC_ID,
                    mediaId = manga.id,
                    title = manga.name,
                    totalChapters = manga.chapters,
                    trackingUrl = baseUrl + manga.url,
                ),
            coverUrl =
                manga.image
                    ?.preview
                    ?.let { baseUrl + it }
                    .orEmpty(),
            publishingStatus = manga.status.orEmpty(),
            publishingType = manga.kind.orEmpty(),
            startDate = manga.airedOn.orEmpty(),
        )

    private fun toTrack(
        rate: ShikimoriUserRate,
        manga: ShikimoriManga,
        mediaId: Long,
    ): Track =
        // J2K put the entry's id in `media_id`, where nothing read it; here the work keeps its media id
        // and the entry id is the library id.
        Track(
            syncId = SYNC_ID,
            mediaId = mediaId,
            libraryId = rate.id,
            title = manga.name,
            totalChapters = manga.chapters,
            lastChapterRead = rate.chapters,
            score = rate.score.toFloat(),
            status = toTrackStatus(rate.status) ?: throw TrackerException.InvalidResponse(SYNC_ID),
            trackingUrl = baseUrl + manga.url,
        )

    private companion object {
        const val SYNC_ID = TrackerIds.SHIKIMORI
        const val TARGET_TYPE = "Manga"
        const val SEARCH_LIMIT = "20"
    }
}
