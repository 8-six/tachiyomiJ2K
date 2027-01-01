package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.core.data.update.DownloadRenames
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadChapterMove
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.domain.library.update.ChapterRename

/** J2K's `renameMangaFolder` and `renameChapter`, for a source that renames what is already downloaded. */
class AppDownloadRenames(
    private val manager: DownloadManager,
    private val sourceNames: (Long) -> String?,
) : DownloadRenames {
    override suspend fun renameWork(
        key: WorkKey,
        oldTitle: String,
        title: String,
    ) {
        downloadWork(key = key, title = oldTitle)?.let { work -> manager.renameWork(work = work, title = title) }
    }

    override suspend fun renameChapters(
        key: WorkKey,
        workTitle: String,
        chapters: List<ChapterRename>,
    ) {
        downloadWork(key = key, title = workTitle)?.let { work ->
            manager.renameChapters(work = work, chapters = chapters.map { chapter -> chapter.toMove() })
        }
    }

    private fun downloadWork(
        key: WorkKey,
        title: String,
    ): DownloadWork? =
        sourceNames(key.sourceId)?.let { name ->
            DownloadWork(source = DownloadSource(id = key.sourceId, name = name), path = key.path, title = title)
        }
}

private fun ChapterRename.toMove(): DownloadChapterMove =
    DownloadChapterMove(
        source = DownloadChapter(path = path, title = oldTitle, scanlator = oldScanlator),
        destination = DownloadChapter(path = path, title = title, scanlator = scanlator),
    )
