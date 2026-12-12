package eu.kanade.tachiyomi.ui.reader.viewer

import android.graphics.Bitmap
import android.os.SystemClock
import ca.mpreg.imagedecoder.ImageDecoder
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.ui.reader.model.DownloadStream
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.FilterInputStream
import kotlin.coroutines.coroutineContext

// 8SIX -->

/**
 * Shows a page while it downloads (Mihon backport, adapted from its GPU viewer's streaming decode): the image
 * decoder is fed the bytes as they arrive and each partly decoded picture goes to [onPreview], on the main
 * thread, until the whole page is in. The finished page is then decoded as usual, so this only ever fills the
 * wait. Big, animated and HDR pages aren't previewed.
 */
class ProgressivePagePreview(
    private val scope: CoroutineScope,
    private val onPreview: (Bitmap) -> Unit,
) {
    private var job: Job? = null
    private var started: DownloadStream? = null

    /** Asks the loader to keep [page]'s bytes as they arrive, if its download hasn't started yet. */
    fun prepare(page: ReaderPage) {
        synchronized(page) {
            if (page.downloadStream == null && page.status.let { it == QUEUE || it == ERROR || it == LOAD_PAGE }) {
                page.downloadStream = DownloadStream()
            }
        }
    }

    /** Starts showing [page] while it downloads; call once it's downloading. */
    fun start(page: ReaderPage) {
        val live = page.downloadStream ?: return
        if (started === live) return
        stop()
        started = live
        job = scope.launch { decode(live) }
    }

    fun stop() {
        job?.cancel()
        job = null
        started = null
    }

    private suspend fun decode(live: DownloadStream) =
        withContext(dispatcher) {
            val self = coroutineContext.job
            try {
                live.reader().use { reader ->
                    // available() 0 stops the decoder's first read after the header
                    val headerOnly =
                        object : FilterInputStream(reader) {
                            override fun available() = 0
                        }
                    ImageDecoder.open(headerOnly, false).use { decoder ->
                        val width = decoder.width
                        val height = decoder.height
                        if (width <= 0 || height <= 0 || width.toLong() * height > MAX_PIXELS || decoder.isHdr) {
                            return@withContext
                        }
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val chunk = ByteArray(1 shl 16)
                        var complete = false
                        var shownAt = 0L

                        // False once every byte has been given to the decoder
                        fun feed(): Boolean {
                            if (complete) return false
                            while (reader.available() == 0 && !reader.ended) {
                                if (!self.isActive) return false
                                reader.await(1, WAIT_MS)
                            }
                            while (reader.available() > 0) decoder.pushData(chunk, 0, reader.read(chunk))
                            if (reader.ended) {
                                decoder.markComplete()
                                complete = true
                            }
                            return true
                        }

                        while (true) {
                            coroutineContext.ensureActive()
                            val frame =
                                try {
                                    decoder.decodeNext()
                                } catch (e: ImageDecoder.NeedMoreDataException) {
                                    if (!feed()) return@withContext
                                    continue
                                }
                            // A whole picture: the usual decode of the finished file takes over
                            val partial = frame.partial
                            frame.use {
                                if (!partial || !it.changed) return@use
                                val now = SystemClock.uptimeMillis()
                                if (now - shownAt < SHOW_EVERY_MS) return@use
                                val pixels = it.image
                                if (it.width != width || it.height != height || pixels.capacity() < width * height * 4) {
                                    return@withContext
                                }
                                pixels.rewind()
                                bitmap.copyPixelsFromBuffer(pixels)
                                shownAt = now
                                withContext(Dispatchers.Main) { onPreview(bitmap) }
                            }
                            if (!partial) return@withContext
                            feed()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.d("Progressive preview gave up: ${e.message}")
            } catch (e: OutOfMemoryError) {
                Timber.w("Progressive preview ran out of memory")
            }
        }

    private companion object {
        val QUEUE = Page.State.QUEUE
        val ERROR = Page.State.ERROR
        val LOAD_PAGE = Page.State.LOAD_PAGE

        // A few pages at a time: each decode is paced by its download, not the CPU
        @OptIn(ExperimentalCoroutinesApi::class)
        val dispatcher = Dispatchers.IO.limitedParallelism(3)

        // About 48 MB of pixels; bigger pages wait for the whole file rather than hold a second full-size copy
        const val MAX_PIXELS = 12_000_000L
        const val WAIT_MS = 100L
        const val SHOW_EVERY_MS = 150L
    }
}
// 8SIX <--
