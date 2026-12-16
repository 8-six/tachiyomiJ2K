package eu.kanade.tachiyomi.data.reader

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import okhttp3.Response
import java.io.ByteArrayOutputStream

internal class RemoteReaderContent(
    private val sources: SourceRegistry,
    private val cache: ReaderCache,
) {
    suspend fun pageNames(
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
                is ChapterContentResult.Failed -> failed(pages.reason)
                is ChapterContentResult.Ready -> ChapterContentResult.Ready(pages.content.indices.map(Int::toString))
            }
        }
    }

    suspend fun page(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> {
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

    suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> {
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
            callSource { source.getPageList(readerChapter(chapterPath)) }.fold(
                onFailure = { failed(ChapterContentFailure.NETWORK) },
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
    ): ChapterContentResult<ImageBitmap> {
        val index = name.toIntOrNull()

        return if (index == null) {
            failed(ChapterContentFailure.PAGE_MISSING)
        } else {
            when (val loaded = pageList(key = key, source = source, chapterPath = chapterPath)) {
                is ChapterContentResult.Failed -> {
                    failed(loaded.reason)
                }

                is ChapterContentResult.Ready -> {
                    val page = loaded.content.getOrNull(index)

                    if (page == null) {
                        failed(ChapterContentFailure.PAGE_MISSING)
                    } else {
                        when (
                            val bytes =
                                loadPageBytes(
                                    key = key,
                                    source = source,
                                    chapterPath = chapterPath,
                                    name = name,
                                    page = page,
                                )
                        ) {
                            is ChapterContentResult.Failed -> {
                                bytes
                            }

                            is ChapterContentResult.Ready -> {
                                decodePageBitmap(bytes.content)
                            }
                        }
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

    suspend fun prefetchPage(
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
                    onFailure = { failed(ChapterContentFailure.NETWORK) },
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
            onFailure = { failed(ChapterContentFailure.NETWORK) },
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
    ): ChapterContentResult<String> {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.NETWORK,
            )
        val cached = cache.novelText(cacheKey)

        return cached?.let { ChapterContentResult.Ready(it) } ?: callSource {
            source.getChapterText(readerChapter(chapterPath))
        }.fold(
            onFailure = { failed(ChapterContentFailure.NETWORK) },
            onSuccess = { html ->
                val paragraphs = htmlParagraphs(html)

                if (paragraphs.isEmpty()) {
                    failed(ChapterContentFailure.EMPTY)
                } else {
                    val text = paragraphs.joinToString(separator = "\n\n")

                    cache.putNovelText(cacheKey, text)
                    ChapterContentResult.Ready(text)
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
