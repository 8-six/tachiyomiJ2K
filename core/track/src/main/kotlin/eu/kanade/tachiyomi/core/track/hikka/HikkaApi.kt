package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.hikka.dto.HKManga
import eu.kanade.tachiyomi.core.track.hikka.dto.HKMangaPagination
import eu.kanade.tachiyomi.core.track.hikka.dto.HKOAuth
import eu.kanade.tachiyomi.core.track.hikka.dto.HKRead
import eu.kanade.tachiyomi.core.track.hikka.dto.HKUser
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Hikka's REST API, as J2K's `HikkaApi`. */
@Suppress("TooManyFunctions") // One function per J2K endpoint, plus the helpers they share.
internal class HikkaApi(
    private val client: OkHttpClient,
    credentials: TrackCredentials,
    private val oauthClient: OAuthClient,
    onExpired: () -> Unit,
    private val apiUrl: HttpUrl = BASE_API_URL.toHttpUrl(),
    private val siteUrl: HttpUrl = BASE_URL.toHttpUrl(),
) {
    private val interceptor = HikkaInterceptor(credentials = credentials, apiUrl = apiUrl, onExpired = onExpired)

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    // J2K writes tracking URLs without a trailing slash.
    private val siteBase = siteUrl.toString().trimEnd('/')

    /**
     * Hikka's consent page, with J2K's client reference and scope. Hikka's own flow has no state; it is
     * added so that the redirect can be checked against the request (see [Hikka.completeLogin]).
     */
    fun authUrl(request: OAuthRequest): String {
        requireConfigured()

        return siteUrl
            .newBuilder()
            .addPathSegment("oauth")
            .addQueryParameter(name = "reference", value = oauthClient.clientId)
            .addQueryParameter(name = "scope", value = SCOPE)
            .addQueryParameter(name = "state", value = request.state)
            .build()
            .toString()
    }

    fun setAuth(oauth: HKOAuth?) {
        interceptor.setAuth(oauth)
    }

    /** Exchanges the request [reference] of the redirect for a token, with the client secret. */
    suspend fun accessToken(reference: String): HKOAuth {
        requireConfigured()

        val payload =
            buildJsonObject {
                put(key = "request_reference", value = reference)
                put(key = "client_secret", value = oauthClient.clientSecret)
            }

        val request =
            Request
                .Builder()
                .url(apiUrl("auth", "token"))
                .post(payload.toBody())
                .build()

        return client.awaitSuccess(SYNC_ID, request).parseAs(SYNC_ID)
    }

    suspend fun getCurrentUser(): HKUser = authClient.awaitSuccess(SYNC_ID, get(apiUrl("user", "me"))).parseAs(SYNC_ID)

    suspend fun searchManga(query: String): List<TrackSearch> {
        val url =
            apiUrl(MANGA)
                .newBuilder()
                .addQueryParameter(name = "page", value = "1")
                .addQueryParameter(name = "size", value = SEARCH_PAGE_SIZE.toString())
                .build()
        val payload =
            buildJsonObject {
                putJsonArray("media_type") {}
                putJsonArray("status") {}
                put(key = "only_translated", value = false)
                putJsonArray("magazines") {}
                putJsonArray("genres") {}
                putJsonArray("score") {
                    add(MIN_SCORE)
                    add(MAX_SCORE)
                }

                put(key = "query", value = query)
                putJsonArray("sort") {
                    add("score:desc")
                    add("scored_by:desc")
                }
            }

        val request =
            Request
                .Builder()
                .url(url)
                .post(payload.toBody())
                .build()

        val page = authClient.awaitSuccess(SYNC_ID, request).parseAs<HKMangaPagination>(SYNC_ID)

        return page.list.map { it.toTrackSearch(siteBase) }
    }

    /** The user's entry for [track], or null when it isn't in the user's list. */
    suspend fun getRead(track: Track): HKRead? =
        try {
            authClient.awaitSuccess(SYNC_ID, get(readUrl(track))).parseAs<HKRead>(SYNC_ID)
        } catch (error: TrackerException.Http) {
            if (error.code == HTTP_NOT_FOUND) null else throw error
        }

    suspend fun getManga(track: Track): TrackSearch =
        authClient
            .awaitSuccess(SYNC_ID, get(apiUrl(MANGA, track.slug())))
            .parseAs<HKManga>(SYNC_ID)
            .toTrackSearch(siteBase)

    suspend fun deleteUserManga(track: Track) {
        val request =
            Request
                .Builder()
                .url(readUrl(track))
                .delete()
                .build()

        authClient.awaitSuccess(SYNC_ID, request).close()
    }

    /**
     * Saves [track] as the user's entry and returns it with what Hikka saved. A rereading track raises
     * the reread count to at least one, as Hikka has no rereading status. A date Hikka didn't send back
     * keeps the track's own.
     */
    suspend fun addUserManga(track: Track): Track {
        val savedRereads = getRead(track)?.rereads ?: 0
        val rereads = if (track.status == Hikka.REREADING && savedRereads == 0) 1 else savedRereads
        val payload =
            buildJsonObject {
                put(key = "note", value = "")
                put(key = "chapters", value = track.lastChapterRead.toInt())
                put(key = "volumes", value = 0)
                put(key = "rereads", value = rereads)
                put(key = "score", value = track.score.toInt())
                put(key = "status", value = track.toApiStatus())
                put(key = "start_date", value = millisToSeconds(track.startedReadingDate))
                put(key = "end_date", value = millisToSeconds(track.finishedReadingDate))
            }

        val request =
            Request
                .Builder()
                .url(readUrl(track))
                .put(payload.toBody())
                .build()
        val response = authClient.awaitSuccess(SYNC_ID, request).parseAs<HKRead>(SYNC_ID)

        return track.copy(
            lastChapterRead = response.chapters.toFloat(),
            score = response.score.toFloat(),
            status = toTrackStatus(response.status),
            startedReadingDate = response.startDate?.let(::secondsToMillis) ?: track.startedReadingDate,
            finishedReadingDate = response.endDate?.let(::secondsToMillis) ?: track.finishedReadingDate,
        )
    }

    private fun requireConfigured() {
        if (!oauthClient.isConfigured) throw TrackerException.NotConfigured(SYNC_ID)
    }

    private fun readUrl(track: Track): HttpUrl = apiUrl("read", MANGA, track.slug())

    private fun apiUrl(vararg segments: String): HttpUrl =
        apiUrl
            .newBuilder()
            .apply { segments.forEach(::addPathSegment) }
            .build()

    private fun get(url: HttpUrl): Request = Request.Builder().url(url).build()

    private fun JsonObject.toBody(): RequestBody = toString().toRequestBody(JsonMediaType)

    companion object {
        const val BASE_API_URL = "https://api.hikka.io"

        const val BASE_URL = "https://hikka.io"

        /** J2K's registered client. Its secret is not in the source: it comes in through [OAuthClient]. */
        const val CLIENT_REFERENCE = "8bd64e1b-4d93-4c41-a9a7-9149c437131f"

        private const val SYNC_ID = TrackerIds.HIKKA

        private const val MANGA = "manga"

        private const val SCOPE = "readlist,read:user-details"

        private const val SEARCH_PAGE_SIZE = 50

        private const val MIN_SCORE = 0

        private const val MAX_SCORE = 10

        private const val HTTP_NOT_FOUND = 404
    }
}
