package eu.kanade.tachiyomi.data.download

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloadAmount
import eu.kanade.tachiyomi.feature.library.state.LibraryDownloads
import eu.kanade.tachiyomi.source.local.LocalSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val NEXT_FEW = 5

/**
 * The library's downloads and the download cleanup of "Remove". Local works keep their files,
 * and filtered-out chapters are not downloaded.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppLibraryDownloads(
    private val library: LibraryRepository,
    private val sources: SourceRegistry,
    private val downloads: DownloadCoordinator,
    @param:ApplicationScope private val scope: CoroutineScope,
) : LibraryDownloads {
    override suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): Int {
        val targets = keys.flatMap { key -> targets(key = key, amount = amount) }

        return if (targets.isEmpty()) 0 else downloads.enqueue(targets).size
    }

    override suspend fun deleteDownloads(keys: Set<WorkKey>): Int =
        keys.sumOf { key -> downloadable(key)?.let { (work, _) -> downloads.removeWork(work) } ?: 0 }

    override fun deleteDownloadsDetached(keys: Set<WorkKey>) {
        scope.launch { deleteDownloads(keys) }
    }

    // Oldest first, as J2K queues them: a source lists its newest chapter at order 0.
    private suspend fun targets(
        key: WorkKey,
        amount: LibraryDownloadAmount,
    ): List<DownloadTarget> {
        val (work, entry) = downloadable(key) ?: return emptyList()

        return entry.chapters
            .asSequence()
            .filter { chapter -> (amount == LibraryDownloadAmount.ALL || !chapter.isRead) && !chapter.isBlacklisted }
            .sortedByDescending { chapter -> chapter.sourceOrder }
            .take(amount.limit())
            .mapTo(ArrayList()) { chapter ->
                DownloadTarget(
                    work = work,
                    chapter =
                        DownloadChapter(
                            path = chapter.path,
                            title = chapter.title,
                            scanlator = chapter.scanlator,
                            sourceOrder = chapter.sourceOrder,
                            dateUpload = chapter.dateUpload,
                            chapterNumber = chapter.chapterNumber,
                        ),
                )
            }
    }

    private suspend fun downloadable(key: WorkKey): Pair<DownloadWork, WorkChapters>? {
        val isLocal = key.sourceId == LocalSource.ID
        val name = if (isLocal) null else downloadSourceName(registry = sources, sourceId = key.sourceId)
        val chapters = name?.let { library.getWork(key) }

        return if (name == null || chapters == null) {
            null
        } else {
            DownloadWork(
                source = DownloadSource(id = key.sourceId, name = name),
                path = key.path,
                title = chapters.work.title,
            ) to chapters
        }
    }
}

private fun LibraryDownloadAmount.limit(): Int =
    when (this) {
        LibraryDownloadAmount.NEXT -> 1
        LibraryDownloadAmount.NEXT_FIVE -> NEXT_FEW
        LibraryDownloadAmount.UNREAD, LibraryDownloadAmount.ALL -> Int.MAX_VALUE
    }
