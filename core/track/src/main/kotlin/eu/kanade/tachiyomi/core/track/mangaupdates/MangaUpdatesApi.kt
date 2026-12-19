package eu.kanade.tachiyomi.core.track.mangaupdates

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.Context
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.ListItem
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.LoginResponse
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.Rating
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.Record
import eu.kanade.tachiyomi.core.track.mangaupdates.dto.SearchResponse
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val SYNC_ID = TrackerIds.MANGA_UPDATES

private const val HTTP_OK = 200

private const val LISTS_PATH = "v1/lists/series"

/**
 * MangaUpdates' REST API. Search and login go out with [client] alone; the list and rating calls go
 * through [interceptor], which signs them with the session token.
 */
class MangaUpdatesApi(
    interceptor: MangaUpdatesInterceptor,
    private val client: OkHttpClient,
    baseUrl: String = BASE_URL,
) {
    private val baseUrl: HttpUrl = baseUrl.toHttpUrl()

    private val contentType: MediaType = "application/vnd.api+json".toMediaType()

    private val authClient: OkHttpClient =
        client
            .newBuilder()
            .addInterceptor(interceptor)
            .build()

    /** The user's list entry of [track]'s series, with the user's rating when there is one. */
    suspend fun getSeriesListItem(track: Track): Pair<ListItem, Rating?> {
        val listItem = authClient.fetch<ListItem>(request(method = "GET", path = "$LISTS_PATH/${track.mediaId}"))
        val rating = getSeriesRating(track)

        return listItem to rating
    }

    suspend fun addSeriesToList(track: Track) {
        authClient.sendForStatus(request(method = "POST", path = LISTS_PATH, body = createTrackBody(track)))
    }

    /** Takes [track]'s series off the user's lists; true when MangaUpdates answered 200. */
    suspend fun removeSeriesFromList(track: Track): Boolean {
        val body = buildJsonArray { add(track.mediaId) }
        val request = request(method = "POST", path = "$LISTS_PATH/delete", body = body)

        return authClient.awaitSuccess(syncId = SYNC_ID, request = request).use { it.code == HTTP_OK }
    }

    /** Moves [track]'s series to its list with its chapter, then sets or clears the user's rating. */
    suspend fun updateSeriesListItem(track: Track) {
        authClient.sendForStatus(request(method = "POST", path = "$LISTS_PATH/update", body = createTrackBody(track)))
        updateSeriesRating(track)
    }

    /**
     * Everything MangaUpdates knows about a series, for [MangaUpdatesMetadata] and the recommendations. It is public,
     * so it goes out unsigned with [client] even when logged in, as in J2K.
     */
    suspend fun getSeries(seriesId: Long): JsonObject =
        client.fetch<JsonObject>(request(method = "GET", path = "v1/series/$seriesId"))

    suspend fun search(
        query: String,
        isNovel: Boolean = false,
    ): List<Record> {
        val body = searchBody(query = query, isNovel = isNovel)

        return client
            .fetch<SearchResponse>(request(method = "POST", path = "v1/series/search", body = body))
            .results
            .map { it.record }
    }

    /** Opens a session for [username]; null when MangaUpdates answered without one. */
    suspend fun authenticate(
        username: String,
        password: String,
    ): Context? {
        val body =
            buildJsonObject {
                put(key = "username", value = username)
                put(key = "password", value = password)
            }

        return client.fetch<LoginResponse>(request(method = "PUT", path = "v1/account/login", body = body)).context
    }

    // A series the user never rated answers 404, which is no rating rather than a failure, as in J2K.
    private suspend fun getSeriesRating(track: Track): Rating? =
        try {
            authClient.fetch<Rating>(request(method = "GET", path = ratingPath(track)))
        } catch (_: TrackerException.Http) {
            null
        } catch (_: TrackerException.InvalidResponse) {
            null
        }

    private suspend fun updateSeriesRating(track: Track) {
        val request =
            if (track.score != 0f) {
                request(
                    method = "PUT",
                    path = ratingPath(track),
                    body = buildJsonObject { put(key = "rating", value = track.score) },
                )
            } else {
                request(method = "DELETE", path = ratingPath(track))
            }

        authClient.sendForStatus(request)
    }

    private fun request(
        method: String,
        path: String,
        body: JsonElement? = null,
    ): Request =
        Request
            .Builder()
            .url(baseUrl.newBuilder().addPathSegments(path).build())
            .method(method = method, body = body?.run { toString().toRequestBody(contentType) })
            .build()

    companion object {
        const val BASE_URL = "https://api.mangaupdates.com"

        /** The search body: manga leave out novels and drama CDs; novels ask for the Novel type only. */
        fun searchBody(
            query: String,
            isNovel: Boolean,
        ): JsonObject =
            buildJsonObject {
                put(key = "search", value = query)

                if (isNovel) {
                    putJsonArray("type") { add("Novel") }
                } else {
                    putJsonArray("filter_types") {
                        add("drama cd")
                        add("novel")
                    }
                }
            }

        private fun ratingPath(track: Track): String = "v1/series/${track.mediaId}/rating"

        private fun createTrackBody(track: Track): JsonArray =
            buildJsonArray {
                addJsonObject {
                    putJsonObject("series") {
                        put(key = "id", value = track.mediaId)
                    }

                    put(key = "list_id", value = track.status)
                    putJsonObject("status") {
                        put(key = "chapter", value = track.lastChapterRead.toInt())
                    }
                }
            }
    }
}

// parseAs reads the body and closes the response.
@Suppress("MissingUseCall")
private suspend inline fun <reified T> OkHttpClient.fetch(request: Request): T =
    awaitSuccess(syncId = SYNC_ID, request = request).parseAs<T>(SYNC_ID)

// The body isn't needed, so the response is closed at once.
private suspend fun OkHttpClient.sendForStatus(request: Request) {
    awaitSuccess(syncId = SYNC_ID, request = request).use { }
}
