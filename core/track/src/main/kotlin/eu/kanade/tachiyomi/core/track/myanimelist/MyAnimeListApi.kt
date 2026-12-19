package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.parseAs
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

@Suppress("TooManyFunctions") // One function per call of J2K's MyAnimeListApi, plus the URL builders they share.
internal class MyAnimeListApi(
    private val client: OkHttpClient,
    credentials: TrackCredentials,
    private val baseApiUrl: HttpUrl = BASE_API_URL.toHttpUrl(),
    private val baseOAuthUrl: HttpUrl = BASE_OAUTH_URL.toHttpUrl(),
) {
    private val tokenUrl = baseOAuthUrl.newBuilder().addPathSegment("token").build()

    private val interceptor = MyAnimeListInterceptor(credentials = credentials, tokenUrl = tokenUrl)

    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    /** MyAnimeList only takes the plain PKCE method, so the challenge is the verifier itself, as in J2K. */
    fun authUrl(request: OAuthRequest): String =
        baseOAuthUrl
            .newBuilder()
            .addPathSegment("authorize")
            .addQueryParameter(name = "client_id", value = CLIENT_ID)
            .addQueryParameter(name = "code_challenge", value = request.codeVerifier)
            .addQueryParameter(name = "response_type", value = "code")
            .addQueryParameter(name = "state", value = request.state)
            .build()
            .toString()

    fun setAuth(oauth: MyAnimeListOAuth?) {
        interceptor.setAuth(oauth)
    }

    suspend fun getAccessToken(
        authCode: String,
        codeVerifier: String,
    ): MyAnimeListOAuth {
        val body =
            FormBody
                .Builder()
                .add(name = "client_id", value = CLIENT_ID)
                .add(name = "code", value = authCode)
                .add(name = "code_verifier", value = codeVerifier)
                .add(name = "grant_type", value = "authorization_code")
                .build()
        val request =
            Request
                .Builder()
                .url(tokenUrl)
                .post(body)
                .build()

        return client.awaitSuccess(SYNC_ID, request).parseAs(SYNC_ID)
    }

    suspend fun getCurrentUser(): String {
        val url =
            baseApiUrl
                .newBuilder()
                .addPathSegment("users")
                .addPathSegment("@me")
                .build()
        val user = authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<MyAnimeListUser>(SYNC_ID)

        return user.name
    }

    /** Manga, or with [novel] light novels and novels, which MyAnimeList lists among manga. */
    suspend fun search(
        query: String,
        novel: Boolean = false,
    ): List<TrackSearch> {
        val url =
            mangaUrl()
                // MyAnimeList answers 400 to a query over 64 characters.
                .addQueryParameter(name = "q", value = query.take(MAX_QUERY_LENGTH))
                .addQueryParameter(name = "nsfw", value = "true")
                .build()
        val page = authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<MyAnimeListPage>(SYNC_ID)

        return getAllMangaDetails(page.data.map { it.node.id })
            .filter { isWantedType(mediaType = it.publishingType, novel = novel) }
    }

    suspend fun getMangaDetails(id: Long): TrackSearch {
        val url =
            mangaUrl()
                .addPathSegment(id.toString())
                .addQueryParameter(name = FIELDS, value = DETAILS_FIELDS)
                .build()
        val manga = authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<MyAnimeListManga>(SYNC_ID)
        val track =
            Track(
                syncId = SYNC_ID,
                mediaId = manga.id,
                title = manga.title,
                totalChapters = manga.numChapters,
                trackingUrl = "${MyAnimeList.BASE_URL}/manga/${manga.id}",
            )

        return TrackSearch(
            track = track,
            coverUrl = manga.mainPicture?.large.orEmpty(),
            summary = manga.synopsis,
            publishingStatus = manga.status.replace(oldChar = '_', newChar = ' '),
            publishingType = manga.mediaType.replace(oldChar = '_', newChar = ' '),
            startDate = manga.startDate,
        )
    }

    /**
     * The manga MyAnimeList's users recommend for [id], for `TrackRecommendations.myAnimeList`. Works logged out,
     * with the app's client id.
     */
    suspend fun getRecommendationsJson(id: Long): JsonObject = getMangaJson(id = id, fields = "recommendations")

    /** The details of manga [id] for [MyAnimeListMetadata]. Works logged out, with the app's client id. */
    suspend fun getMangaMetadataJson(id: Long): JsonObject = getMangaJson(id = id, fields = MyAnimeListMetadata.FIELDS)

    /** Sends [track]'s list entry and returns it as MyAnimeList saved it. */
    suspend fun updateItem(track: Track): Track {
        val body =
            FormBody
                .Builder()
                .add(name = "status", value = track.toMyAnimeListStatus() ?: "reading")
                .add(name = "is_rereading", value = (track.status == MyAnimeList.REREADING).toString())
                .add(name = "score", value = track.score.toString())
                .add(name = "num_chapters_read", value = track.lastChapterRead.toInt().toString())
                .add(name = "start_date", value = toMyAnimeListDate(track.startedReadingDate))
                .add(name = "finish_date", value = toMyAnimeListDate(track.finishedReadingDate))
                .build()
        val request =
            Request
                .Builder()
                .url(listStatusUrl(track.mediaId))
                .put(body)
                .build()
        val status = authClient.awaitSuccess(SYNC_ID, request).parseAs<MyAnimeListListStatus>(SYNC_ID)

        return track.withListStatus(status)
    }

    /** [track] with MyAnimeList's chapter count, and with the user's list entry when there is one. */
    suspend fun findListItem(track: Track): ListItem {
        val url =
            mangaUrl()
                .addPathSegment(track.mediaId.toString())
                .addQueryParameter(name = FIELDS, value = "num_chapters,my_list_status{start_date,finish_date}")
                .build()
        val manga = authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs<MyAnimeListManga>(SYNC_ID)
        val counted = track.copy(totalChapters = manga.numChapters)
        val listStatus = manga.myListStatus

        return if (listStatus != null) {
            ListItem(track = counted.withListStatus(listStatus), isListed = true)
        } else {
            ListItem(track = counted, isListed = false)
        }
    }

    /** The entries of the user's list whose title contains [query], from every page of the list. */
    suspend fun findListItems(query: String): List<TrackSearch> {
        val matches = mutableListOf<TrackSearch>()
        var offset = 0

        do {
            val page = getListPage(offset)
            val ids = page.data.filter { it.node.title.contains(query, ignoreCase = true) }.map { it.node.id }

            matches += getAllMangaDetails(ids)
            offset += LIST_PAGINATION_AMOUNT
        } while (!page.paging.next.isNullOrBlank())

        return matches
    }

    /** Whether MyAnimeList deleted [track] from the list; false on any failure, as in J2K. */
    suspend fun remove(track: Track): Boolean {
        val request =
            Request
                .Builder()
                .url(listStatusUrl(track.mediaId))
                .delete()
                .build()

        return try {
            authClient.awaitSuccess(SYNC_ID, request).close()
            true
        } catch (_: IOException) {
            false
        }
    }

    private suspend fun getMangaJson(
        id: Long,
        fields: String,
    ): JsonObject {
        val url =
            mangaUrl()
                .addPathSegment(id.toString())
                .addQueryParameter(name = FIELDS, value = fields)
                .build()

        return authClient.awaitSuccess(SYNC_ID, getRequest(url)).parseAs(SYNC_ID)
    }

    private suspend fun getAllMangaDetails(ids: List<Long>): List<TrackSearch> =
        coroutineScope {
            ids.map { id -> async { getMangaDetails(id) } }.awaitAll()
        }

    private suspend fun getListPage(offset: Int): MyAnimeListPage {
        val builder =
            baseApiUrl
                .newBuilder()
                .addPathSegment("users")
                .addPathSegment("@me")
                .addPathSegment("mangalist")
                .addQueryParameter(name = FIELDS, value = "list_status{start_date,finish_date}")
                .addQueryParameter(name = "limit", value = LIST_PAGINATION_AMOUNT.toString())

        if (offset > 0) {
            builder.addQueryParameter(name = "offset", value = offset.toString())
        }

        return authClient.awaitSuccess(SYNC_ID, getRequest(builder.build())).parseAs(SYNC_ID)
    }

    private fun mangaUrl(): HttpUrl.Builder = baseApiUrl.newBuilder().addPathSegment("manga")

    private fun listStatusUrl(id: Long): HttpUrl =
        mangaUrl()
            .addPathSegment(id.toString())
            .addPathSegment("my_list_status")
            .build()

    private fun getRequest(url: HttpUrl): Request = Request.Builder().url(url).build()

    /** The result of [findListItem]: [isListed] tells whether [track] carries the user's list entry. */
    data class ListItem(
        val track: Track,
        val isListed: Boolean,
    )

    companion object {
        /** J2K's registered client. A public client: MyAnimeList gives it no secret. */
        const val CLIENT_ID = "8d3821c90edb495432a5ecb61de59200"

        const val BASE_API_URL = "https://api.myanimelist.net/v2"

        const val BASE_OAUTH_URL = "https://myanimelist.net/v1/oauth2"

        private const val SYNC_ID = TrackerIds.MYANIMELIST

        private const val MAX_QUERY_LENGTH = 64

        private const val LIST_PAGINATION_AMOUNT = 250

        private const val FIELDS = "fields"

        private const val DETAILS_FIELDS = "id,title,synopsis,num_chapters,main_picture,status,media_type,start_date"

        /** Whether a result of [mediaType] belongs to a [novel] search or a manga one. */
        fun isWantedType(
            mediaType: String,
            novel: Boolean,
        ): Boolean = mediaType.contains("novel") == novel
    }
}
