package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey

/** J2K's library "Move to categories" over many works at once. */
internal class CategoryAssigner(
    private val queries: LibraryQueries,
) {
    /**
     * Puts each of [keys] into [added] and takes it out of [removed], each only where the category is of
     * the work's kind; a category in both ends up added. Returns what the changed works held before.
     */
    fun assign(
        keys: Collection<WorkKey>,
        added: Set<CategoryKey>,
        removed: Set<CategoryKey>,
    ): MembershipSnapshot =
        queries.transactionWithResult {
            val addedRows = added.mapNotNull { key -> queries.findCategory(key) }
            val removedRows = removed.mapNotNull { key -> queries.findCategory(key) }
            val before = mutableMapOf<WorkKey, List<WorkMembership>>()

            for (key in keys.distinct()) {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) {
                    val held = memberships(work.id)

                    removedRows.filter { row -> row.kind == work.kind }.forEach { row ->
                        queries.deleteWorkCategory(work_id = work.id, category_id = row.id)
                    }

                    addedRows.filter { row -> row.kind == work.kind }.forEach { row ->
                        queries.insertWorkCategory(work_id = work.id, category_id = row.id)
                    }

                    if (memberships(work.id) != held) before[key] = held
                }
            }

            MembershipSnapshot(memberships = before)
        }

    /** Puts each work back in the categories [snapshot] recorded; categories gone since then are skipped. */
    fun restore(snapshot: MembershipSnapshot) {
        queries.transaction { queries.restoreMemberships(snapshot) }
    }

    private fun memberships(workId: Long): List<WorkMembership> = queries.membershipsOf(workId)
}

/** The categories work [workId] sits in, with its manual position in each. */
internal fun LibraryQueries.membershipsOf(workId: Long): List<WorkMembership> =
    categoriesByWork(workId).executeAsList().map { row ->
        WorkMembership(
            category = CategoryKey(kind = MediaKind.valueOf(row.kind), name = row.name),
            position = row.position,
        )
    }

/** Replaces each recorded work's categories with the ones [snapshot] kept; call inside a transaction. */
internal fun LibraryQueries.restoreMemberships(snapshot: MembershipSnapshot) {
    snapshot.memberships.forEach { (key, held) ->
        val work = workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

        if (work != null) {
            deleteWorkMemberships(work_id = work.id)

            for (membership in held) {
                findCategory(membership.category)?.let { row ->
                    insertWorkCategoryWithPosition(
                        work_id = work.id,
                        category_id = row.id,
                        position = membership.position,
                    )
                }
            }
        }
    }
}
