package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind

internal class CategoryEditor(
    private val queries: LibraryQueries,
    private val now: () -> Long = System::currentTimeMillis,
) {
    fun createCategory(
        name: String,
        kind: MediaKind,
    ): Boolean {
        if (name.isBlank()) return false

        return queries.transactionWithResult {
            if (isNameTaken(kind = kind, name = name)) {
                false
            } else {
                queries.insertCategory(
                    name = name,
                    kind = kind.name,
                    sort_order = nextSortOrder(kind = kind),
                    flags = 0,
                    manga_sort = null,
                    parent_name = null,
                    tracker_status = 0,
                    update_interval = 0,
                    date_added = now(),
                    date_modified = now(),
                )
                true
            }
        }
    }

    fun renameCategory(
        key: CategoryKey,
        newName: String,
    ): Boolean {
        if (newName.isBlank()) return false

        return queries.transactionWithResult {
            val existing = queries.findCategory(key)
            val hasNameConflict = isNameTaken(kind = key.kind, name = newName, exceptId = existing?.id)

            if (existing == null || hasNameConflict) {
                false
            } else {
                queries.renameCategory(name = newName, date_modified = now(), id = existing.id)
                // Children point at their parent by name.
                queries.renameCategoryParent(new_name = newName, kind = key.kind.name, old_name = existing.name)
                true
            }
        }
    }

    /**
     * J2K's parent, smart status and update schedule of a category. A parent that is the category itself or one of
     * its descendants would make a cycle, so it is refused.
     */
    fun setCategoryDetails(
        key: CategoryKey,
        details: CategoryDetails,
    ): Boolean =
        queries.transactionWithResult {
            val rows = queries.categories().executeAsList().filter { row -> row.kind == key.kind.name }
            val existing = rows.firstOrNull { row -> row.name == key.name }
            val parent = details.parentName

            when {
                existing == null -> {
                    false
                }

                parent != null && (parent == key.name || parent in descendantsOf(key.name, rows)) -> {
                    false
                }

                parent != null && rows.none { row -> row.name == parent } -> {
                    false
                }

                else -> {
                    queries.updateCategoryDetails(
                        parent_name = parent,
                        tracker_status = details.trackerStatus.toLong(),
                        update_interval = details.updateInterval.toLong(),
                        date_modified = now(),
                        id = existing.id,
                    )
                    true
                }
            }
        }

    fun removeCategory(key: CategoryKey): RemovedCategory? =
        queries.transactionWithResult {
            queries.findCategory(key)?.let { existing ->
                val members =
                    queries
                        .categoryMembers(category_id = existing.id)
                        .executeAsList()
                        .map { CategoryMember(workId = it.work_id, position = it.position) }

                val children =
                    queries
                        .categories()
                        .executeAsList()
                        .filter { row -> row.kind == existing.kind && row.parent_name == existing.name }
                        .map { row -> row.id }

                queries.deleteCategoryMemberships(category_id = existing.id)
                queries.deleteCategory(id = existing.id)
                // Its subcategories move to the top level, so a later category of the same name doesn't adopt them.
                queries.renameCategoryParent(new_name = null, kind = existing.kind, old_name = existing.name)
                RemovedCategory(row = existing, members = members, childIds = children)
            }
        }

    /** Puts a deleted category back with its id, order and works; false when the name is taken again. */
    fun restoreCategory(removed: RemovedCategory): Boolean =
        queries.transactionWithResult {
            val isTaken = isNameTaken(kind = removed.key.kind, name = removed.row.name)

            if (!isTaken) insertRemoved(removed)
            !isTaken
        }

    // Names are unique per kind ignoring case, as J2K checks them; a row may still change its own casing.
    private fun isNameTaken(
        kind: MediaKind,
        name: String,
        exceptId: Long? = null,
    ): Boolean =
        queries
            .categories()
            .executeAsList()
            .any { row -> row.kind == kind.name && row.id != exceptId && row.name.equals(name, ignoreCase = true) }

    private fun insertRemoved(removed: RemovedCategory) {
        val row = removed.row

        queries.restoreCategoryRow(
            id = row.id,
            name = row.name,
            kind = row.kind,
            sort_order = row.sort_order,
            flags = row.flags,
            manga_sort = row.manga_sort,
            parent_name = row.parent_name,
            tracker_status = row.tracker_status,
            update_interval = row.update_interval,
            update_last_run = row.update_last_run,
            date_added = row.date_added,
            date_modified = row.date_modified,
        )

        for (member in removed.members) {
            queries.insertWorkCategoryWithPosition(
                work_id = member.workId,
                category_id = row.id,
                position = member.position,
            )
        }

        // Only those still at the top level: one given another parent since the deletion keeps it.
        val orphans = queries.categories().executeAsList().filter { child -> child.parent_name == null }

        for (child in orphans.filter { orphan -> orphan.id in removed.childIds }) {
            queries.updateCategoryParent(parent_name = row.name, id = child.id)
        }
    }

    fun reorderCategories(
        kind: MediaKind,
        orderedNames: List<String>,
    ): Boolean =
        queries.transactionWithResult {
            val existing =
                queries
                    .categories()
                    .executeAsList()
                    .filter { it.kind == kind.name }
                    .associateBy { it.name }

            val hasUniqueNames = orderedNames.toSet().size == orderedNames.size
            val hasSameNames = orderedNames.toSet() == existing.keys
            val hasAllCategories = existing.size == orderedNames.size

            if (!hasUniqueNames || !hasSameNames || !hasAllCategories) {
                false
            } else {
                for ((index, name) in orderedNames.withIndex()) {
                    queries.updateCategoryOrder(
                        sort_order = index.toLong(),
                        id = existing.getValue(name).id,
                    )
                }

                true
            }
        }

    private fun nextSortOrder(kind: MediaKind): Long {
        val lastOrder =
            queries
                .categories()
                .executeAsList()
                .filter { it.kind == kind.name }
                .maxOfOrNull { it.sort_order }

        return lastOrder?.plus(1) ?: 0L
    }
}

/** The names of every category under [name], following `parent_name` down. */
internal fun descendantsOf(
    name: String,
    rows: List<Category>,
): Set<String> {
    val found = mutableSetOf<String>()
    var frontier = setOf(name)

    while (frontier.isNotEmpty()) {
        val children = rows.filter { row -> row.parent_name in frontier }.map { row -> row.name }.toSet() - found

        found += children
        frontier = children
    }

    return found
}
