package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.ChapterReadMark
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.WorkBulkEdit
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.CategoryChange
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/**
 * The library selection's bulk actions. The last one keeps its undo until its snackbar goes; then,
 * or when the next action starts, it settles, which is when "Remove" deletes the downloads and a
 * read mark reaches the trackers.
 */
internal class LibraryBulkActions(
    private val editing: LibraryEditingRepository,
    private val downloads: LibraryDownloads,
    private val tracking: TrackProgressSync,
) {
    private val bulk = editing.bulk
    private var noticeId = 0L
    private var pending: Pending? = null

    suspend fun markRead(
        keys: Set<WorkKey>,
        isRead: Boolean,
    ): LibraryNotice {
        settle()
        val marks = bulk.setWorksRead(keys = keys, read = isRead)
        val tracked = if (isRead) marks else emptyList()

        return post(
            notice = LibraryNotice.ReadMarked(id = ++noticeId, isRead = isRead),
            settle = { track(tracked) },
            detach = { track(tracked) },
            undo = { bulk.restoreChapterReads(marks) },
        )
    }

    suspend fun setCategories(
        keys: Set<WorkKey>,
        change: CategoryChange,
        movedTo: String?,
    ): LibraryNotice {
        settle()
        val snapshot = editing.shared.assign(keys = keys, added = change.added, removed = change.removed)

        return post(LibraryNotice.CategoriesSet(id = ++noticeId, movedTo = movedTo)) {
            bulk.restoreMemberships(snapshot)
        }
    }

    /** J2K's "Remove": downloads always go, after the snackbar when the works also leave the library. */
    suspend fun remove(
        keys: Set<WorkKey>,
        isFromLibrary: Boolean,
    ): LibraryNotice {
        settle()

        return if (isFromLibrary) {
            val snapshot = bulk.removeWorks(keys)

            post(
                notice = LibraryNotice.Removed(id = ++noticeId),
                settle = { downloads.deleteDownloads(keys) },
                detach = { downloads.deleteDownloadsDetached(keys) },
                undo = { bulk.restoreWorks(snapshot) },
            )
        } else {
            downloads.deleteDownloads(keys)
            LibraryNotice.DownloadsDeleted(id = ++noticeId)
        }
    }

    /** J2K's bulk edit of status, series type and tags; [sourceNames] tells the works' series types apart. */
    suspend fun edit(
        keys: Set<WorkKey>,
        edit: WorkBulkEdit,
        sourceNames: Map<Long, String>,
    ): LibraryNotice {
        settle()
        val snapshot = bulk.editWorks(keys = keys, edit = edit, sourceNames = sourceNames)

        return post(LibraryNotice.WorksEdited(id = ++noticeId)) { bulk.restoreWorkEdits(snapshot) }
    }

    suspend fun download(
        keys: Set<WorkKey>,
        amount: LibraryDownloadAmount,
    ): LibraryNotice {
        settle()

        return LibraryNotice.DownloadsQueued(id = ++noticeId, count = downloads.download(keys = keys, amount = amount))
    }

    suspend fun undo(notice: LibraryNotice) {
        val shown = pending?.takeIf { action -> action.id == notice.id } ?: return

        pending = null
        shown.undo()
    }

    suspend fun dismiss(notice: LibraryNotice) {
        if (pending?.id == notice.id) settle()
    }

    /**
     * The screen is going with a snackbar still up: J2K settles a dismissed snackbar, so the pending
     * action keeps its effect and a removal still deletes its downloads, off the closing scope.
     */
    fun close() {
        val shown = pending ?: return

        pending = null
        shown.detach()
    }

    private suspend fun settle() {
        val shown = pending ?: return

        pending = null
        shown.settle()
    }

    private fun track(marks: List<ChapterReadMark>) {
        marks
            .groupBy(keySelector = { mark -> mark.work }, valueTransform = { mark -> mark.path })
            .forEach { (key, paths) -> tracking.chaptersMarkedRead(key = key, chapterPaths = paths) }
    }

    private fun post(
        notice: LibraryNotice,
        settle: suspend () -> Unit = {},
        detach: () -> Unit = {},
        undo: suspend () -> Unit,
    ): LibraryNotice {
        pending = Pending(id = notice.id, undo = undo, settle = settle, detach = detach)

        return notice
    }

    private data class Pending(
        val id: Long,
        val undo: suspend () -> Unit,
        val settle: suspend () -> Unit,
        val detach: () -> Unit,
    )
}
