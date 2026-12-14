package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind

internal class CategoryEditor(
    private val queries: LibraryQueries,
) {
    fun createCategory(
        name: String,
        kind: MediaKind,
    ): Boolean {
        if (name.isBlank()) return false

        return queries.transactionWithResult {
            if (queries.findCategory(CategoryKey(kind = kind, name = name)) != null) {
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
                    date_added = 0,
                    date_modified = 0,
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
            val hasNameConflict =
                newName != key.name && queries.findCategory(CategoryKey(kind = key.kind, name = newName)) != null

            if (existing == null || hasNameConflict) {
                false
            } else {
                queries.renameCategory(name = newName, id = existing.id)
                true
            }
        }
    }

    fun removeCategory(key: CategoryKey): Boolean =
        queries.transactionWithResult {
            val existing = queries.findCategory(key)

            if (existing == null) {
                false
            } else {
                queries.deleteCategoryMemberships(category_id = existing.id)
                queries.deleteCategory(id = existing.id)
                true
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
