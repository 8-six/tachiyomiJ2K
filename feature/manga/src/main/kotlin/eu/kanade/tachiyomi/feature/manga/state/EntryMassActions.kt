package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

private const val NEXT_FIVE = 5

/**
 * J2K's `downloadChapters(choice)`, `massDeleteChapters(choice)` and "Mark all as read/unread". Downloads and marks
 * take the chapters the list shows; removals take every chapter of the work, as J2K's `allChapters` does.
 */
internal class EntryMassActions(
    private val key: WorkKey,
    private val services: EntryServices,
    private val chapterActions: EntryChapterActions,
) {
    suspend fun run(
        action: EntryMassAction,
        state: EntryUiState,
    ) {
        val source = state.source ?: return

        when (action) {
            EntryMassAction.MARK_ALL_READ, EntryMassAction.MARK_ALL_UNREAD -> {
                chapterActions.markShown(state = state, isRead = action == EntryMassAction.MARK_ALL_READ)
            }

            EntryMassAction.DOWNLOAD_NEXT,
            EntryMassAction.DOWNLOAD_NEXT_5,
            EntryMassAction.DOWNLOAD_UNREAD,
            EntryMassAction.DOWNLOAD_ALL,
            -> {
                download(toDownload(action = action, source = source, downloads = state.downloads))
            }

            EntryMassAction.REMOVE_ALL, EntryMassAction.REMOVE_NON_BOOKMARKED, EntryMassAction.REMOVE_READ -> {
                remove(toRemove(action = action, chapters = source.entry.chapters, downloads = state.downloads))
            }
        }
    }

    private fun toDownload(
        action: EntryMassAction,
        source: EntrySource,
        downloads: Map<String, ChapterDownload>,
    ): List<Chapter> {
        val waiting =
            visibleChapters(source = source, downloads = downloads).filter { chapter ->
                downloads.statusOf(chapter) == ChapterDownloadStatus.NOT_DOWNLOADED
            }

        return when (action) {
            EntryMassAction.DOWNLOAD_NEXT -> nextUnread(source = source, waiting = waiting).take(1)

            EntryMassAction.DOWNLOAD_NEXT_5 -> nextUnread(source = source, waiting = waiting).take(NEXT_FIVE)

            EntryMassAction.DOWNLOAD_UNREAD -> waiting.filter { chapter -> !chapter.isRead }

            EntryMassAction.DOWNLOAD_ALL -> waiting

            EntryMassAction.REMOVE_ALL,
            EntryMassAction.REMOVE_NON_BOOKMARKED,
            EntryMassAction.REMOVE_READ,
            EntryMassAction.MARK_ALL_READ,
            EntryMassAction.MARK_ALL_UNREAD,
            -> emptyList()
        }
    }

    private fun toRemove(
        action: EntryMassAction,
        chapters: List<Chapter>,
        downloads: Map<String, ChapterDownload>,
    ): List<Chapter> {
        val downloaded = chapters.filter { chapter -> downloads.statusOf(chapter) == ChapterDownloadStatus.DOWNLOADED }

        return when (action) {
            EntryMassAction.REMOVE_NON_BOOKMARKED -> downloaded.filter { chapter -> !chapter.isBookmarked }

            EntryMassAction.REMOVE_READ -> downloaded.filter { chapter -> chapter.isRead }

            EntryMassAction.REMOVE_ALL -> downloaded

            EntryMassAction.DOWNLOAD_NEXT,
            EntryMassAction.DOWNLOAD_NEXT_5,
            EntryMassAction.DOWNLOAD_UNREAD,
            EntryMassAction.DOWNLOAD_ALL,
            EntryMassAction.MARK_ALL_READ,
            EntryMassAction.MARK_ALL_UNREAD,
            -> emptyList()
        }
    }

    // J2K's `getUnreadChaptersSorted`: unread chapters not yet downloaded, one per name, in reading order.
    private fun nextUnread(
        source: EntrySource,
        waiting: List<Chapter>,
    ): List<Chapter> {
        val sort = ChapterFlags.settings(flags = source.chapterFlags, defaults = source.defaults).sort

        return waiting
            .asSequence()
            .filter { chapter -> !chapter.isRead }
            .distinctBy { chapter -> chapter.title }
            .sortedWith(ChapterListing.comparator(sort = sort, isDescending = false))
            .toList()
    }

    private suspend fun download(chapters: List<Chapter>) {
        if (chapters.isEmpty()) return

        services.downloads.run(
            key = key,
            chapterPaths = chapters.map { chapter -> chapter.path },
            action = ChapterDownloadAction.DOWNLOAD,
        )
    }

    private suspend fun remove(chapters: List<Chapter>) {
        if (chapters.isEmpty()) return

        services.downloads.run(
            key = key,
            chapterPaths = chapters.map { chapter -> chapter.path },
            action = ChapterDownloadAction.DELETE,
        )
    }
}

private fun Map<String, ChapterDownload>.statusOf(chapter: Chapter): ChapterDownloadStatus =
    this[chapter.path]?.status ?: ChapterDownloadStatus.NOT_DOWNLOADED
