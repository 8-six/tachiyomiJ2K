package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.data.ChapterReadMark
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * The library selection's bulk actions. Each one keeps what it changed until the next one, so the
 * snackbar's Undo can put it back.
 */
internal class LibraryBulkActions(
    private val editing: LibraryEditingRepository,
) {
    private var readMarks: List<ChapterReadMark> = emptyList()
    private var noticeId = 0L

    suspend fun markRead(
        keys: Set<WorkKey>,
        isRead: Boolean,
    ): LibraryNotice {
        readMarks = editing.bulk.setWorksRead(keys = keys, read = isRead)

        return LibraryNotice.ReadMarked(id = ++noticeId, isRead = isRead)
    }

    suspend fun undo(notice: LibraryNotice) {
        when (notice) {
            is LibraryNotice.ReadMarked -> {
                val marks = readMarks

                readMarks = emptyList()
                editing.bulk.restoreChapterReads(marks)
            }
        }
    }
}
