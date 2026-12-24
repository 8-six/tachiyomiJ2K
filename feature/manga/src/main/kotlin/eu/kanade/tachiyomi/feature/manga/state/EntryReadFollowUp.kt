package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey

/** What comes after chapters are marked read: the trackers hear of it, and their downloads may go. */
internal class EntryReadFollowUp(
    private val key: WorkKey,
    private val services: EntryServices,
) {
    // J2K's "Remove after marked as read" deletes the downloads of chapters marked read, keeping bookmarked ones
    // unless "Remove bookmarked chapters" is on.
    suspend fun run(
        chapters: List<Chapter>,
        downloads: Map<String, EntryChapterDownload>,
    ) {
        val preferences = services.preferences

        services.tracking.chaptersMarkedRead(key = key, chapterPaths = chapters.map { chapter -> chapter.path })

        if (!preferences.removeAfterMarkedAsRead().get()) return

        val isRemovingBookmarked = preferences.removeBookmarkedChapters().get()
        val removable =
            chapters.filter { chapter ->
                downloads[chapter.path]?.status == EntryDownloadStatus.DOWNLOADED &&
                    (isRemovingBookmarked || !chapter.isBookmarked)
            }

        if (removable.isNotEmpty()) {
            services.downloads.run(
                key = key,
                chapterPaths = removable.map { chapter -> chapter.path },
                action = EntryDownloadAction.DELETE,
            )
        }
    }
}
