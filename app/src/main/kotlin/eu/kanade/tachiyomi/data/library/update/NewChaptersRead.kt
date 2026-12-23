package eu.kanade.tachiyomi.data.library.update

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import kotlinx.coroutines.flow.first

/**
 * J2K's "Mark as read" of a new chapter notification: the chapters become read, trackers follow "Update tracking when
 * marked as read", and "Remove after marked as read" deletes their downloads.
 */
@Inject
class NewChaptersRead(
    private val library: LibraryRepository,
    private val chapters: ChapterRepository,
    private val tracking: TrackProgressSync,
    private val downloads: RecentsDownloads,
    private val preferences: Preferences,
) {
    suspend fun markRead(
        key: WorkKey,
        paths: List<String>,
    ) {
        chapters.setChaptersRead(key = key, paths = paths, isRead = true)
        tracking.chaptersMarkedRead(key = key, chapterPaths = paths)

        if (preferences.removeAfterMarkedAsRead().get()) removeDownloads(key = key, paths = paths.toSet())
    }

    private suspend fun removeDownloads(
        key: WorkKey,
        paths: Set<String>,
    ) {
        val isRemovingBookmarked = preferences.removeBookmarkedChapters().get()
        val stored = library.getWork(key)?.chapters ?: return
        val removable =
            stored
                .filter { chapter -> chapter.path in paths && (isRemovingBookmarked || !chapter.isBookmarked) }
                .map { chapter -> RecentsDownloadChapter(work = key, chapterPath = chapter.path) }

        if (removable.isEmpty()) return

        val states = downloads.states(removable.toSet()).first()

        removable
            .filter { chapter -> states[chapter]?.status == RecentsDownloadStatus.DOWNLOADED }
            .forEach { chapter ->
                downloads.run(RecentsDownloadRequest(chapter = chapter, action = RecentsDownloadAction.DELETE))
            }
    }
}
