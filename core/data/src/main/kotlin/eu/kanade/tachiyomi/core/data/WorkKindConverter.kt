package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Work as WorkRow

/**
 * Changes a stored work's kind in place, so its id, chapters, read marks, history, tracking and highlights stay.
 * Categories belong to one kind, so each membership moves to the other kind's category of the same name, made when
 * missing. A work whose kind the user locked, or that sits in a merge, keeps its kind: a merge needs one kind.
 */
internal class WorkKindConverter(
    private val queries: LibraryQueries,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun unlockedWorks(
        sourceId: Long,
        kind: MediaKind,
    ): List<WorkKey> =
        queries
            .unlockedWorksOfSourceKind(source_id = sourceId, kind = kind.name)
            .executeAsList()
            .map { row -> WorkKey(sourceId = row.source_id, path = row.path) }

    fun convert(
        key: WorkKey,
        from: MediaKind,
        to: MediaKind,
    ): Boolean =
        queries.transactionWithResult {
            val work =
                queries
                    .workByKey(source_id = key.sourceId, path = key.path)
                    .executeAsOneOrNull()
                    ?.takeIf { row -> row.kind == from.name && from != to && isFree(row) }

            if (work != null) {
                moveCategories(workId = work.id, from = from, to = to)
                queries.updateWorkKind(kind = to.name, id = work.id)
            }

            work != null
        }

    /**
     * The user's pick of how to read a work: it is stored as [to] whatever its lock said, then locked, so the start
     * repair leaves it as picked. False when it is missing or part of a merge.
     */
    fun readAs(
        key: WorkKey,
        to: MediaKind,
    ): Boolean =
        queries.transactionWithResult {
            val work =
                queries
                    .workByKey(source_id = key.sourceId, path = key.path)
                    .executeAsOneOrNull()
                    ?.takeIf(::isUnmerged)

            if (work != null) {
                val from = MediaKind.valueOf(work.kind)

                if (from != to) {
                    moveCategories(workId = work.id, from = from, to = to)
                    queries.updateWorkKind(kind = to.name, id = work.id)
                }

                queries.updateWorkContentTypeLocked(content_type_locked = true, id = work.id)
            }

            work != null
        }

    private fun isFree(work: WorkRow): Boolean = !work.content_type_locked && isUnmerged(work)

    private fun isUnmerged(work: WorkRow): Boolean =
        queries.mergeCountOfMember(work_id = work.id).executeAsOne() == 0L &&
            queries.mergedMembers(merge_id = work.id).executeAsList().isEmpty()

    private fun moveCategories(
        workId: Long,
        from: MediaKind,
        to: MediaKind,
    ) {
        val memberships = queries.categoriesByWork(work_id = workId).executeAsList().filter { it.kind == from.name }

        for (membership in memberships) {
            val existing = targetCategory(name = membership.name, kind = to)
            val targetId =
                existing ?: createCategory(
                    name = membership.name,
                    kind = to,
                    flags = membership.flags,
                    mangaSort = membership.manga_sort,
                )
            // A new category keeps the work's place; in a category that already has works it goes last.
            val position =
                if (existing == null || membership.position == null) {
                    membership.position
                } else {
                    (queries.maxWorkCategoryPosition(category_id = targetId).executeAsOne().max_position ?: -1L) + 1
                }

            queries.insertWorkCategoryWithPosition(work_id = workId, category_id = targetId, position = position)
            queries.deleteWorkCategory(work_id = workId, category_id = membership.id)
        }
    }

    // Names are unique per kind ignoring case, as CategoryEditor checks them.
    private fun targetCategory(
        name: String,
        kind: MediaKind,
    ): Long? =
        queries
            .categories()
            .executeAsList()
            .firstOrNull { row -> row.kind == kind.name && row.name.equals(name, ignoreCase = true) }
            ?.id

    private fun createCategory(
        name: String,
        kind: MediaKind,
        flags: Long,
        mangaSort: String?,
    ): Long {
        val lastOrder =
            queries
                .categories()
                .executeAsList()
                .filter { row -> row.kind == kind.name }
                .maxOfOrNull { row -> row.sort_order }

        queries.insertCategory(
            name = name,
            kind = kind.name,
            sort_order = lastOrder?.plus(1) ?: 0L,
            flags = flags,
            manga_sort = mangaSort,
            parent_name = null,
            tracker_status = 0,
            update_interval = 0,
            date_added = now(),
            date_modified = now(),
        )

        return queries.categoryByNameKind(name = name, kind = kind.name).executeAsOne().id
    }
}
