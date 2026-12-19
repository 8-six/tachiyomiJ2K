package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey

/** J2K's library "Mark as read" and "Mark as unread" over whole works. */
internal class ReadMarker(
    private val queries: LibraryQueries,
) {
    /** Marks every chapter of [keys]; returns what each changed chapter held before, for undo. */
    fun markWorks(
        keys: Collection<WorkKey>,
        read: Boolean,
    ): List<ChapterReadMark> =
        queries.transactionWithResult {
            keys.distinct().flatMap { key ->
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    emptyList()
                } else {
                    val changed =
                        queries
                            .chapters(work.id)
                            .executeAsList()
                            .filter { chapter -> chapter.read != read }
                            .map { chapter ->
                                ChapterReadMark(
                                    work = key,
                                    path = chapter.path,
                                    position = chapter.position,
                                    isRead = chapter.read,
                                )
                            }

                    if (changed.isNotEmpty()) queries.setWorkChaptersRead(read = read, work_id = work.id)
                    changed
                }
            }
        }

    /** Puts each chapter back as [marks] recorded it; chapters gone since then are skipped. */
    fun restore(marks: List<ChapterReadMark>) {
        queries.transaction {
            marks.groupBy { mark -> mark.work }.forEach { (key, workMarks) ->
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) {
                    for (mark in workMarks) {
                        queries.saveProgress(
                            position = mark.position,
                            read = mark.isRead,
                            work_id = work.id,
                            path = mark.path,
                        )
                    }
                }
            }
        }
    }
}
