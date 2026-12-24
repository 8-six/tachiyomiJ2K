package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.Work

/** J2K's MergeManager.unmerge and the deletion of a merged work, as row writes; the caller runs it in a transaction. */
internal class MergeUndo(
    private val queries: LibraryQueries,
) {
    /** Puts the info member (or the first) back in the library in [merge]'s place; null when [merge] has no members. */
    fun restorePrimary(merge: Work): Work? {
        val rows = queries.mergedMembers(merge.id).executeAsList()
        val info = rows.firstOrNull { row -> row.is_info } ?: rows.firstOrNull()
        val primary =
            info?.let { row ->
                queries.workByKey(source_id = row.member_source_id, path = row.member_path).executeAsOne()
            }

        if (primary != null) {
            putBack(merge = merge, member = primary)
            queries.copyTracking(fromId = merge.id, toId = primary.id)
        }

        return primary
    }

    /** Puts the members other than [primary] in the library too; returns them. */
    fun restoreOthers(
        merge: Work,
        primary: Work,
    ): List<Work> =
        members(merge)
            .filter { member -> member.id != primary.id }
            .onEach { member -> putBack(merge = merge, member = member) }

    /**
     * Deletes [merge] with its chapters and history, and the members that only lived for it. The one with [keptId]
     * stays even out of the library: it is about to be opened.
     */
    fun deleteMerge(
        merge: Work,
        keptId: Long? = null,
    ) {
        val members = members(merge)

        queries.deleteMergedMembersForMerge(merge.id)
        deleteWork(merge)
        members.filter { member -> member.id != keptId }.forEach(::deleteIfOrphan)
    }

    /** The works [merge] is made of, in priority order. */
    fun members(merge: Work): List<Work> =
        queries.mergedMembers(merge.id).executeAsList().mapNotNull { row ->
            queries.workByKey(source_id = row.member_source_id, path = row.member_path).executeAsOneOrNull()
        }

    fun deleteIfOrphan(work: Work) {
        val isMember = queries.mergeCountOfMember(work.id).executeAsOne() > 0

        if (!work.favorite && !isMember) deleteWork(work)
    }

    // In the library as [merge] is: its favourite, its categories, and its date where the member has none.
    private fun putBack(
        merge: Work,
        member: Work,
    ) {
        if (merge.favorite) {
            queries.updateWorkFavorite(favorite = true, id = member.id)

            if (member.date_added == 0L) queries.updateWorkDateAdded(date_added = merge.date_added, id = member.id)
        }

        queries.categoriesByWork(merge.id).executeAsList().forEach { category ->
            queries.insertWorkCategory(work_id = member.id, category_id = category.id)
        }
    }

    // Foreign keys cascade the rest; history and chapters go explicitly in case they are off.
    private fun deleteWork(work: Work) {
        queries.deleteWorkHistory(work.id)
        queries.deleteChaptersOfWork(work.id)
        queries.deleteWorkById(work.id)
    }
}
