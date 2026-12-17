package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.ChapterReadMark
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The library selection's bulk actions. Each one keeps what it changed until the next one, so the
 * snackbar's Undo can put it back.
 */
internal class LibraryBulkActions(
    editing: LibraryEditingRepository,
) {
    private val bulk = editing.bulk
    private var readMarks: List<ChapterReadMark> = emptyList()
    private var memberships = MembershipSnapshot()
    private var noticeId = 0L

    suspend fun markRead(
        keys: Set<WorkKey>,
        isRead: Boolean,
    ): LibraryNotice {
        readMarks = bulk.setWorksRead(keys = keys, read = isRead)

        return LibraryNotice.ReadMarked(id = ++noticeId, isRead = isRead)
    }

    suspend fun setCategories(
        keys: Set<WorkKey>,
        change: LibraryCategoryChange,
        movedTo: String?,
    ): LibraryNotice {
        memberships = bulk.setWorksCategories(keys = keys, added = change.added, removed = change.removed)

        return LibraryNotice.CategoriesSet(id = ++noticeId, movedTo = movedTo)
    }

    suspend fun undo(notice: LibraryNotice) {
        when (notice) {
            is LibraryNotice.ReadMarked -> {
                val marks = readMarks

                readMarks = emptyList()
                bulk.restoreChapterReads(marks)
            }

            is LibraryNotice.CategoriesSet -> {
                val snapshot = memberships

                memberships = MembershipSnapshot()
                bulk.restoreMemberships(snapshot)
            }
        }
    }
}
