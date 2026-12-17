package eu.kanade.tachiyomi.core.track.kavita

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.await
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * The Kavita API of the servers the Kavita sources point at, as J2K's `KavitaApi`. Every call but the token one goes
 * through [interceptor], which adds the JWT of the server the request goes to.
 */
internal class KavitaApi(
    client: OkHttpClient,
    interceptor: KavitaInterceptor,
) {
    private val authClient = client.newBuilder().addInterceptor(interceptor).build()

    /**
     * Trades [apiKey] for a JWT at the server [apiUrl], on [chain] so that the request that needs it can cancel it.
     * Null when the server can't give one: refused, unreachable, timed out or a body that can't be read. The key and
     * the token stay out of every message.
     */
    fun getNewToken(
        chain: Interceptor.Chain,
        apiUrl: String,
        apiKey: String,
    ): String? {
        val url =
            "$apiUrl/Plugin/authenticate".toHttpUrlOrNull()?.run {
                newBuilder()
                    .addQueryParameter(name = "apiKey", value = apiKey)
                    .addQueryParameter(name = "pluginName", value = PLUGIN_NAME)
                    .build()
            } ?: return null
        val request =
            Request
                .Builder()
                .url(url)
                .post(EMPTY_JSON.toRequestBody(JsonMediaType))
                .build()

        return try {
            chain.proceed(request).use { response ->
                if (response.code == HTTP_OK) response.parseAs<AuthenticationDto>(SYNC_ID).token else null
            }
        } catch (e: IOException) {
            // A cancelled call must stop here, so the instances it didn't reach aren't remembered as failed.
            if (chain.call().isCanceled()) {
                throw e
            }

            null
        }
    }

    /**
     * The series at [url] with the user's progress: its title, a status from the pages read, the chapters it has
     * and the last chapter read.
     */
    suspend fun getTrackSearch(url: String): TrackSearch {
        val seriesUrl = url.toHttpUrlOrNull() ?: throw TrackerException.NotFound(SYNC_ID)

        // A URL without a series id names nothing to read, so nothing is requested.
        seriesId(url)
        val series = authClient.awaitSuccess(syncId = SYNC_ID, request = get(seriesUrl)).parseAs<SeriesDto>(SYNC_ID)
        val totalChapters = getTotalChapters(url)
        val status =
            when (series.pagesRead) {
                series.pages -> Kavita.COMPLETED
                0 -> Kavita.UNREAD
                else -> Kavita.READING
            }

        val track =
            Track(
                syncId = SYNC_ID,
                title = series.name,
                lastChapterRead = getLatestChapterRead(url),
                totalChapters = totalChapters,
                status = status,
                trackingUrl = url,
            )

        // J2K showed the text "null" as cover when the series had none.
        return TrackSearch(track = track, coverUrl = series.thumbnailUrl.orEmpty(), summary = "")
    }

    /** Marks the chapters of the series of [track] read up to its last chapter read, then reads the series back. */
    suspend fun updateProgress(track: Track): TrackSearch {
        val url =
            apiUrl(track.trackingUrl)
                .newBuilder()
                .addPathSegments("Tachiyomi/mark-chapter-until-as-read")
                .addQueryParameter(name = SERIES_ID_PARAM, value = seriesId(track.trackingUrl).toString())
                .addQueryParameter(name = "chapterNumber", value = track.lastChapterRead.toString())
                .build()
        val request =
            Request
                .Builder()
                .url(url)
                .post(EMPTY_JSON.toRequestBody(JsonMediaType))
                .build()

        authClient.awaitSuccess(syncId = SYNC_ID, request = request).close()

        return getTrackSearch(track.trackingUrl)
    }

    // The chapters of the series at [url]. Volumes are ignored, but a volume whose chapters have no number (one file,
    // or specials) counts as one chapter.
    private suspend fun getTotalChapters(url: String): Int {
        val requestUrl =
            apiUrl(url)
                .newBuilder()
                .addPathSegments("Series/volumes")
                .addQueryParameter(name = SERIES_ID_PARAM, value = seriesId(url).toString())
                .build()
        val volumes =
            authClient.awaitSuccess(syncId = SYNC_ID, request = get(requestUrl)).parseAs<List<VolumeDto>>(SYNC_ID)
        var volumeNumber = 0
        var maxChapterNumber = 0

        for (volume in volumes) {
            // Specials have no number, and a volume can be empty.
            val highest = volume.chapters.maxOfOrNull { it.number.toChapterNumber() } ?: 0f

            if (highest == 0f) {
                volumeNumber++
            } else if (maxChapterNumber < highest) {
                maxChapterNumber = highest.toInt()
            }
        }

        return maxOf(a = maxChapterNumber, b = volumeNumber)
    }

    // The last chapter read of the series at [url]; 0 when none is (Kavita answers 204) or the server has none.
    @Suppress("MissingUseCall") // `use` closes the response; parseAs closes it once more, which does nothing.
    private suspend fun getLatestChapterRead(url: String): Float {
        val requestUrl =
            apiUrl(url)
                .newBuilder()
                .addPathSegments("Tachiyomi/latest-chapter")
                .addQueryParameter(name = SERIES_ID_PARAM, value = seriesId(url).toString())
                .build()

        return authClient.newCall(get(requestUrl)).await().use { response ->
            when (response.code) {
                HTTP_OK -> response.parseAs<ChapterDto>(SYNC_ID).number.toChapterNumber()

                HTTP_UNAUTHORIZED -> throw TrackerException.Unauthorized(SYNC_ID)

                // J2K read any other answer, 204 included, as nothing read.
                else -> 0f
            }
        }
    }

    private fun get(url: HttpUrl): Request =
        Request
            .Builder()
            .url(url)
            .get()
            .build()

    private fun apiUrl(url: String): HttpUrl =
        getApiFromUrl(url).toHttpUrlOrNull() ?: throw TrackerException.NotFound(SYNC_ID)

    // The series id is the last segment of the series URL.
    private fun seriesId(url: String): Int =
        url.substringAfterLast("/").toIntOrNull() ?: throw TrackerException.NotFound(SYNC_ID)

    private fun String?.toChapterNumber(): Float =
        this?.run { replace(oldValue = ",", newValue = ".").toFloatOrNull() } ?: 0f

    companion object {
        private const val SYNC_ID = TrackerIds.KAVITA
        private const val PLUGIN_NAME = "Tachiyomi-Kavita"
        private const val SERIES_ID_PARAM = "seriesId"
        private const val EMPTY_JSON = "{}"
        private const val HTTP_OK = 200
        private const val HTTP_UNAUTHORIZED = 401

        /** The API address of the server of [url], such as `https://host/api` for `https://host/api/Series/12`. */
        fun getApiFromUrl(url: String): String = url.split("/api/").first() + "/api"
    }
}
