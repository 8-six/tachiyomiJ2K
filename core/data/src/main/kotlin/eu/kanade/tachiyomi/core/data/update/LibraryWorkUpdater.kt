package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Fetches and writes one work; a failure throws and the caller records it. */
internal class LibraryWorkUpdater(
    private val source: LibraryUpdateSource,
    private val chapterSync: LibraryChapterSync,
    private val tracking: LibraryTrackSync,
    private val clock: () -> Long,
) {
    suspend fun updateChapters(
        work: LibraryUpdateWork,
        collector: LibraryUpdateCollector,
        isRefreshingCovers: Boolean,
    ) {
        val chapters = source.chapters(work.key)

        // J2K leaves a work alone when its source lists no chapters, rather than deleting them all.
        if (chapters.isEmpty()) return

        currentCoroutineContext().ensureActive()

        // A started write is short and lands whole, so it finishes and gets recorded even if the run stops now.
        val result =
            withContext(NonCancellable) {
                chapterSync.syncChapters(key = work.key, chapters = chapters, fetchedAt = clock())
            } ?: return
        val addedPaths = result.added.toSet()
        val added = chapters.filter { chapter -> chapter.path in addedPaths }
        val newChapters =
            if (added.isEmpty()) {
                null
            } else {
                LibraryUpdateNewChapters(
                    work = work,
                    chapterPaths = added.map { chapter -> chapter.path },
                    chapterTitles = added.map { chapter -> chapter.title },
                )
            }

        collector.synced(work = work, chapters = newChapters, removedPaths = result.removed)

        // J2K asks the trackers about a work with new chapters before it downloads them, since the tracker may
        // already be past them; the downloads, which run after the update, skip chapters that end up read.
        if (newChapters != null) tracking.syncProgress(work.key)

        // J2K refreshes the details of the works that got new chapters when covers are refreshed too.
        if (isRefreshingCovers && newChapters != null) updateDetails(work)
    }

    /** The cover always follows the source here, as J2K's details refresh copies the source's thumbnail. */
    suspend fun updateDetails(work: LibraryUpdateWork) {
        val details = source.details(work.key)

        currentCoroutineContext().ensureActive()
        withContext(NonCancellable) {
            chapterSync.updateDetails(key = work.key, details = details, refreshCover = true)
        }
    }
}
