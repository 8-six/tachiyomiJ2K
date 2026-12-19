package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.metadata.array
import eu.kanade.tachiyomi.core.track.metadata.long
import eu.kanade.tachiyomi.core.track.metadata.obj
import eu.kanade.tachiyomi.core.track.metadata.text
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.math.RoundingMode
import java.time.Clock
import java.time.ZoneId
import java.util.Locale

/**
 * The calls of J2K's `MangaBakaApi` that tracking and the series' details need. Every request carries
 * [userAgent]; library and profile calls are signed by [MangaBakaInterceptor]. Search, the series'
 * details, its similar series, covers and the genres are public and go out unsigned, as in J2K.
 * [zone] is the time zone reading dates are converted in (the device's in the app).
 */
@Suppress("TooManyFunctions") // One function per call of J2K's MangaBakaApi, plus the request builders they share.
internal class MangaBakaApi(
    client: OkHttpClient,
    credentials: TrackCredentials,
    private val userAgent: String,
    endpoints: MangaBakaEndpoints = MangaBakaEndpoints(),
    clock: Clock = Clock.systemUTC(),
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    private val baseApiUrl = endpoints.apiUrl.toHttpUrl()

    private val baseOAuthUrl = endpoints.oauthUrl.toHttpUrl()

    private val tokenUrl = baseOAuthUrl.newBuilder().addPathSegment("token").build()

    private val client =
        client
            .newBuilder()
            .addInterceptor(::addUserAgent)
            .build()

    private val interceptor =
        MangaBakaInterceptor(credentials = credentials, refreshRequest = ::refreshTokenRequest, clock = clock)

    private val authClient =
        this.client
            .newBuilder()
            .addInterceptor(interceptor)
            .build()

    @Volatile
    private var genreLabels: Map<String, String>? = null

    /** The authorization address with the S256 PKCE challenge and the state of [request], as J2K builds it. */
    fun authUrl(request: OAuthRequest): String =
        baseOAuthUrl
            .newBuilder()
            .addPathSegment("authorize")
            .addQueryParameter(name = CLIENT_ID_PARAM, value = CLIENT_ID)
            .addQueryParameter(name = "code_challenge", value = request.codeChallenge)
            .addQueryParameter(name = CODE_CHALLENGE_METHOD_PARAM, value = PKCE_METHOD)
            .addQueryParameter(name = "response_type", value = "code")
            .addQueryParameter(name = SCOPE_PARAM, value = SCOPES)
            .addQueryParameter(name = REDIRECT_URI_PARAM, value = REDIRECT_URI)
            .addQueryParameter(name = "state", value = request.state)
            .build()
            .toString()

    fun setAuth(oauth: MangaBakaOAuth?) {
        interceptor.setAuth(oauth)
    }

    suspend fun getAccessToken(
        code: String,
        codeVerifier: String,
    ): MangaBakaOAuth {
        val body =
            FormBody
                .Builder()
                .add(name = CLIENT_ID_PARAM, value = CLIENT_ID)
                .add(name = "code", value = code)
                .add(name = "code_verifier", value = codeVerifier)
                .add(name = CODE_CHALLENGE_METHOD_PARAM, value = PKCE_METHOD)
                .add(name = GRANT_TYPE_PARAM, value = "authorization_code")
                .add(name = REDIRECT_URI_PARAM, value = REDIRECT_URI)
                .add(name = SCOPE_PARAM, value = SCOPES)
                .build()
        val request =
            Request
                .Builder()
                .url(tokenUrl)
                .post(body)
                .build()

        return client.fetch(request)
    }

    suspend fun getCurrentUser(): MangaBakaUserProfile {
        val url = apiUrl("my", "profile")

        return authClient.fetch<MangaBakaResponse<MangaBakaUserProfile>>(getRequest(url)).data
    }

    /** Manga matching [query]; MangaBaka's novels are left out, as in J2K. */
    suspend fun search(query: String): List<TrackSearch> {
        val url =
            apiUrlBuilder(SERIES, "search")
                .addQueryParameter(name = "q", value = query)
                .addQueryParameter(name = "type_not", value = "novel")
                .build()

        return client
            .fetch<MangaBakaResponse<List<MangaBakaItem>>>(getRequest(url))
            .data
            .map(::toTrackSearch)
    }

    /** The series [id], or null when MangaBaka has none. */
    suspend fun getMangaDetails(id: Long): TrackSearch? = getSeries(id)?.let(::toTrackSearch)

    /** Full details of the series [id], or null when MangaBaka has none. Public: it never sends the token. */
    suspend fun getSeriesDetails(id: Long): MangaBakaItem? =
        notFoundAsNull {
            client.fetch<MangaBakaResponse<MangaBakaItem>>(getRequest(apiUrl(SERIES, id.toString()))).data
        }

    /**
     * The series MangaBaka finds similar to [id] (shared tags, authors and relations), most similar first. An entry
     * that can't be read is skipped. Public: it never sends the token.
     */
    suspend fun getSimilar(id: Long): List<TrackSearch> {
        val url =
            apiUrlBuilder(SERIES, id.toString(), "similar")
                .addQueryParameter(name = "limit", value = SIMILAR_LIMIT.toString())
                .build()

        return client
            .fetch<JsonObject>(getRequest(url))
            .array(DATA)
            .mapNotNull { element -> element.obj()?.get(SERIES)?.let(::decodeItem) }
            .map(::toTrackSearch)
    }

    /**
     * The sequels, prequels and other series MangaBaka relates to [id], at most [MAX_RELATIONS] of J2K's
     * [RELATION_KINDS], each read with one more request. A related series that can't be read is left out, as in
     * J2K. Public: it never sends the token.
     */
    suspend fun getRelations(id: Long): List<TrackRelation> {
        val targets =
            client
                .fetch<JsonObject>(getRequest(apiUrl(SERIES, id.toString())))
                .obj(DATA)
                .array("relationships_v2")
                .mapNotNull(::relationTarget)
                .take(MAX_RELATIONS)

        return targets.mapNotNull { (kind, target) -> relatedSeries(kind = kind, id = target) }
    }

    // The relation's kind and the related series' id, when it is one of J2K's kinds.
    private fun relationTarget(element: JsonElement): Pair<String, Long>? {
        val kind = element.obj().text("relation_type")?.lowercase()
        val target = element.obj()?.get("to_series_id").long()

        return if (kind != null && kind in RELATION_KINDS && target != null) kind to target else null
    }

    private suspend fun relatedSeries(
        kind: String,
        id: Long,
    ): TrackRelation? {
        val item =
            try {
                getSeriesDetails(id)
            } catch (_: IOException) {
                null
            }

        return item?.let { series ->
            TrackRelation(
                syncId = SYNC_ID,
                kind = kind,
                title = series.chooseBestTitle(),
                mediaId = series.id,
                coverUrl = (series.cover.x250?.x1 ?: series.cover.bestUrl()).orEmpty(),
                trackingUrl = "$BASE_URL/${series.id}",
            )
        }
    }

    /**
     * The extra covers (volumes, seasons, ...) of the series [id], up to [MAX_IMAGE_PAGES] pages of them; none when
     * MangaBaka has no such series. Public: it never sends the token.
     */
    suspend fun getSeriesImages(id: Long): List<MangaBakaImage> {
        val images = mutableListOf<MangaBakaImage>()
        var url: HttpUrl? =
            apiUrlBuilder(SERIES, id.toString(), "images")
                .addQueryParameter(name = "limit", value = IMAGES_PAGE_SIZE.toString())
                .build()
        var pages = 0

        while (url != null && pages < MAX_IMAGE_PAGES) {
            val page =
                notFoundAsNull { client.fetch<MangaBakaImagesPage>(getRequest(url)) }
                    ?: break

            pages++
            images += page.data
            url = page.pagination?.next?.let(::sameApiUrl)
        }

        return images
    }

    /**
     * The label of every genre slug, like "Slice of Life" for `slice_of_life`, asked for once. Empty when they can't
     * be had, so the slugs are shown instead. Public: it never sends the token.
     */
    suspend fun getGenreLabels(): Map<String, String> {
        genreLabels?.let { return it }

        return try {
            client
                .fetch<MangaBakaResponse<List<MangaBakaGenre>>>(getRequest(apiUrl("genres")))
                .data
                .associate { it.value to it.label }
                .also { genreLabels = it }
        } catch (_: IOException) {
            // Not worth failing the details for: the slugs are shown instead, and asked for again next time.
            emptyMap()
        }
    }

    /** Adds [track] to the user's library. MangaBaka answers `true` only, so [track] is returned as sent. */
    suspend fun addLibManga(track: Track): Track {
        val body =
            buildJsonObject {
                put(key = IS_PRIVATE, value = track.isPrivate)
                put(key = STATE, value = toApiStatus(track.status))
                progressOf(track)?.let { put(key = PROGRESS_CHAPTER, value = it) }
                ratingOf(track)?.let { put(key = RATING, value = it) }
                formatDateOrNull(track.startedReadingDate)?.let { put(key = START_DATE, value = it) }
                formatDateOrNull(track.finishedReadingDate)?.let { put(key = FINISH_DATE, value = it) }
            }

        val request =
            Request
                .Builder()
                .url(libraryUrl(track.mediaId))
                .post(body.toString().toRequestBody(JsonMediaType))
                .build()

        authClient.awaitSuccess(SYNC_ID, request).close()

        return track
    }

    /** Sends [track]'s library entry; what it lacks is cleared on MangaBaka. Returns [track] as sent. */
    suspend fun updateLibManga(track: Track): Track {
        val body =
            buildJsonObject {
                put(key = STATE, value = toApiStatus(track.status))
                put(key = IS_PRIVATE, value = track.isPrivate)
                put(key = PROGRESS_CHAPTER, value = progressOf(track))
                put(key = RATING, value = ratingOf(track))
                put(key = START_DATE, value = formatDateOrNull(track.startedReadingDate))
                put(key = FINISH_DATE, value = formatDateOrNull(track.finishedReadingDate))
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

    /** Deletes [track] from the user's library. */
    suspend fun deleteLibManga(track: Track) {
        val request =
            Request
                .Builder()
                .url(libraryUrl(track.mediaId))
                .delete()
                .build()

        authClient.awaitSuccess(SYNC_ID, request).close()
    }

    /**
     * The user's library entry for [track] with the series title, or null when the series isn't in the
     * library (or on MangaBaka). An entry whose status J2K doesn't know is [TrackerException.InvalidResponse].
     */
    suspend fun findLibManga(track: Track): Track? {
        val entry =
            notFoundAsNull {
                authClient.fetch<MangaBakaResponse<MangaBakaListEntry>>(getRequest(libraryUrl(track.mediaId))).data
            }

        val series = entry?.let { getSeries(track.mediaId) }

        if (entry == null || series == null) return null

        val status = statusFromApi(entry.state) ?: throw TrackerException.InvalidResponse(SYNC_ID)

        return Track(
            syncId = SYNC_ID,
            mediaId = track.mediaId,
            title = series.chooseBestTitle(),
            status = status,
            score = entry.rating?.toFloat() ?: 0f,
            startedReadingDate = parseMangaBakaDate(date = entry.startDate, zone = zone),
            finishedReadingDate = parseMangaBakaDate(date = entry.finishDate, zone = zone),
            lastChapterRead = entry.progressChapter?.toFloat() ?: 0f,
            isPrivate = entry.isPrivate,
        )
    }

    private suspend fun getSeries(id: Long): MangaBakaItem? =
        notFoundAsNull {
            authClient.fetch<MangaBakaResponse<MangaBakaItem>>(getRequest(apiUrl(SERIES, id.toString()))).data
        }

    private fun decodeItem(element: JsonElement): MangaBakaItem? =
        try {
            TrackJson.decodeFromJsonElement(MangaBakaItem.serializer(), element)
        } catch (_: IllegalArgumentException) {
            // A series that can't be read is left out instead of failing the whole list, as in J2K.
            null
        }

    // MangaBaka gives the next page as an address; only one on its own API is followed.
    private fun sameApiUrl(next: String): HttpUrl? =
        baseApiUrl.resolve(next)?.takeIf {
            it.scheme == baseApiUrl.scheme && it.host == baseApiUrl.host && it.port == baseApiUrl.port
        }

    private fun refreshTokenRequest(refreshToken: String): Request {
        val body =
            FormBody
                .Builder()
                .add(name = GRANT_TYPE_PARAM, value = "refresh_token")
                .add(name = CLIENT_ID_PARAM, value = CLIENT_ID)
                .add(name = "refresh_token", value = refreshToken)
                .add(name = REDIRECT_URI_PARAM, value = REDIRECT_URI)
                .build()

        // The interceptor sends this past the User-Agent interceptor, so it carries its own.
        return Request
            .Builder()
            .url(tokenUrl)
            .header(name = USER_AGENT, value = userAgent)
            .post(body)
            .build()
    }

    private fun toTrackSearch(item: MangaBakaItem): TrackSearch {
        val track =
            Track(
                syncId = SYNC_ID,
                mediaId = item.id,
                title = item.chooseBestTitle(),
                score =
                    item.rating
                        ?.toBigDecimal()
                        ?.setScale(SEARCH_SCORE_DECIMALS, RoundingMode.HALF_UP)
                        ?.toFloat()
                        ?: NO_SEARCH_SCORE,
                trackingUrl = "$BASE_URL/${item.id}",
            )

        return TrackSearch(
            track = track,
            coverUrl = (item.cover.x250?.x1 ?: item.cover.bestUrl()).orEmpty(),
            summary = item.description?.trim().orEmpty(),
            publishingStatus = item.status,
            publishingType = item.type.replaceFirstChar { it.titlecase(Locale.ROOT) },
            startDate = item.published.startDate.orEmpty(),
        )
    }

    @Suppress("MissingUseCall") // An interceptor hands the response on; its caller closes it.
    private fun addUserAgent(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain
                .request()
                .newBuilder()
                .header(name = USER_AGENT, value = userAgent)
                .build(),
        )

    private suspend inline fun <reified T> OkHttpClient.fetch(request: Request): T =
        awaitSuccess(SYNC_ID, request).use { it.parseAs<T>(SYNC_ID) }

    private fun progressOf(track: Track): Float? = track.lastChapterRead.takeIf { it > 0f }

    private fun ratingOf(track: Track): Int? =
        if (track.score >
            0
        ) {
            track.score.toInt().coerceIn(minimumValue = MIN_RATING, maximumValue = MAX_RATING)
        } else {
            null
        }

    private fun formatDateOrNull(epochMillis: Long): String? =
        if (epochMillis > 0) formatMangaBakaDate(epochMillis = epochMillis, zone = zone) else null

    private fun libraryUrl(mediaId: Long): HttpUrl = apiUrl("my", "library", mediaId.toString())

    private fun apiUrl(vararg segments: String): HttpUrl = apiUrlBuilder(*segments).build()

    private fun apiUrlBuilder(vararg segments: String): HttpUrl.Builder =
        baseApiUrl
            .newBuilder()
            .addPathSegment(API_VERSION)
            .apply { segments.forEach(::addPathSegment) }

    private fun getRequest(url: HttpUrl): Request = Request.Builder().url(url).build()

    companion object {
        /** J2K's registered client. A public PKCE client: MangaBaka gives it no secret. */
        const val CLIENT_ID = "ppVWLKHpvCXGgHnuCMBPqnbGTrVRmpqh"

        const val BASE_URL = "https://mangabaka.org"

        const val REDIRECT_URI = "tachiyomij2k://mangabaka-auth"

        const val SCOPES = "library.read library.write offline_access openid"

        private const val SYNC_ID = TrackerIds.MANGABAKA

        private const val API_VERSION = "v1"

        private const val SERIES = "series"
        private const val DATA = "data"

        // J2K's number of similar series.
        private const val SIMILAR_LIMIT = 24

        private const val MAX_RELATIONS = 12

        // `series` is the main series of a spin-off, as J2K names it.
        private val RELATION_KINDS =
            setOf("sequel", "prequel", "parent", "side_story", "spin_off", "adaptation", "series")

        // The API refuses a larger page size with a 400 error.
        private const val IMAGES_PAGE_SIZE = 50
        private const val MAX_IMAGE_PAGES = 6

        private const val USER_AGENT = "User-Agent"

        private const val PKCE_METHOD = "S256"
        private const val CLIENT_ID_PARAM = "client_id"
        private const val CODE_CHALLENGE_METHOD_PARAM = "code_challenge_method"
        private const val GRANT_TYPE_PARAM = "grant_type"
        private const val REDIRECT_URI_PARAM = "redirect_uri"
        private const val SCOPE_PARAM = "scope"

        private const val STATE = "state"
        private const val IS_PRIVATE = "is_private"
        private const val PROGRESS_CHAPTER = "progress_chapter"
        private const val RATING = "rating"
        private const val START_DATE = "start_date"
        private const val FINISH_DATE = "finish_date"

        private const val HTTP_NOT_FOUND = 404

        private const val MIN_RATING = 0
        private const val MAX_RATING = 100

        private const val SEARCH_SCORE_DECIMALS = 2
        private const val NO_SEARCH_SCORE = -1f

        // J2K reads a 404 as a missing entry or series.
        private inline fun <T> notFoundAsNull(block: () -> T): T? =
            try {
                block()
            } catch (e: TrackerException.Http) {
                if (e.code == HTTP_NOT_FOUND) null else throw e
            }
    }
}
