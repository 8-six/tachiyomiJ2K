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
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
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
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReaderContentLoader {
    private val local = LocalReaderContent(application = application, ioDispatcher = ioDispatcher)
    private val remote = RemoteReaderContent(sources = sources)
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
        val downloaded = offline.mangaPageNames(key = key, chapterPath = chapterPath)

        return when {
            downloaded != null -> {
                downloaded
            }

            key.sourceId == LocalSource.ID -> {
                withContext(ioDispatcher) { local.pageNames(chapterPath = chapterPath) }
            }

            else -> {
                withContext(ioDispatcher) { remote.pageNames(key = key, chapterPath = chapterPath) }
            }
        }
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
        val downloaded = offline.novelText(key = key, chapterPath = chapterPath)

        return when {
            downloaded != null -> {
                downloaded
            }

            key.sourceId == LocalSource.ID -> {
                withContext(ioDispatcher) { local.novelText(chapterPath = chapterPath) }
            }

            else -> {
                withContext(ioDispatcher) { remote.novelText(key = key, chapterPath = chapterPath) }
            }
        }
    }
}
