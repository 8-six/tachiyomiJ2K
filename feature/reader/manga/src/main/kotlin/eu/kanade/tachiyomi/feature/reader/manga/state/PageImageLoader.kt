package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Keeps decoded pages only for the pages a viewer needs now, decodes one page at a time in priority order and warms
 * the bytes of the page after them. Dropped pages lose their last reference here, so their bitmaps can be collected
 * once the viewer stops drawing them; nothing recycles a bitmap Compose may still draw.
 *
 * A failure of the shown page is reported with its index when the rest of the chapter may be readable, and with null,
 * which closes the chapter, when nothing of it loaded.
 */
internal class PageImageLoader(
    private val key: WorkKey,
    private val content: ReaderContentLoader,
    private val scope: CoroutineScope,
    private val preloadSize: () -> Int,
    private val onImages: (Map<Int, ImageBitmap>) -> Unit,
    private val onFailure: (page: Int?, reason: ChapterContentFailure) -> Unit,
) {
    private var chapterPath: String? = null
    private var names: List<String> = emptyList()
    private var wanted: List<Int> = emptyList()
    private var images: Map<Int, ImageBitmap> = emptyMap()
    private var skipped: Set<Int> = emptySet()
    private var failed: Set<Int> = emptySet()
    private var hasDecoded = false
    private var decode: Job? = null
    private var decodeTarget: Int? = null
    private var prefetch: Job? = null
    private var prefetchTarget: Int? = null

    // The fetch of the page being warmed now, so a decode waits for that page and not for the pages after it.
    private var warming: Job? = null
    private var warmed: Set<Int> = emptySet()

    fun open(
        chapterPath: String?,
        names: List<String>,
    ) {
        decode?.cancel()
        prefetch?.cancel()
        decode = null
        decodeTarget = null
        prefetch = null
        prefetchTarget = null
        warmed = emptySet()
        this.chapterPath = chapterPath
        this.names = names
        wanted = emptyList()
        skipped = emptySet()
        failed = emptySet()
        hasDecoded = false
        images = emptyMap()
    }

    /** [pages] in priority order: the shown page first. Pages outside the list are released. */
    fun show(pages: List<Int>) {
        val valid = pages.filter { page -> page in names.indices }.distinct()
        val first = valid.firstOrNull()
        val kept = images.filterKeys { page -> page in valid }
        val inFlight = decodeTarget.takeIf { decode?.isActive == true }
        // A decode for a neighbor yields to the page the reader now shows when that page still needs decoding.
        val isBehindShownPage = first !in kept && inFlight != first
        val isStale = inFlight != null && (inFlight !in valid || isBehindShownPage)

        wanted = valid
        // A page whose failure is on screen waits for its retry instead of asking again at every scroll.
        skipped = skipped - (setOfNotNull(first) - failed)

        if (kept.size != images.size) {
            images = kept
            onImages(kept)
        }

        if (isStale) decode?.cancel()

        pump()
    }

    fun retry(page: Int) {
        failed = failed - page
        skipped = skipped - page
        pump()
    }

    /** A swipe toward [page]: warm its bytes unless it is already decoded or about to be. */
    fun prefetch(page: Int) {
        if (page !in wanted) warm(page)
    }

    private fun pump() {
        val path = chapterPath

        if (decode?.isActive == true || path == null) return

        val next = wanted.firstOrNull { page -> page !in images && page !in skipped }

        if (next == null) {
            wanted.maxOrNull()?.let { last -> warmAhead(from = last + 1) }
        } else {
            decodePage(path = path, page = next)
        }
    }

    private fun decodePage(
        path: String,
        page: Int,
    ) {
        val name = names[page]
        val pendingPrefetch = warming?.takeIf { job -> job.isActive && prefetchTarget == page }

        decodeTarget = page
        decode =
            scope.launch {
                pendingPrefetch?.join()

                val result = content.mangaPage(key = key, chapterPath = path, name = name)

                // A cancelled load can still return through a non-cancellable source call; its page is stale.
                ensureActive()

                if (path == chapterPath && page in wanted) {
                    when (result) {
                        is ChapterContentResult.Ready -> {
                            hasDecoded = true
                            images = images + (page to result.content)
                            onImages(images)
                        }

                        is ChapterContentResult.Failed -> {
                            // A failed neighbor waits until it becomes the shown page, which retries and reports it.
                            skipped = skipped + page

                            if (page == wanted.first()) report(page = page, reason = result.reason)
                        }
                    }
                }

                decode = null
                pump()
            }
    }

    private fun report(
        page: Int,
        reason: ChapterContentFailure,
    ) {
        if (hasDecoded || reason in PageFailures) {
            failed = failed + page
            onFailure(page, reason)
        } else {
            open(chapterPath = null, names = emptyList())
            onFailure(null, reason)
        }
    }

    // J2K's `preload_size`: the bytes of this many pages after the decoded ones, fetched one after another.
    private fun warmAhead(from: Int) {
        val path = chapterPath ?: return
        val pages =
            (from until from + preloadSize().coerceAtLeast(1)).filter { page ->
                page in names.indices && page !in images && page !in warmed
            }

        if (pages.isEmpty()) return

        prefetch?.cancel()
        prefetchTarget = pages.first()
        prefetch =
            scope.launch {
                pages.forEach { page ->
                    prefetchTarget = page
                    warmed = warmed + page
                    // The page's own job is a child, so cancelling the warm-up cancels the fetch in flight.
                    coroutineScope {
                        warming =
                            launch { content.prefetchMangaPage(key = key, chapterPath = path, name = names[page]) }
                    }
                }
            }
    }

    private fun warm(page: Int) {
        val path = chapterPath
        val name = names.getOrNull(page)

        if (path == null || name == null) return

        if (page !in images && prefetchTarget != page) {
            prefetch?.cancel()
            prefetchTarget = page
            prefetch = scope.launch { content.prefetchMangaPage(key = key, chapterPath = path, name = name) }
            warming = prefetch
        }
    }
}

// These say something of one page, never of the site or the connection.
private val PageFailures =
    setOf(ChapterContentFailure.UNREADABLE, ChapterContentFailure.PAGE_MISSING, ChapterContentFailure.TOO_LARGE)
