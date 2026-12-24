package eu.kanade.tachiyomi.data.library.update

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.shouldDownloadNewChapters
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters

/**
 * The new chapters to queue under J2K's Download new chapters rules: a library work in an included category (any,
 * when none is included) and in no excluded one, where a work without a category counts as the default one. Each work
 * queues oldest first, without the chapters already read (a tracker sync may have marked them) or filtered out.
 * [entries] is the library after the update, one entry per category of a work; they only count chapters, so
 * [chaptersOf] reads those of each work that is wanted. [downloadWork] is null for a work that cannot be downloaded,
 * such as a local one.
 */
internal suspend fun newChapterTargets(
    updates: List<LibraryUpdateNewChapters>,
    entries: List<LibraryEntry>,
    categories: NewChapterCategories,
    downloadWork: (LibraryEntry) -> DownloadWork?,
    chaptersOf: suspend (WorkKey) -> List<Chapter>,
): List<DownloadTarget> {
    val entriesByKey = entries.groupBy { entry -> entry.key }

    return updates.flatMap { update ->
        val workEntries = entriesByKey[update.work.key].orEmpty()
        val entry = workEntries.firstOrNull()
        val work = entry?.let(downloadWork)
        val isWanted =
            shouldDownloadNewChapters(
                isFavorite = workEntries.any { found -> found.work.isFavorite },
                downloadNewChapters = true,
                includedCategoryIds = categories.includedIds,
                excludedCategoryIds = categories.excludedIds,
                workCategoryIds = workEntries.mapNotNullTo(mutableSetOf()) { found -> found.details.category?.id },
            )

        if (entry == null || work == null || !isWanted) {
            emptyList()
        } else {
            targets(work = work, chapters = chaptersOf(entry.key), newPaths = update.chapterPaths.toSet())
        }
    }
}

private fun targets(
    work: DownloadWork,
    chapters: List<Chapter>,
    newPaths: Set<String>,
): List<DownloadTarget> =
    chapters
        .asSequence()
        .filter { chapter -> chapter.path in newPaths && !chapter.isRead && !chapter.isBlacklisted }
        .sortedByDescending { chapter -> chapter.sourceOrder }
        .mapTo(ArrayList()) { chapter -> DownloadTarget(work = work, chapter = chapter.toDownloadChapter()) }

internal fun Chapter.toDownloadChapter(): DownloadChapter =
    DownloadChapter(
        path = path,
        title = title,
        scanlator = scanlator,
        sourceOrder = sourceOrder,
        dateUpload = dateUpload,
        chapterNumber = chapterNumber,
    )
