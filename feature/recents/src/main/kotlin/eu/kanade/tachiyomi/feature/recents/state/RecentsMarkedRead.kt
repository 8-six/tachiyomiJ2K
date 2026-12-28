package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import kotlinx.coroutines.flow.first

/** Marks the chapters of [event], and removes the downloads that J2K removes with it. */
internal suspend fun RecentsDownloads.changeRead(
    event: RecentsEvent.ReadChanged,
    library: LibraryRepository,
    preferences: Preferences,
) {
    for (path in event.chapterPaths) {
        library.setChapterRead(key = event.work, chapterPath = path, read = event.isRead)

        if (event.isRead) {
            removeDownloadAfterMarkedRead(
                library = library,
                preferences = preferences,
                key = event.work,
                chapterPath = path,
            )
        }
    }
}

// J2K's "Remove after marked as read": a downloaded chapter marked read goes, except a bookmarked one while
// "Remove bookmarked chapters" is off.
private suspend fun RecentsDownloads.removeDownloadAfterMarkedRead(
    library: LibraryRepository,
    preferences: Preferences,
    key: WorkKey,
    chapterPath: String,
) {
    val chapter =
        library
            .getWork(key)
            ?.chapters
            .orEmpty()
            .firstOrNull { stored -> stored.path == chapterPath }

    val isRemoveNeeded =
        chapter != null &&
            preferences.removeAfterMarkedAsRead().get() &&
            (!chapter.isBookmarked || preferences.removeBookmarkedChapters().get())

    if (isRemoveNeeded) {
        val requested = RecentsDownloadChapter(work = key, chapterPath = chapterPath)
        val state = states(setOf(requested)).first()[requested]

        if (state?.status == ChapterDownloadStatus.DOWNLOADED) {
            run(RecentsDownloadRequest(chapter = requested, action = ChapterDownloadAction.DELETE))
        }
    }
}
