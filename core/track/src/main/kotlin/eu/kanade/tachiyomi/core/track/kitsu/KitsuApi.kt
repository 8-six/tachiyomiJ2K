package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.Headers.Companion.headersOf
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.DateTimeException

/** Kitsu's JSON:API and its Algolia search, as J2K's `KitsuApi`. */
@Suppress("TooManyFunctions") // One function per J2K endpoint, plus the helpers they share.
internal class KitsuApi(
    private val client: OkHttpClient,
    interceptor: KitsuInterceptor,
    private val oauthClient: OAuthClient,
    private val endpoints: KitsuEndpoints = KitsuEndpoints(),
) {
    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    /** Adds the track to the user's list; the returned track's `mediaId` is the new library entry. */
    suspend fun addLibManga(
        track: Track,
        userId: String,
    ): Track {
        val data =
            buildJsonObject {
                putJsonObject(DATA) {
                    put(key = TYPE, value = LIBRARY_ENTRIES_TYPE)
                    putJsonObject(ATTRIBUTES) {
                        put(key = "status", value = track.toKitsuStatus())
                        put(key = "progress", value = track.lastChapterRead.toInt())
                        put(key = "private", value = track.isPrivate)
                    }

                    putJsonObject("relationships") {
                        putJsonObject("user") {
                            putJsonObject(DATA) {
                                put(key = ID, value = userId)
                                put(key = TYPE, value = "users")
                            }
                        }

                        putJsonObject("media") {
                            putJsonObject(DATA) {
                                put(key = ID, value = track.mediaId)
                                put(key = TYPE, value = MANGA)
                            }
                        }
                    }
                }
            }

        val request =
            Request
                .Builder()
                .url("${endpoints.baseUrl}$LIBRARY_ENTRIES")
                .headers(headersOf(CONTENT_TYPE, API_CONTENT_TYPE))
                .post(data.toApiBody())
                .build()
        val entryId =
            authClient.fetch<KitsuEntryResponse>(request).data?.id ?: throw TrackerException.InvalidResponse(SYNC_ID)

        return track.copy(mediaId = entryId, libraryId = entryId)
    }

    /** Sends the track's status, progress, score, dates and privacy, and takes the dates Kitsu kept. */
    suspend fun updateLibManga(track: Track): Track {
        val data =
            buildJsonObject {
                putJsonObject(DATA) {
                    put(key = TYPE, value = LIBRARY_ENTRIES_TYPE)
                    put(key = ID, value = track.mediaId)
                    putJsonObject(ATTRIBUTES) {
                        put(key = "status", value = track.toKitsuStatus())
                        val chapterCount =
                            listOfNotNull(track.totalChapters.takeIf { it > 0 }, track.lastChapterRead.toInt())

                        put(key = "progress", value = chapterCount.minOrNull())
                        put(key = "ratingTwenty", value = track.toKitsuScore())
                        put(key = "startedAt", value = KitsuDateHelper.convert(track.startedReadingDate))
                        put(key = "finishedAt", value = KitsuDateHelper.convert(track.finishedReadingDate))
                        put(key = "private", value = track.isPrivate)
                    }
                }
            }

        val request =
            Request
                .Builder()
                .url("${endpoints.baseUrl}$LIBRARY_ENTRIES/${track.mediaId}")
                .headers(headersOf(CONTENT_TYPE, API_CONTENT_TYPE))
                .patch(data.toApiBody())
                .build()
        val attributes = authClient.fetch<KitsuEntryResponse>(request).data?.attributes ?: return track
        val startedDate = decoding { KitsuDateHelper.parse(attributes.startedAt) }
        val finishedDate = decoding { KitsuDateHelper.parse(attributes.finishedAt) }

        return track.copy(
            startedReadingDate =
                if (track.startedReadingDate <= 0L || startedDate > 0) startedDate else track.startedReadingDate,
            finishedReadingDate =
                if (track.finishedReadingDate <= 0L || finishedDate > 0) finishedDate else track.finishedReadingDate,
        )
    }

    suspend fun remove(track: Track): Boolean {
        val data =
            buildJsonObject {
                putJsonObject(DATA) {
                    put(key = TYPE, value = LIBRARY_ENTRIES_TYPE)
                    put(key = ID, value = track.mediaId)
                }
            }

        val request =
            Request
                .Builder()
                .url("${endpoints.baseUrl}$LIBRARY_ENTRIES/${track.mediaId}")
                .headers(headersOf(CONTENT_TYPE, API_CONTENT_TYPE))
                .delete(data.toApiBody())
                .build()

        return authClient.awaitSuccess(SYNC_ID, request).use { it.isSuccessful }
    }

    /** Searches Kitsu's Algolia index with the key Kitsu hands the logged in user; [novel] keeps novels only. */
    suspend fun search(
        query: String,
        novel: Boolean = false,
    ): List<TrackSearch> {
        val keyRequest = Request.Builder().url(endpoints.algoliaKeyUrl).build()
        val key = authClient.fetch<KitsuAlgoliaKeyResponse>(keyRequest).media.key
        val body = buildJsonObject { put(key = "params", value = algoliaParams(query = query, novel = novel)) }
        val request =
            Request
                .Builder()
                .url(endpoints.algoliaUrl)
                .headers(headersOf("X-Algolia-Application-Id", ALGOLIA_APP_ID, "X-Algolia-API-Key", key))
                .post(body.toString().toRequestBody(JsonMediaType))
                .build()

        return client
            .fetch<KitsuSearchResponse>(request)
            .hits
            .filter { it.isNovel == novel }
            .map { decoding { it.toTrackSearch() } }
    }

    /** The user's library entry for the track's manga, or null when it isn't in the list. */
    suspend fun findLibManga(
        track: Track,
        userId: String,
    ): Track? {
        val url =
            libraryEntriesUrl()
                .encodedQuery("filter[manga_id]=${track.mediaId}&filter[user_id]=$userId")
                .addQueryParameter(name = INCLUDE, value = MANGA)
                .build()
        val response = authClient.fetch<KitsuLibraryResponse>(Request.Builder().url(url).build())

        return decoding { response.track }
    }

    /** The library entry of the track, which must exist. */
    suspend fun getLibManga(track: Track): Track {
        val url =
            libraryEntriesUrl()
                .encodedQuery("filter[id]=${track.mediaId}")
                .addQueryParameter(name = INCLUDE, value = MANGA)
                .build()
        val response = authClient.fetch<KitsuLibraryResponse>(Request.Builder().url(url).build())

        return decoding { response.track } ?: throw TrackerException.NotFound(SYNC_ID)
    }

    /**
     * Kitsu's details of the manga of a tracked entry, for [KitsuMetadata]. The track points at the user's library
     * entry, so the manga is looked up through it first; both calls need the login, as in J2K.
     */
    suspend fun getMangaDetails(track: Track): JsonObject {
        val entryUrl =
            libraryEntriesUrl()
                .addPathSegment(track.mediaId.toString())
                .addQueryParameter(name = INCLUDE, value = MANGA)
                .build()
        val mangaId =
            authClient
                .fetch<JsonObject>(Request.Builder().url(entryUrl).build())
                .obj(DATA)
                .obj("relationships")
                .obj(MANGA)
                .obj(DATA)
                .text(ID)
                ?: throw TrackerException.NotFound(SYNC_ID)
        val mangaUrl =
            "${endpoints.baseUrl}$MANGA"
                .toHttpUrl()
                .newBuilder()
                .addPathSegment(mangaId)
                // Sent as J2K writes it, the comma unescaped.
                .addEncodedQueryParameter(encodedName = INCLUDE, encodedValue = "categories,mangaStaff.person")
                .build()

        return authClient.fetch(Request.Builder().url(mangaUrl).build())
    }

    /** Logs in with the password grant. Throws [TrackerException.NotConfigured] without client credentials. */
    suspend fun login(
        username: String,
        password: String,
    ): KitsuOAuth {
        if (!oauthClient.isConfigured) throw TrackerException.NotConfigured(SYNC_ID)

        val formBody =
            FormBody
                .Builder()
                .add(name = "username", value = username)
                .add(name = "password", value = password)
                .add(name = "grant_type", value = "password")
                .add(name = "client_id", value = oauthClient.clientId)
                .add(name = "client_secret", value = oauthClient.clientSecret)
                .build()

        return client.fetch(
            Request
                .Builder()
                .url(endpoints.loginUrl)
                .post(formBody)
                .build(),
        )
    }

    /** The id of the logged in user. */
    suspend fun getCurrentUser(): String {
        val url =
            "${endpoints.baseUrl}users"
                .toHttpUrl()
                .newBuilder()
                .encodedQuery("filter[self]=true")
                .build()

        return authClient
            .fetch<KitsuUsersResponse>(Request.Builder().url(url).build())
            .data
            .firstOrNull()
            ?.id
            ?: throw TrackerException.InvalidResponse(SYNC_ID)
    }

    private suspend inline fun <reified T> OkHttpClient.fetch(request: Request): T =
        awaitSuccess(SYNC_ID, request).use { it.parseAs<T>(SYNC_ID) }

    private fun libraryEntriesUrl(): HttpUrl.Builder = "${endpoints.baseUrl}$LIBRARY_ENTRIES".toHttpUrl().newBuilder()

    private fun JsonObject.toApiBody() = toString().toRequestBody(apiMediaType)

    // What a decoded response can't be turned into is an invalid response.
    private inline fun <T> decoding(block: () -> T): T =
        try {
            block()
        } catch (error: IllegalArgumentException) {
            throw TrackerException.InvalidResponse(SYNC_ID, error)
        } catch (error: DateTimeException) {
            throw TrackerException.InvalidResponse(SYNC_ID, error)
        }

    companion object {
        private const val SYNC_ID = TrackerIds.KITSU

        private const val CONTENT_TYPE = "Content-Type"
        private const val API_CONTENT_TYPE = "application/vnd.api+json"

        private const val DATA = "data"
        private const val ID = "id"
        private const val TYPE = "type"
        private const val ATTRIBUTES = "attributes"
        private const val MANGA = "manga"
        private const val INCLUDE = "include"
        private const val LIBRARY_ENTRIES = "library-entries"
        private const val LIBRARY_ENTRIES_TYPE = "libraryEntries"

        private const val BASE_MANGA_URL = "https://kitsu.io/manga/"

        private const val ALGOLIA_APP_ID = "AWQO5J657S"

        private const val ALGOLIA_FILTER =
            "&facetFilters=%5B%22kind%3Amanga%22%5D&attributesToRetrieve=%5B%22synopsis%22%2C%22canonicalTitle%22" +
                "%2C%22chapterCount%22%2C%22posterImage%22%2C%22startDate%22%2C%22subtype%22%2C%22endDate%22%2C%20" +
                "%22id%22%5D"

        /** Kitsu files novels as manga of the novel subtype. */
        const val ALGOLIA_NOVEL_FILTER =
            "&facetFilters=%5B%22kind%3Amanga%22%2C%22subtype%3Anovel%22%5D&attributesToRetrieve=%5B%22synopsis" +
                "%22%2C%22canonicalTitle%22%2C%22chapterCount%22%2C%22posterImage%22%2C%22startDate%22%2C%22subtype" +
                "%22%2C%22endDate%22%2C%20%22id%22%5D"

        private val apiMediaType: MediaType = API_CONTENT_TYPE.toMediaType()

        fun mangaUrl(remoteId: Long): String = BASE_MANGA_URL + remoteId

        /** The Algolia `params` of a search: the encoded query and J2K's manga or novel filter. */
        fun algoliaParams(
            query: String,
            novel: Boolean,
        ): String =
            // The overload that takes a Charset came with Android 13.
            "query=${URLEncoder.encode(query, Charsets.UTF_8.name())}" +
                if (novel) ALGOLIA_NOVEL_FILTER else ALGOLIA_FILTER

        /** The request that trades [refreshToken] for a new token, or null without client credentials. */
        fun refreshTokenRequest(
            endpoints: KitsuEndpoints,
            oauthClient: OAuthClient,
            refreshToken: String,
        ): Request? {
            if (!oauthClient.isConfigured) return null

            val formBody =
                FormBody
                    .Builder()
                    .add(name = "grant_type", value = "refresh_token")
                    .add(name = "refresh_token", value = refreshToken)
                    .add(name = "client_id", value = oauthClient.clientId)
                    .add(name = "client_secret", value = oauthClient.clientSecret)
                    .build()

            return Request
                .Builder()
                .url(endpoints.loginUrl)
                .post(formBody)
                .build()
        }
    }
}
