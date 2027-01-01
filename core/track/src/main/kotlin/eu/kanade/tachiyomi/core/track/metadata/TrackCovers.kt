package eu.kanade.tachiyomi.core.track.metadata

import eu.kanade.tachiyomi.core.data.CoverChange
import eu.kanade.tachiyomi.core.data.WorkCustomCover
import eu.kanade.tachiyomi.core.track.awaitSuccess
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Picks and loads the covers trackers offer, with [client]. [shrink] makes a picture too large for a custom cover small
 * enough, or gives null when it can't.
 */
internal class TrackCovers(
    private val client: OkHttpClient,
    private val shrink: (ByteArray) -> ByteArray?,
) {
    /**
     * [metadata] with its covers from the best to the worst, see [CoverChooser], the first as the one to use; sizes not
     * given are read from the images.
     */
    suspend fun best(metadata: TrackWorkMetadata): TrackWorkMetadata {
        val ranked =
            CoverChooser.rank(metadata.coverCandidates()) { url ->
                ImageDimensions.measure(client = client, url = url, syncId = NO_TRACKER)
            }

        return ranked.firstOrNull()?.let { metadata.copy(coverUrl = it.url, covers = ranked) } ?: metadata
    }

    /**
     * The cover [metadata] asks for, or the next one it offers when that can't be had, and so on for a few of them.
     * [CoverChange.Keep] with why each failed when none could.
     */
    suspend fun loadBest(metadata: TrackWorkMetadata): Pair<CoverChange, List<String>> {
        val others =
            metadata.covers
                .asSequence()
                .filter { it.isFront }
                .map { it.url }

        val urls = sequenceOf(metadata.coverUrl).filterNotNull() + others
        val warnings = mutableListOf<String>()

        urls.distinct().take(MAX_TRIES).forEach { url ->
            val (cover, warning) = load(url)

            if (cover is CoverChange.Replace) return cover to warnings

            warnings += listOfNotNull(warning)
        }

        return CoverChange.Keep to warnings
    }

    /**
     * The cover at [url] as a new custom cover, smaller when it is larger than a custom cover may be, or
     * [CoverChange.Keep] with why when it can't be loaded.
     */
    suspend fun load(url: String): Pair<CoverChange, String?> {
        val bytes =
            try {
                url.toHttpUrlOrNull()?.let { address -> download(Request.Builder().url(address).build()) }
            } catch (e: IOException) {
                return CoverChange.Keep to "$url: ${e.message ?: e.javaClass.simpleName}"
            }

        val fitting = bytes?.let(::fit)

        return when {
            bytes == null -> CoverChange.Keep to "$url: $INVALID_ADDRESS"
            fitting == null -> CoverChange.Keep to "$url: $TOO_LARGE"
            else -> CoverChange.Replace(fitting) to null
        }
    }

    private fun fit(bytes: ByteArray): ByteArray? =
        when {
            bytes.size <= WorkCustomCover.MAX_BYTES -> bytes
            bytes.size > MAX_DOWNLOAD -> null
            else -> shrink(bytes)?.takeIf { it.size <= WorkCustomCover.MAX_BYTES }
        }

    // One byte past the limit arrives, so a cover that is too large is told apart without loading all of it.
    private suspend fun download(request: Request): ByteArray =
        client
            .awaitSuccess(syncId = NO_TRACKER, request = request, maxBytes = MAX_DOWNLOAD)
            .use { response -> response.body.bytes() }

    private companion object {
        // Covers aren't a tracker's call; failures name the address instead.
        const val NO_TRACKER = 0

        // The full size pictures some trackers keep are several times larger than a custom cover may be.
        const val MAX_DOWNLOAD = 24L * 1024 * 1024

        // Every one is a download the user waits for.
        const val MAX_TRIES = 4
        const val INVALID_ADDRESS = "not a cover address"
        const val TOO_LARGE = "cover too large"
    }
}
