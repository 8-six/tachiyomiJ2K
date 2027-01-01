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
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Response
import org.jsoup.Jsoup
import java.io.ByteArrayOutputStream

@Suppress("TooManyFunctions") // Each reader entry point resolves a merged chapter to its member before loading.
internal class RemoteReaderContent(
    private val sources: SourceRegistry,
    private val cache: ReaderCache,
    private val entries: SourceEntries,
) {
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
            loadText(source = source, chapter = entries.chapter(key = key, chapterPath = chapterPath))
        }
    }

    private suspend fun pageList(
        key: WorkKey,
        source: HttpSource,
        chapterPath: String,
    ): ChapterContentResult<List<Page>> {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.NETWORK,
            )
        val cached = cache.pageList(cacheKey)

        return if (cached != null) {
            ChapterContentResult.Ready(cached)
        } else {
            val chapter = entries.chapter(key = key, chapterPath = chapterPath)

            callSource { source.getPageList(chapter) }.fold(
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
                            val stored = pages.toList()

                            cache.putPageList(cacheKey, stored)
                            ChapterContentResult.Ready(stored)
                        }
                    }
                },
            )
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
                    val page = loaded.content.getOrNull(index)

                    if (page == null) {
                        failed(ChapterContentFailure.PAGE_MISSING)
                    } else {
                        loadPageBytes(key = key, source = source, chapterPath = chapterPath, name = name, page = page)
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
        page: Page,
    ): ChapterContentResult<ByteArray> {
        val cacheKey =
            ReaderCache.PageKey(
                chapter =
                    ReaderCache.ChapterKey(
                        sourceId = key.sourceId,
                        chapterPath = chapterPath,
                        origin = ContentOrigin.NETWORK,
                    ),
                name = name,
            )
        val cached = cache.pageBytes(cacheKey)

        if (cached != null) return ChapterContentResult.Ready(cached)

        return when (val downloaded = downloadImage(source = source, page = page)) {
            is ChapterContentResult.Failed -> {
                downloaded
            }

            is ChapterContentResult.Ready -> {
                val bytes = downloaded.content

                if (bytes.isEmpty()) {
                    failed(ChapterContentFailure.UNREADABLE)
                } else {
                    cache.putPageBytes(cacheKey, bytes)
                    ChapterContentResult.Ready(bytes)
                }
            }
        }
    }

    private suspend fun memberPrefetchPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        val source = sources.get(key.sourceId)
        val index = name.toIntOrNull()

        if (source is HttpSource && index != null) {
            when (val loaded = pageList(key = key, source = source, chapterPath = chapterPath)) {
                is ChapterContentResult.Failed -> {
                }

                is ChapterContentResult.Ready -> {
                    val page = loaded.content.getOrNull(index)

                    if (page != null) {
                        when (
                            loadPageBytes(
                                key = key,
                                source = source,
                                chapterPath = chapterPath,
                                name = name,
                                page = page,
                            )
                        ) {
                            is ChapterContentResult.Failed -> {}
                            is ChapterContentResult.Ready -> {}
                        }
                    }
                }
            }
        }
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
        source: NovelTextSource,
        chapter: SChapter,
    ): ChapterContentResult<NovelChapterContent> =
        callSource {
            source.getChapterText(chapter)
        }.fold(
            onFailure = ::failedBySource,
            onSuccess = { html ->
                val text = chapterText(Jsoup.parse(html))

                if (text == null) {
                    failed(ChapterContentFailure.EMPTY)
                } else {
                    ChapterContentResult.Ready(
                        NovelChapterContent(
                            text = text,
                            html = html,
                            baseUrl = chapterBaseUrl(source = source, chapter = chapter),
                        ),
                    )
                }
            },
        )

    internal companion object {
        internal const val MAX_PAGES_PER_CHAPTER = 1_000
        internal const val MAX_PAGE_BYTES = 16L * 1024 * 1024
        private const val READ_BUFFER_BYTES = 8 * 1024
    }
}
