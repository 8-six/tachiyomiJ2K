package eu.kanade.tachiyomi.core.track.suwayomi

import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.awaitSuccess
import eu.kanade.tachiyomi.core.track.parseAs
import okhttp3.Credentials
import okhttp3.FormBody
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest

/**
 * The REST API of a Suwayomi (Tachidesk) server, as J2K's `TachideskApi`. The server address and the
 * Basic login are the Tachidesk source's own settings, read on every call so that a change applies at once.
 */
internal class TachideskApi(
    private val client: OkHttpClient,
    private val sourceSettings: EnhancedSourceSettings,
) {
    /**
     * The entry of [trackUrl]: a manga id on the configured server, or the full API URL of a manga.
     * A missing or unusable server address is [TrackerException.NotConfigured]; a [trackUrl] that is
     * not a URL is [TrackerException.NotFound].
     */
    suspend fun getTrackSearch(trackUrl: String): TrackSearch {
        // J2K tells a manga id from an API URL by whether it parses as a number.
        val url = trackUrl.toLongOrNull()?.let(::serverMangaUrl) ?: trackUrl

        val manga = client.awaitSuccess(SYNC_ID, get(httpUrl("$url/full"))).parseAs<MangaDataClass>(SYNC_ID)

        return TrackSearch(
            track =
                Track(
                    syncId = SYNC_ID,
                    title = manga.title,
                    trackingUrl = url,
                    totalChapters = manga.chapterCount.toInt(),
                    lastChapterRead = manga.lastChapterRead?.chapterNumber ?: 0f,
                    status =
                        when (manga.unreadCount) {
                            manga.chapterCount -> Suwayomi.UNREAD
                            0L -> Suwayomi.COMPLETED
                            else -> Suwayomi.READING
                        },
                ),
            coverUrl = "$url/thumbnail",
            summary = manga.description.orEmpty(),
            publishingStatus = manga.status,
        )
    }

    /**
     * Marks the chapter numbered as the last read chapter of [track], and every chapter before it, as
     * read, then reads the entry back. No such chapter is [TrackerException.NotFound]: J2K crashed there.
     */
    suspend fun updateProgress(track: Track): Track {
        val url = track.trackingUrl
        val chapters =
            client
                .awaitSuccess(SYNC_ID, get(httpUrl("$url/chapters")))
                .parseAs<List<ChapterDataClass>>(SYNC_ID)
        val lastChapterIndex =
            chapters.firstOrNull { it.chapterNumber == track.lastChapterRead }?.index
                ?: throw TrackerException.NotFound(SYNC_ID)
        val body =
            FormBody
                .Builder(Charsets.UTF_8)
                .add(name = "markPrevRead", value = "true")
                .add(name = "read", value = "true")
                .build()
        val request =
            Request
                .Builder()
                .url(httpUrl("$url/chapter/$lastChapterIndex"))
                .headers(headers())
                .put(body)
                .build()

        client.awaitSuccess(SYNC_ID, request).close()

        return getTrackSearch(url).track
    }

    private fun get(url: HttpUrl): Request =
        Request
            .Builder()
            .url(url)
            .headers(headers())
            .build()

    private fun headers(): Headers {
        val login = setting(LOGIN_TITLE)
        val password = setting(PASSWORD_TITLE)

        val headers = Headers.Builder()

        if (password.isNotEmpty() && login.isNotEmpty()) {
            headers.add(name = "Authorization", value = Credentials.basic(username = login, password = password))
        }

        return headers.build()
    }

    private fun setting(key: String): String =
        sourceSettings.string(sourceId = TACHIDESK_SOURCE_ID, key = key).orEmpty()

    // J2K let OkHttp throw IllegalArgumentException on such a URL; this keeps the TrackService contract.
    private fun httpUrl(url: String): HttpUrl = url.toHttpUrlOrNull() ?: throw TrackerException.NotFound(SYNC_ID)

    private fun serverMangaUrl(mangaId: Long): String {
        val url = "${setting(ADDRESS_TITLE)}/api/v1/manga/$mangaId"

        // Also when the address is empty, as it is until the user sets up the Tachidesk source.
        if (url.toHttpUrlOrNull() == null) throw TrackerException.NotConfigured(SYNC_ID)

        return url
    }

    companion object {
        private const val SYNC_ID = TrackerIds.SUWAYOMI

        // J2K's keys of the Tachidesk extension's preferences.
        const val ADDRESS_TITLE = "Server URL Address"
        const val LOGIN_TITLE = "Login (Basic Auth)"
        const val PASSWORD_TITLE = "Password (Basic Auth)"

        // The string a source id is made from: the extension's lowercase name, language and version id.
        private const val TACHIDESK_SOURCE_NAME = "tachidesk/en/1"

        private const val ID_BYTES = Long.SIZE_BYTES
        private const val BYTE_MASK = 0xffL

        /** The id of the Tachidesk source, whose settings hold the server address and login. */
        val TACHIDESK_SOURCE_ID: Long = sourceId(TACHIDESK_SOURCE_NAME)

        /** A source's id as the extensions compute it: the first 8 bytes of the MD5 of [key], made positive. */
        fun sourceId(key: String): Long {
            val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray())

            return bytes
                .take(ID_BYTES)
                .fold(0L) { id, byte -> id shl Byte.SIZE_BITS or (byte.toLong() and BYTE_MASK) } and Long.MAX_VALUE
        }
    }
}
