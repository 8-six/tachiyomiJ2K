package eu.kanade.tachiyomi.data.download

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.download.DownloadCleanupChapter
import eu.kanade.tachiyomi.core.download.DownloadCleanupWork
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.data.library.update.toDownloadChapter
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.settings.state.DownloadedChaptersCleaner
import eu.kanade.tachiyomi.source.local.LocalSource

/** Runs J2K's Clean up downloaded chapters over the library works; only indexed downloads are removed. */
@Inject
@ContributesBinding(AppScope::class)
class AppDownloadedChaptersCleaner(
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    private val manager: DownloadManager,
) : DownloadedChaptersCleaner {
    override suspend fun clean(
        removeRead: Boolean,
        removeNonFavorite: Boolean,
    ): Int {
        val works =
            library.snapshot().mapNotNull { entry ->
                val key = entry.work.key
                val sourceName =
                    if (key.sourceId == LocalSource.ID) {
                        null
                    } else {
                        downloadSourceName(registry = sources, sourceId = key.sourceId)
                    }

                sourceName?.let { name ->
                    DownloadCleanupWork(
                        work =
                            DownloadWork(
                                source = DownloadSource(id = key.sourceId, name = name),
                                path = key.path,
                                title = entry.work.title,
                            ),
                        isFavorite = entry.work.isFavorite,
                        chapters =
                            entry.chapters.map { chapter ->
                                DownloadCleanupChapter(
                                    chapter = chapter.toDownloadChapter(),
                                    isRead = chapter.isRead,
                                )
                            },
                    )
                }
            }

        return manager.cleanDownloadedChapters(
            works = works,
            removeRead = removeRead,
            removeNonFavorites = removeNonFavorite,
        )
    }
}
