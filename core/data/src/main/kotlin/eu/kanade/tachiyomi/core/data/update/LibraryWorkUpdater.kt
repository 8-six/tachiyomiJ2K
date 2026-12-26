package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.data.merge.MERGED_SOURCE_ID
import eu.kanade.tachiyomi.core.data.merge.MergedRefresh
import eu.kanade.tachiyomi.core.data.merge.MergedSource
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
    private val merged: MergedSource? = null,
) {
    suspend fun updateChapters(
        work: LibraryUpdateWork,
        collector: LibraryUpdateCollector,
        isRefreshingCovers: Boolean,
    ) {
        val (chapters, result) = fetchAndSync(work) ?: return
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
                    chapterNumbers = added.map { chapter -> chapter.chapterNumber },
                )
            }

        collector.synced(work = work, chapters = newChapters, removedPaths = result.removed)

        // J2K asks the trackers about a work with new chapters before it downloads them, since the tracker may
        // already be past them; the downloads, which run after the update, skip chapters that end up read.
        if (newChapters != null) tracking.syncProgress(work.key)

        // J2K refreshes the details of the works that got new chapters when covers are refreshed too.
        if (isRefreshingCovers && newChapters != null) updateDetails(work)
    }

    // A merged work refreshes its members and writes them with the merge in one transaction; any other work is
    // fetched, then written. Null when nothing was written.
    private suspend fun fetchAndSync(work: LibraryUpdateWork): MergedRefresh? =
        if (merged != null && work.key.sourceId == MERGED_SOURCE_ID) {
            merged.refresh(mergeKey = work.key, fetchedAt = clock())
        } else {
            val chapters = source.chapters(work.key)

            // J2K leaves a work alone when its source lists no chapters, rather than deleting them all.
            if (chapters.isEmpty()) {
                null
            } else {
                currentCoroutineContext().ensureActive()

                // A started write is short and lands whole, so it finishes and gets recorded even if the run stops.
                withContext(NonCancellable) {
                    chapterSync.syncChapters(key = work.key, chapters = chapters, fetchedAt = clock())
                }?.let { result -> MergedRefresh(chapters = chapters, result = result) }
            }
        }

    /** The cover always follows the source here, as J2K's details refresh copies the source's thumbnail. */
    suspend fun updateDetails(work: LibraryUpdateWork) {
        val details = source.details(work.key)

        currentCoroutineContext().ensureActive()
        withContext(NonCancellable) {
            chapterSync.updateDetails(key = work.key, details = details, refreshCover = true)
        }
    }

    /** A source that sends no cover leaves the stored one, as a details refresh does. */
    suspend fun updateCover(work: LibraryUpdateWork) {
        val cover = source.details(work.key).thumbnailUrl?.takeIf { url -> url.isNotBlank() } ?: return

        currentCoroutineContext().ensureActive()
        withContext(NonCancellable) {
            chapterSync.updateCover(key = work.key, thumbnailUrl = cover)
        }
    }
}
