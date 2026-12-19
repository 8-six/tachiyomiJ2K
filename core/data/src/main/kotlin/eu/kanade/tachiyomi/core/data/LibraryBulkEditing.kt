package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** J2K's library selection actions over many works; each result undoes its change. */
class LibraryBulkEditing internal constructor(
    queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val readMarker = ReadMarker(queries)
    private val categoryAssigner = CategoryAssigner(queries)
    private val remover = LibraryRemover(queries)
    private val editor = WorkBulkEditor(queries)

    /** Marks every chapter of [keys] read or unread; the result undoes it through [restoreChapterReads]. */
    suspend fun setWorksRead(
        keys: Collection<WorkKey>,
        read: Boolean,
    ): List<ChapterReadMark> =
        withContext(ioDispatcher) {
            readMarker.markWorks(keys = keys, read = read)
        }

    suspend fun restoreChapterReads(marks: List<ChapterReadMark>) {
        withContext(ioDispatcher) {
            readMarker.restore(marks)
        }
    }

    /** Adds [keys] to [added] and takes them out of [removed]; the result undoes it through [restoreMemberships]. */
    suspend fun setWorksCategories(
        keys: Collection<WorkKey>,
        added: Set<CategoryKey>,
        removed: Set<CategoryKey>,
    ): MembershipSnapshot =
        withContext(ioDispatcher) {
            categoryAssigner.assign(keys = keys, added = added, removed = removed)
        }

    suspend fun restoreMemberships(snapshot: MembershipSnapshot) {
        withContext(ioDispatcher) {
            categoryAssigner.restore(snapshot)
        }
    }

    /** Takes [keys] out of the library; the result undoes it through [restoreWorks]. */
    suspend fun removeWorks(keys: Collection<WorkKey>): MembershipSnapshot =
        withContext(ioDispatcher) {
            remover.remove(keys)
        }

    suspend fun restoreWorks(snapshot: MembershipSnapshot) {
        withContext(ioDispatcher) {
            remover.restore(snapshot)
        }
    }

    /** What [keys] share for J2K's bulk edit dialog; [sourceNames] by source id tells their series types apart. */
    suspend fun editState(
        keys: Collection<WorkKey>,
        sourceNames: Map<Long, String> = emptyMap(),
    ): WorkBulkEditState =
        withContext(ioDispatcher) {
            editor.state(keys = keys, sourceNames = sourceNames)
        }

    /** Applies [edit] to [keys] in one transaction; the result undoes it through [restoreWorkEdits]. */
    suspend fun editWorks(
        keys: Collection<WorkKey>,
        edit: WorkBulkEdit,
        sourceNames: Map<Long, String> = emptyMap(),
    ): WorkEditSnapshot =
        withContext(ioDispatcher) {
            editor.edit(keys = keys, edit = edit, sourceNames = sourceNames)
        }

    suspend fun restoreWorkEdits(snapshot: WorkEditSnapshot) {
        withContext(ioDispatcher) {
            editor.restore(snapshot)
        }
    }
}
