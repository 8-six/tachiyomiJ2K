package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadCleanupChapter
import eu.kanade.tachiyomi.core.download.DownloadCleanupWork
import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.download.DownloadCoordinator
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.local.LocalSource

@Inject
@ContributesBinding(AppScope::class)
class AppLibraryUpdateDownloads(
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    private val coordinator: DownloadCoordinator,
    private val manager: DownloadManager,
    private val preferences: Preferences,
) : LibraryUpdateDownloads {
    override suspend fun downloadNewChapters(updates: List<LibraryUpdateNewChapters>): Int {
        val isEnabled = preferences.downloadNewChapters().get()

        if (!isEnabled || updates.isEmpty()) return 0

        val targets =
            newChapterTargets(
                updates = updates,
                entries = library.getLibraryEntries(),
                categories =
                    NewChapterCategories(
                        includedIds = preferences.downloadNewChaptersInCategories().categoryIds(),
                        excludedIds = preferences.excludeCategoriesInDownloadNew().categoryIds(),
                    ),
                downloadWork = { entry -> downloadWork(key = entry.key, title = entry.title) },
                chaptersOf = { key -> library.getWork(key)?.chapters.orEmpty() },
            )

        return if (targets.isEmpty()) 0 else coordinator.enqueue(targets).size
    }

    // J2K's "Ask on chapters page" also deletes during a library update; only "Always keep" keeps the files.
    override suspend fun deleteRemovedChapters(removed: Map<WorkKey, List<String>>): Int {
        val isKeeping = preferences.deleteRemovedChapters().get() == ALWAYS_KEEP

        if (isKeeping || removed.isEmpty()) return 0

        val works =
            removed.mapNotNull { (key, paths) ->
                val stored = library.getWork(key)
                val work = stored?.let { chapters -> downloadWork(key = key, title = chapters.work.title) }

                if (stored == null || work == null) {
                    null
                } else {
                    for (path in paths) {
                        coordinator.remove(
                            DownloadKey(sourceId = key.sourceId, workPath = key.path, chapterPath = path),
                        )
                    }

                    // The removed chapters are no longer stored, so their folders are the ones no chapter matches.
                    DownloadCleanupWork(
                        work = work,
                        isFavorite = stored.work.isFavorite,
                        chapters =
                            stored.chapters.map { chapter ->
                                DownloadCleanupChapter(chapter = chapter.toDownloadChapter())
                            },
                    )
                }
            }

        return if (works.isEmpty()) {
            0
        } else {
            manager.cleanDownloadedChapters(works = works, removeRead = false, removeNonFavorites = false)
        }
    }

    // Local works keep their own files and are never downloaded.
    private fun downloadWork(
        key: WorkKey,
        title: String,
    ): DownloadWork? {
        val name = if (key.sourceId == LocalSource.ID) null else downloadSourceName(sources, key.sourceId)

        return name?.let { sourceName ->
            DownloadWork(source = DownloadSource(id = key.sourceId, name = sourceName), path = key.path, title = title)
        }
    }

    private companion object {
        const val ALWAYS_KEEP = 1
    }
}
