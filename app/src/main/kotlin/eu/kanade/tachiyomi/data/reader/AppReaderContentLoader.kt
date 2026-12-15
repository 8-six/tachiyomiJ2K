package eu.kanade.tachiyomi.data.reader

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Reads local chapter files and remote chapters from the sources registered by installed extensions and plugins. */
@Inject
@ContributesBinding(AppScope::class)
class AppReaderContentLoader(
    application: Application,
    sources: SourceRegistry,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ReaderContentLoader {
    private val local = LocalReaderContent(application = application, ioDispatcher = ioDispatcher)
    private val remote = RemoteReaderContent(sources = sources)

    override suspend fun mangaPageNames(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<List<String>> =
        withContext(ioDispatcher) {
            if (key.sourceId == LocalSource.ID) {
                local.pageNames(chapterPath = chapterPath)
            } else {
                remote.pageNames(key = key, chapterPath = chapterPath)
            }
        }

    override suspend fun mangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ): ChapterContentResult<ImageBitmap> =
        withContext(ioDispatcher) {
            if (key.sourceId == LocalSource.ID) {
                local.page(chapterPath = chapterPath, name = name)
            } else {
                remote.page(key = key, chapterPath = chapterPath, name = name)
            }
        }

    override suspend fun prefetchMangaPage(
        key: WorkKey,
        chapterPath: String,
        name: String,
    ) {
        if (key.sourceId != LocalSource.ID) {
            withContext(ioDispatcher) {
                remote.prefetchPage(key = key, chapterPath = chapterPath, name = name)
            }
        }
    }

    override suspend fun novelText(
        key: WorkKey,
        chapterPath: String,
    ): ChapterContentResult<String> =
        withContext(ioDispatcher) {
            if (key.sourceId == LocalSource.ID) {
                local.novelText(chapterPath = chapterPath)
            } else {
                remote.novelText(key = key, chapterPath = chapterPath)
            }
        }
}
