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
import eu.kanade.tachiyomi.data.extension.SourcesReady
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.domain.session.ContentOrigin
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderNetworkStatus
import eu.kanade.tachiyomi.source.local.LocalRoots
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/** Reads downloaded chapters first, then local files or the sources registered by installed extensions and plugins. */
@Inject
@ContributesBinding(AppScope::class)
@Suppress("LongParameterList", "TooManyFunctions") // One dependency per content origin, one function per loader call.
class AppReaderContentLoader(
    application: Application,
    localRoots: LocalRoots,
    private val sources: SourceRegistry,
    private val sourcesReady: SourcesReady,
    library: LibraryRepository,
    entries: SourceEntries,
    offlineReader: OfflineChapterReader,
    diskCache: ReaderDiskCache,
    private val networkStatus: ReaderNetworkStatus,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReaderContentLoader {
    private val cache = ReaderCache()
    private val images = NovelLocalImages(root = File(application.cacheDir, NOVEL_IMAGES_DIR))
    private val local = LocalReaderContent(roots = localRoots, ioDispatcher = ioDispatcher, images = images)
    private val remote = RemoteReaderContent(sources = sources, cache = cache, stored = diskCache, entries = entries)
    private val offline =
        OfflineReaderContent(
            reader = offlineReader,
            library = library,
            ioDispatcher = ioDispatcher,
            sourceNames = { sourceId -> downloadSourceName(registry = sources, sourceId = sourceId) },
            images = images,
        )

    override suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> {
        awaitSource(key.sourceId)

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

    override suspend fun mangaPageBytes(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ByteArray> {
        val downloaded = offline.mangaPageBytes(key = key, chapterPath = chapterPath, name = name)

        return when {
            downloaded != null -> {
                downloaded
            }

            key.sourceId == LocalSource.ID -> {
                withContext(ioDispatcher) { local.pageBytes(chapterPath = chapterPath, name = name) }
            }

            else -> {
                withContext(ioDispatcher) { remote.pageBytes(key = key, chapterPath = chapterPath, name = name) }
            }
        }
    }

    override suspend fun prefetchMangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        // A warm-up never reaches the network for a downloaded chapter or while the device is offline.
        if (
            key.sourceId != LocalSource.ID &&
            networkStatus.isAvailable() &&
            !offline.hasChapter(key = key, chapterPath = chapterPath)
        ) {
            withContext(ioDispatcher) {
                remote.prefetchPage(key = key, chapterPath = chapterPath, name = name)
            }
        }
    }

    override suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> =
        when (val chapter = novelChapter(key = key, chapterPath = chapterPath)) {
            is ChapterContentResult.Failed -> chapter
            is ChapterContentResult.Ready -> ChapterContentResult.Ready(chapter.content.text)
        }

    override suspend fun novelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> {
        awaitSource(key.sourceId)

        val downloadedKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.DOWNLOADED,
            )
        val isDownloaded = offline.hasChapter(key = key, chapterPath = chapterPath)
        val cachedDownloaded = if (isDownloaded) cache.novelChapter(downloadedKey) else null

        if (cachedDownloaded != null) return ChapterContentResult.Ready(cachedDownloaded)

        val downloaded = if (isDownloaded) offline.novelChapter(key = key, chapterPath = chapterPath) else null
        val result =
            if (downloaded != null) {
                if (downloaded is ChapterContentResult.Ready) {
                    cache.putNovelChapter(key = downloadedKey, content = downloaded.content)
                }

                downloaded
            } else {
                networkNovelChapter(key = key, chapterPath = chapterPath)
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
    ): Boolean =
        when (origin) {
            // Downloaded prefetches verify the artifact on disk; network text is cached by networkNovelChapter.
            ContentOrigin.DOWNLOADED -> {
                val cacheKey =
                    ReaderCache.ChapterKey(
                        sourceId = key.sourceId,
                        chapterPath = chapterPath,
                        origin = ContentOrigin.DOWNLOADED,
                    )
                val result = offline.novelChapter(key = key, chapterPath = chapterPath)

                if (result is ChapterContentResult.Ready) {
                    cache.putNovelChapter(key = cacheKey, content = result.content)
                    true
                } else {
                    false
                }
            }

            ContentOrigin.NETWORK -> {
                networkNovelChapter(key = key, chapterPath = chapterPath) is ChapterContentResult.Ready
            }
        }

    // A chapter opened with the app: even a downloaded one is found by the name of its source.
    private suspend fun awaitSource(sourceId: Long) {
        if (sourceId != LocalSource.ID && sources.get(sourceId) == null) sourcesReady.await()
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

    private suspend fun networkNovelChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<NovelChapterContent> {
        val cacheKey =
            ReaderCache.ChapterKey(
                sourceId = key.sourceId,
                chapterPath = chapterPath,
                origin = ContentOrigin.NETWORK,
            )
        val cached = cache.novelChapter(cacheKey)

        if (cached != null) return ChapterContentResult.Ready(cached)

        val result =
            if (key.sourceId == LocalSource.ID) {
                withContext(ioDispatcher) { local.novelChapter(chapterPath = chapterPath) }
            } else {
                withContext(ioDispatcher) { remote.novelChapter(key = key, chapterPath = chapterPath) }
            }

        if (result is ChapterContentResult.Ready) {
            cache.putNovelChapter(key = cacheKey, content = result.content)
        }

        return result
    }

    internal companion object {
        const val NOVEL_IMAGES_DIR = "reader-novel-images"
    }
}
