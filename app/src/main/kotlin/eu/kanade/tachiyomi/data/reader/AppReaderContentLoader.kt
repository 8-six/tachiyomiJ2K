package eu.kanade.tachiyomi.data.reader

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.OfflineChapterReader
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Reads downloaded chapters first, then local files or the sources registered by installed extensions and plugins. */
@Inject
@ContributesBinding(AppScope::class)
class AppReaderContentLoader(
    application: Application,
    sources: SourceRegistry,
    library: LibraryRepository,
    offlineReader: OfflineChapterReader,
    private val networkStatus: ReaderNetworkStatus,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReaderContentLoader {
    private val cache = ReaderCache()
    private val local = LocalReaderContent(application = application, ioDispatcher = ioDispatcher)
    private val remote = RemoteReaderContent(sources = sources, cache = cache)
    private val offline =
        OfflineReaderContent(
            reader = offlineReader,
            library = library,
            ioDispatcher = ioDispatcher,
            sourceNames = { sourceId -> downloadSourceName(registry = sources, sourceId = sourceId) },
        )

    override suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> {
        val downloadedKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.DOWNLOADED,
            )
        val isDownloaded = offline.hasChapter(key = key, chapterPath = chapterPath)
        val cachedDownloaded = if (isDownloaded) cache.chapterNames(downloadedKey) else null

        if (cachedDownloaded != null) return ChapterContentResult.Ready(cachedDownloaded)

        val downloaded = if (isDownloaded) offline.mangaPageNames(key = key, chapterPath = chapterPath) else null
        val result =
            if (downloaded != null) {
                if (downloaded is ChapterContentResult.Ready) {
                    cache.putChapterNames(key = downloadedKey, names = downloaded.content)
                }

                downloaded
            } else {
                networkMangaPageNames(key = key, chapterPath = chapterPath)
            }

        return result
    }

    override suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> {
        val downloaded = offline.mangaPage(key = key, chapterPath = chapterPath, name = name)

        return when {
            downloaded != null -> {
                downloaded
            }

            key.sourceId == LocalSource.ID -> {
                withContext(ioDispatcher) { local.page(chapterPath = chapterPath, name = name) }
            }

            else -> {
                withContext(ioDispatcher) { remote.page(key = key, chapterPath = chapterPath, name = name) }
            }
        }
    }

    override suspend fun prefetchMangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        if (key.sourceId != LocalSource.ID && !offline.hasChapter(key = key, chapterPath = chapterPath)) {
            withContext(ioDispatcher) {
                remote.prefetchPage(key = key, chapterPath = chapterPath, name = name)
            }
        }
    }

    override suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> {
        val downloadedKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.DOWNLOADED,
            )
        val isDownloaded = offline.hasChapter(key = key, chapterPath = chapterPath)
        val cachedDownloaded = if (isDownloaded) cache.novelText(downloadedKey) else null

        if (cachedDownloaded != null) return ChapterContentResult.Ready(cachedDownloaded)

        val downloaded = if (isDownloaded) offline.novelText(key = key, chapterPath = chapterPath) else null
        val result =
            if (downloaded != null) {
                if (downloaded is ChapterContentResult.Ready) {
                    cache.putNovelText(key = downloadedKey, text = downloaded.content)
                }

                downloaded
            } else {
                networkNovelText(key = key, chapterPath = chapterPath)
            }

        return result
    }

    override suspend fun isChapterDownloaded(
        key: WorkKey,
        chapterPath: String,
    ): Boolean = offline.hasChapter(key = key, chapterPath = chapterPath)

    override suspend fun isNetworkAvailable(key: WorkKey): Boolean =
        key.sourceId == LocalSource.ID || networkStatus.isAvailable()

    override suspend fun prefetchMangaChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = origin,
            )
        val result =
            when (origin) {
                ContentOrigin.DOWNLOADED -> {
                    offline.mangaPageNames(key = key, chapterPath = chapterPath)
                }

                ContentOrigin.NETWORK -> {
                    if (key.sourceId == LocalSource.ID) {
                        withContext(ioDispatcher) { local.pageNames(chapterPath = chapterPath) }
                    } else {
                        withContext(ioDispatcher) { remote.pageNames(key = key, chapterPath = chapterPath) }
                    }
                }
            }

        return when (result) {
            null -> {
                false
            }

            is ChapterContentResult.Failed -> {
                false
            }

            is ChapterContentResult.Ready -> {
                cache.putChapterNames(key = cacheKey, names = result.content)

                if (origin == ContentOrigin.NETWORK && key.sourceId != LocalSource.ID) {
                    val first = result.content.firstOrNull()

                    if (first != null) {
                        withContext(ioDispatcher) {
                            remote.prefetchPage(key = key, chapterPath = chapterPath, name = first)
                        }
                    }
                }

                true
            }
        }
    }

    override suspend fun prefetchNovelChapter(
        key: WorkKey,
        chapterPath: String,
        origin: ContentOrigin,
    ): Boolean {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = origin,
            )
        val result =
            when (origin) {
                ContentOrigin.DOWNLOADED -> {
                    offline.novelText(key = key, chapterPath = chapterPath)
                }

                ContentOrigin.NETWORK -> {
                    if (key.sourceId == LocalSource.ID) {
                        withContext(ioDispatcher) { local.novelText(chapterPath = chapterPath) }
                    } else {
                        withContext(ioDispatcher) { remote.novelText(key = key, chapterPath = chapterPath) }
                    }
                }
            }

        return when (result) {
            null -> {
                false
            }

            is ChapterContentResult.Failed -> {
                false
            }

            is ChapterContentResult.Ready -> {
                cache.putNovelText(key = cacheKey, text = result.content)
                true
            }
        }
    }

    private suspend fun networkMangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.NETWORK,
            )
        val cached = cache.chapterNames(cacheKey)

        if (cached != null) return ChapterContentResult.Ready(cached)

        val result =
            if (key.sourceId == LocalSource.ID) {
                withContext(ioDispatcher) { local.pageNames(chapterPath = chapterPath) }
            } else {
                withContext(ioDispatcher) { remote.pageNames(key = key, chapterPath = chapterPath) }
            }

        if (result is ChapterContentResult.Ready) {
            cache.putChapterNames(key = cacheKey, names = result.content)
        }

        return result
    }

    private suspend fun networkNovelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.NETWORK,
            )
        val cached = cache.novelText(cacheKey)

        if (cached != null) return ChapterContentResult.Ready(cached)

        val result =
            if (key.sourceId == LocalSource.ID) {
                withContext(ioDispatcher) { local.novelText(chapterPath = chapterPath) }
            } else {
                withContext(ioDispatcher) { remote.novelText(key = key, chapterPath = chapterPath) }
            }

        if (result is ChapterContentResult.Ready) {
            cache.putNovelText(key = cacheKey, text = result.content)
        }

        return result
    }
}
