package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.bodyText
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * AniList's GraphQL API, with J2K's queries and payloads. [apiUrl] is the GraphQL endpoint and
 * [zone] the time zone reading dates are converted in (the device's in the app).
 */
@Suppress("TooManyFunctions") // One function per call of J2K's AnilistApi, plus the request helpers they share.
class AnilistApi(
    client: OkHttpClient,
    interceptor: AnilistInterceptor,
    private val apiUrl: String = API_URL,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    // One budget for every call: AniList counts them all, signed or not.
    private val rateLimit = AnilistRateLimit(permits = RATE_LIMIT_PERMITS, periodMillis = RATE_LIMIT_PERIOD_MILLIS)

    private val authClient =
        client
            .newBuilder()
            .addInterceptor(interceptor)
            .addInterceptor(rateLimit)
            .build()

    // The public calls go out unsigned, as J2K sends them, so an expired login doesn't stop them.
    private val publicClient = client.newBuilder().addInterceptor(rateLimit).build()

    /** Adds [track] to the user's list and returns it with its list entry id. */
    suspend fun addLibManga(track: Track): Track {
        val payload =
            graphQl(AnilistQueries.addToLibraryQuery()) {
                put(key = "mangaId", value = track.mediaId)
                put(key = "progress", value = track.lastChapterRead.toInt())
                put(key = "status", value = toAnilistStatus(track.status))
                put(key = "private", value = track.isPrivate)
                putDates(track)
            }

        val saved = post<AnilistDto.SaveData>(payload).entry

        return track.copy(libraryId = saved.id)
    }

    /** Saves [track] to its list entry and returns it with the reading dates AniList kept. */
    suspend fun updateLibraryManga(track: Track): Track {
        val payload =
            graphQl(AnilistQueries.updateInLibraryQuery()) {
                put(key = "listId", value = track.libraryId)
                put(key = "progress", value = track.lastChapterRead.toInt())
                put(key = "status", value = toAnilistStatus(track.status))
                put(key = "score", value = track.score.toInt())
                put(key = "private", value = track.isPrivate)
                putDates(track)
            }

        val saved = post<AnilistDto.SaveData>(payload).entry
        val startedDate = saved.startedAt.toEpochMillis(zone)
        val finishedDate = saved.completedAt.toEpochMillis(zone)

        return track.copy(
            startedReadingDate =
                if (track.startedReadingDate <= 0L || startedDate > 0) startedDate else track.startedReadingDate,
            finishedReadingDate =
                if (track.finishedReadingDate <= 0L || finishedDate > 0) finishedDate else track.finishedReadingDate,
        )
    }

    /** Counts one more reread of list entry [listId], when a reread is finished. */
    suspend fun incrementRepeat(listId: Long) {
        val query = graphQl(AnilistQueries.REPEAT_QUERY) { put(key = ID, value = listId) }
        val current = post<AnilistDto.RepeatData>(query).mediaList?.repeat ?: 0

        val payload =
            graphQl(AnilistQueries.REPEAT_MUTATION) {
                put(key = ID, value = listId)
                put(key = "repeat", value = current + 1)
            }

        authClient.awaitSuccess(syncId = TrackerIds.ANILIST, request = request(payload)).bodyText(TrackerIds.ANILIST)
    }

    suspend fun search(
        search: String,
        novel: Boolean = false,
    ): List<TrackSearch> {
        val payload = graphQl(AnilistQueries.searchQuery(novel)) { put(key = "query", value = search) }

        return post<AnilistDto.SearchData>(payload).page.media.map { it.toTrackSearch() }
    }

    /** The entry of [track]'s work in the list of user [userId], or null when it isn't there. */
    suspend fun findLibManga(
        track: Track,
        userId: Int,
    ): Track? {
        val payload =
            graphQl(AnilistQueries.findLibraryMangaQuery()) {
                put(key = ID, value = userId)
                put(key = "manga_id", value = track.mediaId)
            }

        return post<AnilistDto.LibraryData>(payload)
            .page
            .mediaList
            .firstOrNull()
            ?.toTrack(zone)
    }

    /** Deletes [track]'s list entry; true once AniList accepted it, as J2K answers. */
    suspend fun remove(track: Track): Boolean {
        val payload =
            graphQl(AnilistQueries.deleteFromLibraryQuery()) { put(key = "listId", value = track.libraryId) }

        authClient.awaitSuccess(syncId = TrackerIds.ANILIST, request = request(payload)).bodyText(TrackerIds.ANILIST)

        return true
    }

    /** The user's id and score format. */
    suspend fun getCurrentUser(): Pair<Int, String> {
        val payload = buildJsonObject { put(key = QUERY, value = AnilistQueries.currentUserQuery()) }
        val viewer = post<AnilistDto.ViewerData>(payload).viewer

        return viewer.id to viewer.mediaListOptions.scoreFormat
    }

    /** The `Media` object of a manga for [AniListMetadata]. Public: sent without a login. */
    suspend fun getMediaDetails(mediaId: Long): JsonObject {
        val payload = graphQl(AnilistQueries.metadataQuery()) { put(key = ID, value = mediaId) }

        return publicPost(payload).obj("data").obj("Media") ?: throw TrackerException.NotFound(TrackerIds.ANILIST)
    }

    /** The answer to [AnilistQueries.recommendationsQuery], for `TrackRecommendations.anilist`. Public too. */
    suspend fun getRecommendations(mediaId: Long): JsonObject {
        val payload = graphQl(AnilistQueries.recommendationsQuery()) { put(key = ID, value = mediaId) }

        return publicPost(payload)
    }

    /** The answer to [AnilistQueries.relationsQuery], for `TrackRelations.anilist`. Public too. */
    suspend fun getRelations(mediaId: Long): JsonObject {
        val payload = graphQl(AnilistQueries.relationsQuery()) { put(key = ID, value = mediaId) }

        return publicPost(payload)
    }

    @Suppress("MissingUseCall") // parseAs closes the response.
    private suspend fun publicPost(payload: JsonObject): JsonObject =
        publicClient
            .awaitSuccess(syncId = TrackerIds.ANILIST, request = request(payload))
            .parseAs<JsonObject>(TrackerIds.ANILIST)

    @Suppress("MissingUseCall") // parseAs closes the response.
    private suspend inline fun <reified T> post(payload: JsonObject): T =
        authClient
            .awaitSuccess(syncId = TrackerIds.ANILIST, request = request(payload))
            .parseAs<AnilistDto.Response<T>>(TrackerIds.ANILIST)
            .data

    private fun request(payload: JsonObject): Request =
        Request
            .Builder()
            .url(apiUrl)
            .post(payload.toString().toRequestBody(JsonMediaType))
            .build()

    private fun graphQl(
        query: String,
        variables: JsonObjectBuilder.() -> Unit,
    ): JsonObject =
        buildJsonObject {
            put(key = QUERY, value = query)
            putJsonObject(key = "variables", builderAction = variables)
        }

    private fun JsonObjectBuilder.putDates(track: Track) {
        val dates = listOf("startedAt" to track.startedReadingDate, "completedAt" to track.finishedReadingDate)

        for ((key, millis) in dates) {
            val date = anilistDate(millis = millis, zone = zone) ?: continue

            // Unset parts are left out, as J2K's Json encodes the date: an empty date clears it on AniList.
            putJsonObject(key) {
                date.year?.let { put(key = "year", value = it) }
                date.month?.let { put(key = "month", value = it) }
                date.day?.let { put(key = "day", value = it) }
            }
        }
    }

    companion object {
        const val CLIENT_ID = "47403"

        const val API_URL = "https://graphql.anilist.co/"

        const val BASE_URL = "https://anilist.co/api/v2/"

        private const val BASE_MANGA_URL = "https://anilist.co/manga/"

        private const val RATE_LIMIT_PERMITS = 85

        private val RATE_LIMIT_PERIOD_MILLIS = TimeUnit.MINUTES.toMillis(1)

        private const val ID = "id"

        private const val QUERY = "query"

        fun mangaUrl(mediaId: Long): String = BASE_MANGA_URL + mediaId

        /** J2K's implicit-grant authorization address, with the [state] the redirect must send back. */
        fun authUrl(
            state: String,
            baseUrl: String = BASE_URL,
        ): HttpUrl =
            "${baseUrl}oauth/authorize"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter(name = "client_id", value = CLIENT_ID)
                .addQueryParameter(name = "response_type", value = "token")
                .addQueryParameter(name = "state", value = state)
                .build()
    }
}
