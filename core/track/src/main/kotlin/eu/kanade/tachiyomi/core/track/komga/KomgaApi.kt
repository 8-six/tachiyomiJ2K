package eu.kanade.tachiyomi.core.track.komga

import eu.kanade.tachiyomi.core.track.JsonMediaType
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.komga.dto.ReadListDto
import eu.kanade.tachiyomi.core.track.komga.dto.ReadProgressDto
import eu.kanade.tachiyomi.core.track.komga.dto.ReadProgressUpdateDto
import eu.kanade.tachiyomi.core.track.komga.dto.ReadProgressUpdateV2Dto
import eu.kanade.tachiyomi.core.track.komga.dto.ReadProgressV2Dto
import eu.kanade.tachiyomi.core.track.komga.dto.SeriesDto
import eu.kanade.tachiyomi.core.track.komga.dto.toV2
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/** The path that marks a Komga read list URL, as J2K names it. */
const val READLIST_API = "/api/v1/readlists"

private const val SYNC_ID = TrackerIds.KOMGA

private const val SERIES_V1 = "/api/v1/series/"

private const val SERIES_V2 = "/api/v2/series/"

private const val READ_PROGRESS = "/read-progress/tachiyomi"

// J2K's GET helper lets a cached answer up to ten minutes old serve the request.
private const val CACHE_MAX_AGE_MINUTES = 10

private val defaultCacheControl: CacheControl =
    CacheControl
        .Builder()
        .maxAge(CACHE_MAX_AGE_MINUTES, TimeUnit.MINUTES)
        .build()

/**
 * Komga's REST API, reached at the absolute URLs the Komga source gives its works: a series
 * (`/api/v1/series/{id}`) or a read list (`/api/v1/readlists/{id}`). The progress of a series goes
 * through the v2 endpoint by book sort number, that of a read list through v1 by book index, as in J2K.
 */
class KomgaApi(
    private val client: OkHttpClient,
) {
    /** The series or read list at [url] with the user's progress; a bad [url] is an [IllegalArgumentException]. */
    suspend fun getTrackSearch(url: String): TrackSearch {
        val search =
            if (url.contains(READLIST_API)) {
                client.fetch<ReadListDto>(get(url)).toTrackSearch()
            } else {
                client.fetch<SeriesDto>(get(url)).toTrackSearch()
            }

        val progress =
            if (url.contains(SERIES_V1)) {
                client.fetch<ReadProgressV2Dto>(get(progressUrl(url)))
            } else {
                client.fetch<ReadProgressDto>(get(progressUrl(url))).toV2()
            }

        return search.copy(
            coverUrl = "$url/thumbnail",
            track =
                search.track.copy(
                    trackingUrl = url,
                    totalChapters = progress.maxNumberSort.toInt(),
                    status = progress.toStatus(),
                    lastChapterRead = progress.lastReadContinuousNumberSort,
                ),
        )
    }

    /**
     * Sends [track]'s last chapter read as its progress, then reads the entry back: the returned track
     * is Komga's, with [track]'s own id and work id, as J2K returns it.
     */
    suspend fun updateProgress(track: Track): Track {
        val payload =
            if (track.trackingUrl.contains(SERIES_V1)) {
                TrackJson.encodeToString(ReadProgressUpdateV2Dto(lastBookNumberSortRead = track.lastChapterRead))
            } else {
                TrackJson.encodeToString(ReadProgressUpdateDto(lastBookRead = track.lastChapterRead.toInt()))
            }

        val request =
            Request
                .Builder()
                .url(progressUrl(track.trackingUrl))
                .put(payload.toRequestBody(JsonMediaType))
                .build()

        // The body isn't needed, so the response is closed at once.
        client.awaitSuccess(syncId = SYNC_ID, request = request).use { }

        return getTrackSearch(track.trackingUrl).track.copy(id = track.id, workId = track.workId)
    }

    private fun get(url: String): Request =
        Request
            .Builder()
            .url(url)
            .cacheControl(defaultCacheControl)
            .build()

    private fun SeriesDto.toTrackSearch(): TrackSearch =
        TrackSearch(
            track = Track(syncId = SYNC_ID, title = metadata.title),
            summary = metadata.summary,
            publishingStatus = metadata.status,
        )

    private fun ReadListDto.toTrackSearch(): TrackSearch = TrackSearch(track = Track(syncId = SYNC_ID, title = name))

    private fun ReadProgressV2Dto.toStatus(): Int =
        when (booksCount) {
            booksUnreadCount -> Komga.UNREAD
            booksReadCount -> Komga.COMPLETED
            else -> Komga.READING
        }

    // A series moves to the v2 endpoint; a read list keeps its v1 URL.
    private fun progressUrl(url: String): String =
        "${url.replace(oldValue = SERIES_V1, newValue = SERIES_V2)}$READ_PROGRESS"
}

// parseAs reads the body and closes the response.
@Suppress("MissingUseCall")
private suspend inline fun <reified T> OkHttpClient.fetch(request: Request): T =
    awaitSuccess(syncId = SYNC_ID, request = request).parseAs<T>(SYNC_ID)
