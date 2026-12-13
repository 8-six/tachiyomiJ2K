package eu.kanade.tachiyomi.ui.reader.loader

import eu.kanade.tachiyomi.data.cache.ChapterCache
import eu.kanade.tachiyomi.data.preference.PreferencesHelper
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import eu.kanade.tachiyomi.ui.reader.model.ReaderChapter
import eu.kanade.tachiyomi.ui.reader.model.ReaderPage
import eu.kanade.tachiyomi.util.system.launchIO
import eu.kanade.tachiyomi.util.system.withIOContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.suspendCancellableCoroutine
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.PriorityBlockingQueue
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/**
 * Loader used to load chapters from an online source.
 */
class HttpPageLoader(
    private val chapter: ReaderChapter,
    private val source: HttpSource,
    private val chapterCache: ChapterCache = Injekt.get(),
    private val preferences: PreferencesHelper = Injekt.get(),
) : PageLoader() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * A queue used to manage requests one by one while allowing priorities.
     */
    private val queue = PriorityBlockingQueue<PriorityPage>()

    private val preloadSize = preferences.preloadSize().get()

    init {
        scope.launchIO {
            flow {
                while (true) {
                    emit(runInterruptible { queue.take() })
                }
            }.filter { it.page.status == Page.State.QUEUE }
                // 8SIX: pages queued to load ahead wait while another chapter is read, so it gets the bandwidth
                .filter { it.priority > 0 || isBeingRead }
                .collect {
                    loadClaimed(it.page)
                }
        }
    }

    // 8SIX -->

    /** Pages being loaded now, so the page being read can skip the queue without loading twice. */
    private val inFlight: MutableSet<Int> = ConcurrentHashMap.newKeySet()

    /** Loads [page] unless it's already loading or loaded. */
    private suspend fun loadClaimed(page: ReaderPage) {
        if (page.status != Page.State.QUEUE || !inFlight.add(page.index)) return
        try {
            // Checked again: it may have finished between the two checks
            if (page.status == Page.State.QUEUE) _loadPage(page)
        } finally {
            inFlight.remove(page.index)
        }
    }

    /**
     * The page being read starts loading at once instead of waiting for the downloads ahead of it in the queue,
     * and loading ahead goes on from it.
     */
    override fun onPageSelected(page: ReaderPage) {
        scope.launchIO {
            requeueIfNeeded(page)
            if (page.status == Page.State.QUEUE) {
                launchIO { loadClaimed(page) }
            }
            // Pages ahead of an earlier selection would otherwise download first after a jump
            synchronized(selectionPreloads) {
                selectionPreloads.forEach { queue.remove(it) }
                selectionPreloads.clear()
                selectionPreloads += preloadNextPages(page, preloadSize)
            }
        }
    }

    private val selectionPreloads = mutableListOf<PriorityPage>()

    /** Puts [page] back in the queue if it failed or its image was evicted from the cache. */
    private fun requeueIfNeeded(page: ReaderPage) {
        val imageUrl = page.imageUrl
        // Check if the image has been deleted
        if (page.status == Page.State.READY && imageUrl != null && !chapterCache.isImageInCache(imageUrl)) {
            page.status = Page.State.QUEUE
        }
        // Automatically retry failed pages when subscribed to this page
        if (page.status == Page.State.ERROR) {
            page.status = Page.State.QUEUE
        }
    }
    // 8SIX <--

    /**
     * Recycles this loader and the active subscriptions and queue.
     */
    override fun recycle() {
        super.recycle()
        scope.cancel()
        queue.clear()

        // Cache current page list progress for online chapters to allow a faster reopen
        val pages = chapter.pages
        if (pages != null) {
            launchIO {
                try {
                    // Convert to pages without reader information
                    val pagesToSave = pages.map { Page(it.index, it.url, it.imageUrl) }
                    chapterCache.putPageListToCache(chapter.chapter, pagesToSave)
                } catch (e: Throwable) {
                    if (e is CancellationException) {
                        throw e
                    }
                }
            }
        }
    }

    /**
     * Returns the page list for a chapter. It tries to return the page list from the local cache,
     * otherwise fallbacks to network.
     */
    override suspend fun getPages(): List<ReaderPage> {
        val pages =
            try {
                chapterCache.getPageListFromCache(chapter.chapter)
            } catch (e: Throwable) {
                if (e is CancellationException) {
                    throw e
                }
                source.getPageList(chapter.chapter)
            }
        return pages.mapIndexed { index, page ->
            // Don't trust sources and use our own indexing
            ReaderPage(index, page.url, page.imageUrl)
        }
    }

    /**
     * Loads a page through the queue. Handles re-enqueueing pages if they were evicted from the cache.
     */
    override suspend fun loadPage(page: ReaderPage) {
        withIOContext {
            requeueIfNeeded(page)

            val queuedPages = mutableListOf<PriorityPage>()
            if (page.status == Page.State.QUEUE) {
                queuedPages += PriorityPage(page, 1).also { queue.offer(it) }
            }
            // 8SIX: only the chapter being read loads ahead; a neighbouring one only loads the pages it shows
            if (isBeingRead) queuedPages += preloadNextPages(page, preloadSize)

            suspendCancellableCoroutine<Nothing> { continuation ->
                continuation.invokeOnCancellation {
                    queuedPages.forEach {
                        if (it.page.status == Page.State.QUEUE) {
                            queue.remove(it)
                        }
                    }
                }
            }
        }
    }

    /**
     * Preloads the given [amount] of pages after the [currentPage] with a lower priority.
     * @return a list of [PriorityPage] that were added to the [queue]
     */
    private fun preloadNextPages(
        currentPage: ReaderPage,
        amount: Int,
    ): List<PriorityPage> {
        val pageIndex = currentPage.index
        val pages = currentPage.chapter.pages ?: return emptyList()
        if (pageIndex == pages.lastIndex) return emptyList()

        return pages
            .subList(pageIndex + 1, min(pageIndex + 1 + amount, pages.size))
            .mapNotNull {
                if (it.status == Page.State.QUEUE) {
                    PriorityPage(it, 0).apply { queue.offer(this) }
                } else {
                    null
                }
            }
    }

    /**
     * Retries a page. This method is only called from user interaction on the viewer.
     */
    override fun retryPage(page: ReaderPage) {
        if (page.status == Page.State.ERROR) {
            page.status = Page.State.QUEUE
        }
        queue.offer(PriorityPage(page, 2))
    }

    /**
     * Data class used to keep ordering of pages in order to maintain priority.
     */
    private class PriorityPage(
        val page: ReaderPage,
        val priority: Int,
    ) : Comparable<PriorityPage> {
        companion object {
            private val idGenerator = AtomicInteger()
        }

        private val identifier = idGenerator.incrementAndGet()

        override fun compareTo(other: PriorityPage): Int {
            val p = other.priority.compareTo(priority)
            return if (p != 0) p else identifier.compareTo(other.identifier)
        }
    }

    /**
     * Loads the page, retrieving the image URL and downloading the image if necessary.
     * Downloaded images are stored in the chapter cache.
     *
     * @param page the page whose source image has to be downloaded.
     */
    @Suppress("ktlint:standard:function-naming")
    private suspend fun _loadPage(page: ReaderPage) {
        try {
            if (page.imageUrl.isNullOrEmpty()) {
                page.status = Page.State.LOAD_PAGE
                page.imageUrl = source.getImageUrl(page)
            }
            val imageUrl = page.imageUrl!!

            if (!chapterCache.isImageInCache(imageUrl)) {
                // 8SIX -->
                // Together, so a viewer can't attach a stream after this took the page's
                val live =
                    synchronized(page) {
                        page.status = Page.State.DOWNLOAD_IMAGE
                        page.downloadStream
                    }
                try {
                    val imageResponse = source.getImage(page)
                    chapterCache.putImageToCache(imageUrl, imageResponse, live)
                    live?.finish()
                } catch (e: Throwable) {
                    live?.finish(e)
                    throw e
                }
                // 8SIX <--
            }

            page.downloadStream = null
            page.stream = { chapterCache.getImageFile(imageUrl).inputStream() }
            page.status = Page.State.READY
        } catch (e: Throwable) {
            page.downloadStream = null
            page.status = Page.State.ERROR
            if (e is CancellationException) {
                throw e
            }
        }
    }
}
