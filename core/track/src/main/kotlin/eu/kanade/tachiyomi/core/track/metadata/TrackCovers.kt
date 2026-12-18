package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.track.awaitSuccess
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/** Picks and loads the covers trackers offer, with [client]. */
internal class TrackCovers(
    private val client: OkHttpClient,
) {
    /** [metadata] with the sharpest of its covers, see [CoverChooser]; sizes not given are read from the images. */
    suspend fun best(metadata: TrackWorkMetadata): TrackWorkMetadata {
        val best =
            CoverChooser.choose(metadata.coverCandidates()) { url ->
                ImageDimensions.measure(client = client, url = url, syncId = NO_TRACKER)
            }

        return best?.let { metadata.copy(coverUrl = it.url) } ?: metadata
    }

    /**
     * The cover at [url] as a new custom cover, or [CoverChange.Keep] with why when it can't be loaded or is larger
     * than a custom cover may be.
     */
    suspend fun load(url: String): Pair<CoverChange, String?> {
        val bytes =
            try {
                url.toHttpUrlOrNull()?.let { address -> download(Request.Builder().url(address).build()) }
            } catch (e: IOException) {
                return CoverChange.Keep to "$url: ${e.message ?: e.javaClass.simpleName}"
            }

        return when {
            bytes == null -> CoverChange.Keep to "$url: $INVALID_ADDRESS"
            bytes.size > WorkCustomCover.MAX_BYTES -> CoverChange.Keep to "$url: $TOO_LARGE"
            else -> CoverChange.Replace(bytes) to null
        }
    }

    // Reads one byte past the limit, so a cover that is too large is told apart without loading all of it.
    @Suppress("MissingUseCall") // The source belongs to the response, which `use` closes.
    private suspend fun download(request: Request): ByteArray =
        client.awaitSuccess(syncId = NO_TRACKER, request = request).use { response ->
            val source = response.body.source()
            val limit = WorkCustomCover.MAX_BYTES + 1L

            source.request(limit)
            source.buffer.readByteArray(byteCount = minOf(a = source.buffer.size, b = limit))
        }

    private companion object {
        // Covers aren't a tracker's call; failures name the address instead.
        const val NO_TRACKER = 0
        const val INVALID_ADDRESS = "not a cover address"
        const val TOO_LARGE = "cover too large"
    }
}
