package eu.kanade.tachiyomi.data.reader

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Response
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream

@Suppress("TooManyFunctions") // Each reader entry point resolves a merged chapter to its member before loading.
internal class RemoteReaderContent(
    private val sources: SourceRegistry,
    private val cache: ReaderCache,
    private val stored: ReaderDiskCache,
    private val entries: SourceEntries,
) {
    private val renewal = Mutex()

    // The chapters whose page list came from disk, where the addresses a site signs for a while may have expired.
    private val restoredLists = mutableSetOf<ReaderCache.ChapterKey>()

    // A merged work's chapter is read through its member's source, as J2K's MergedSource forwards it.
    suspend fun pageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> =
        MergedChapterPath.resolve(key, chapterPath).let { origin ->
            memberPageNames(key = origin.memberKey, chapterPath = origin.chapterPath)
        }

    suspend fun page(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> =
        when (val bytes = pageBytes(key = key, chapterPath = chapterPath, name = name)) {
            is ChapterContentResult.Failed -> bytes
            is ChapterContentResult.Ready -> decodePageBitmap(bytes.content)
        }

    /** The page as the site sent it, for saving or sharing; the reader's byte cache serves a page already shown. */
    suspend fun pageBytes(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> =
        MergedChapterPath.resolve(key, chapterPath).let { origin ->
            memberPage(key = origin.memberKey, chapterPath = origin.chapterPath, name = name)
        }

    suspend fun novelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> =
        MergedChapterPath.resolve(key, chapterPath).let { origin ->
            memberNovelChapter(key = origin.memberKey, chapterPath = origin.chapterPath)
        }

    suspend fun prefetchPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        val origin = MergedChapterPath.resolve(key, chapterPath)

        memberPrefetchPage(key = origin.memberKey, chapterPath = origin.chapterPath, name = name)
    }

    private suspend fun memberPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> {
        val source = sources.get(key.sourceId)

        return if (source !is HttpSource) {
            if (source == null) {
                failed(ChapterContentFailure.SOURCE_MISSING)
            } else {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            }
        } else {
            when (val pages = pageList(key = key, source = source, chapterPath = chapterPath)) {
                is ChapterContentResult.Failed -> pages
                is ChapterContentResult.Ready -> ChapterContentResult.Ready(pages.content.indices.map(Int::toString))
            }
        }
    }

    private suspend fun memberPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> {
        val source = sources.get(key.sourceId)

        return if (source !is HttpSource) {
            if (source == null) {
                failed(ChapterContentFailure.SOURCE_MISSING)
            } else {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            }
        } else {
            loadPage(key = key, source = source, chapterPath = chapterPath, name = name)
        }
    }

    private suspend fun memberNovelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> {
        val source = sources.get(key.sourceId)

        return if (source !is NovelTextSource) {
            if (source == null) {
                failed(ChapterContentFailure.SOURCE_MISSING)
            } else {
                failed(ChapterContentFailure.UNSUPPORTED_SOURCE)
            }
        } else {
            loadText(key = key, source = source, chapterPath = chapterPath)
        }
    }

    private suspend fun pageList(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
    ): ChapterContentResult<List<Page>> {
        val cacheKey = networkChapterKey(key = key, chapterPath = chapterPath)
        val cached = cache.pageList(cacheKey)

        if (cached != null) return ChapterContentResult.Ready(cached)

        val restored = stored.pageList(sourceId = key.sourceId, chapterPath = chapterPath)

        return if (restored == null) {
            fetchPageList(key = key, source = source, chapterPath = chapterPath)
        } else {
            renewal.withLock { restoredLists += cacheKey }
            cache.putPageList(cacheKey, restored)
            ChapterContentResult.Ready(restored)
        }
    }

    private suspend fun fetchPageList(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
    ): ChapterContentResult<List<Page>> {
        val chapter = entries.chapter(key = key, chapterPath = chapterPath)

        return callSource { source.getPageList(chapter) }.fold(
            onFailure = ::failedBySource,
            onSuccess = { pages ->
                when {
                    pages.isEmpty() -> {
                        failed(ChapterContentFailure.EMPTY)
                    }

                    pages.size > MAX_PAGES_PER_CHAPTER -> {
                        failed(ChapterContentFailure.TOO_LARGE)
                    }

                    else -> {
                        val fetched = pages.toList()

                        cache.putPageList(networkChapterKey(key = key, chapterPath = chapterPath), fetched)
                        stored.putPageList(sourceId = key.sourceId, chapterPath = chapterPath, pages = fetched)
                        ChapterContentResult.Ready(fetched)
                    }
                }
            },
        )
    }

    // Null when no list can replace the one used: only a list from disk is fetched again.
    private suspend fun renewedPageList(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
        used: List<Page>,
    ): List<Page>? =
        renewal.withLock {
            val cacheKey = networkChapterKey(key = key, chapterPath = chapterPath)
            val current = cache.pageList(cacheKey)

            when {
                current != null && current !== used -> {
                    current
                }

                cacheKey in restoredLists -> {
                    val fetched = fetchPageList(key = key, source = source, chapterPath = chapterPath)

                    if (fetched is ChapterContentResult.Ready) {
                        restoredLists -= cacheKey
                        fetched.content
                    } else {
                        null
                    }
                }

                else -> {
                    null
                }
            }
        }

    private suspend fun loadPage(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> {
        val index = name.toIntOrNull()

        return if (index == null) {
            failed(ChapterContentFailure.PAGE_MISSING)
        } else {
            when (val loaded = pageList(key = key, source = source, chapterPath = chapterPath)) {
                is ChapterContentResult.Failed -> {
                    loaded
                }

                is ChapterContentResult.Ready -> {
                    val load: suspend (List<Page>) -> ChapterContentResult<ByteArray> = { pages ->
                        loadPageBytes(
                            key = key,
                            source = source,
                            chapterPath = chapterPath,
                            name = name,
                            page = pages.getOrNull(index),
                        )
                    }

                    val result = load(loaded.content)

                    if (result is ChapterContentResult.Failed) {
                        renewedPageList(key = key, source = source, chapterPath = chapterPath, used = loaded.content)
                            ?.let { renewed -> load(renewed) }
                            ?: result
                    } else {
                        result
                    }
                }
            }
        }
    }

    private suspend fun loadPageBytes(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
        name: String,
        page: Page?,
    ): ChapterContentResult<ByteArray> {
        if (page == null) return failed(ChapterContentFailure.PAGE_MISSING)

        val cacheKey =
            ReaderCache.PageKey(chapter = networkChapterKey(key = key, chapterPath = chapterPath), name = name)
        val kept = keptPageBytes(cacheKey = cacheKey, page = page)

        return if (kept == null) {
            val downloaded = downloadImage(source = source, page = page)

            when {
                downloaded !is ChapterContentResult.Ready -> {
                    downloaded
                }

                downloaded.content.isEmpty() -> {
                    failed(ChapterContentFailure.UNREADABLE)
                }

                else -> {
                    keepPageBytes(cacheKey = cacheKey, page = page, bytes = downloaded.content)
                    downloaded
                }
            }
        } else {
            ChapterContentResult.Ready(kept)
        }
    }

    private fun keptPageBytes(
        cacheKey: ReaderCache.PageKey,
        page: Page,
    ): ByteArray? {
        val inMemory = cache.pageBytes(cacheKey)

        if (inMemory != null) return inMemory

        val chapter = cacheKey.chapter
        val onDisk = stored.pageBytes(sourceId = chapter.sourceId, chapterPath = chapter.chapterPath, page = page)

        if (onDisk != null) cache.putPageBytes(cacheKey, onDisk)

        return onDisk
    }

    private fun keepPageBytes(
        cacheKey: ReaderCache.PageKey,
        page: Page,
        bytes: ByteArray,
    ) {
        // An answer that is no image, such as a site's error page, is not kept, so that trying again asks again.
        if (!isPageImage(bytes)) return

        cache.putPageBytes(cacheKey, bytes)
        stored.putPageBytes(
            sourceId = cacheKey.chapter.sourceId,
            chapterPath = cacheKey.chapter.chapterPath,
            page = page,
            bytes = bytes,
        )
    }

    private suspend fun memberPrefetchPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        val source = sources.get(key.sourceId)

        if (source is HttpSource) loadPage(key = key, source = source, chapterPath = chapterPath, name = name)
    }

    private suspend fun downloadImage(
        source: HttpSource,
        page: Page,
    ): ChapterContentResult<ByteArray> {
        val resolved: ChapterContentResult<Page> =
            if (!page.imageUrl.isNullOrBlank()) {
                ChapterContentResult.Ready(page)
            } else {
                callSource { source.getImageUrl(page) }.fold(
                    onFailure = ::failedBySource,
                    onSuccess = { url ->
                        if (url.isBlank()) {
                            failed(ChapterContentFailure.PAGE_MISSING)
                        } else {
                            ChapterContentResult.Ready(Page(url = page.url, imageUrl = url))
                        }
                    },
                )
            }

        return when (resolved) {
            is ChapterContentResult.Failed -> resolved
            is ChapterContentResult.Ready -> fetchImage(source = source, page = resolved.content)
        }
    }

    private suspend fun fetchImage(
        source: HttpSource,
        page: Page,
    ): ChapterContentResult<ByteArray> =
        callSource {
            source.getImage(page).use { response -> readPageBytes(response) }
        }.fold(
            onFailure = ::failedBySource,
            onSuccess = { bytes ->
                if (bytes == null) {
                    failed(ChapterContentFailure.TOO_LARGE)
                } else {
                    ChapterContentResult.Ready(bytes)
                }
            },
        )

    private fun readPageBytes(response: Response): ByteArray? {
        val body = response.body
        val length = body.contentLength()

        if (length > MAX_PAGE_BYTES) return null

        val output = ByteArrayOutputStream()
        val buffer = ByteArray(READ_BUFFER_BYTES)
        var total = 0L
        var isExceeded = false

        body.source().use { source ->
            while (!isExceeded) {
                val read = source.read(buffer)

                if (read == -1) break

                total += read

                if (total > MAX_PAGE_BYTES) {
                    isExceeded = true
                } else {
                    output.write(buffer, 0, read)
                }
            }
        }

        return if (isExceeded) null else output.toByteArray()
    }

    private suspend fun loadText(
        key: WorkKey,
        source: NovelTextSource,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> {
        val chapter = entries.chapter(key = key, chapterPath = chapterPath)
        val restored = stored.novelHtml(sourceId = key.sourceId, chapterPath = chapterPath)
        val html =
            if (restored == null) callSource { source.getChapterText(chapter) } else Result.success(restored)

        return html.fold(
            onFailure = ::failedBySource,
            onSuccess = { content ->
                val text = chapterText(Jsoup.parse(content))

                if (text == null) {
                    failed(ChapterContentFailure.EMPTY)
                } else {
                    if (restored == null) {
                        stored.putNovelHtml(sourceId = key.sourceId, chapterPath = chapterPath, html = content)
                    }

                    ChapterContentResult.Ready(
                        NovelChapterContent(
                            text = text,
                            html = content,
                            baseUrl = chapterBaseUrl(source = source, chapter = chapter),
                        ),
                    )
                }
            },
        )
    }

    internal companion object {
        internal const val MAX_PAGES_PER_CHAPTER = 1_000
        internal const val MAX_PAGE_BYTES = 16L * 1024 * 1024
        private const val READ_BUFFER_BYTES = 8 * 1024
    }
}

private fun networkChapterKey(
    key: WorkKey,
    chapterPath: String,
): ReaderCache.ChapterKey =
    ReaderCache.ChapterKey(
        sourceId = key.sourceId,
        chapterPath = chapterPath,
        origin = ContentOrigin.NETWORK,
    )
