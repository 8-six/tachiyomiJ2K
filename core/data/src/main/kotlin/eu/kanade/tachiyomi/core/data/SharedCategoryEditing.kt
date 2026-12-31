package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Edits of the categories the library shows, where manga and novels share one category by name. The database keeps a
 * row for each kind, so an edit reaches every row of that name, and a row that is missing is made when a work of its
 * kind needs it.
 */
@Suppress("TooManyFunctions") // One entry point per category edit.
class SharedCategoryEditing internal constructor(
    private val queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val categories = CategoryEditor(queries)
    private val memberships = MembershipEditor(queries)
    private val assigner = CategoryAssigner(queries)

    /** False when the name is blank or taken by either kind. */
    suspend fun create(name: String): Boolean =
        edit {
            rowsNamed(name).isEmpty() &&
                MediaKind.entries.map { kind -> categories.createCategory(name = name, kind = kind) }.all { it }
        }

    suspend fun rename(
        name: String,
        newName: String,
    ): Boolean =
        edit {
            val keys = rowsNamed(name)
            val isTaken = rowsNamed(newName).any { key -> !key.name.equals(name, ignoreCase = true) }

            keys.isNotEmpty() &&
                !isTaken &&
                keys.map { key -> categories.renameCategory(key = key, newName = newName) }.all { it }
        }

    suspend fun setDetails(
        name: String,
        details: CategoryDetails,
    ): Boolean =
        edit {
            details.parentName?.let { parent -> rowsNamed(name).forEach { key -> ensure(parent, key.kind) } }

            rowsNamed(name).map { key -> categories.setCategoryDetails(key = key, details = details) }.any { it }
        }

    /** The deleted rows, whole for [restore]; empty when there were none. */
    suspend fun remove(name: String): List<RemovedCategory> =
        edit { rowsNamed(name).mapNotNull { key -> categories.removeCategory(key) } }

    suspend fun restore(removed: List<RemovedCategory>): Boolean =
        edit { removed.map { category -> categories.restoreCategory(category) }.all { it } }

    /** Saves [orderedNames] as the order of every category; false when they are not the stored ones. */
    suspend fun reorder(orderedNames: List<String>): Boolean =
        edit {
            val rows = queries.categories().executeAsList()
            val places = orderedNames.withIndex().associate { (index, name) -> name.lowercase() to index }
            val isComplete =
                places.size == orderedNames.size && rows.mapTo(HashSet()) { row -> row.name.lowercase() } == places.keys

            if (isComplete) {
                rows.forEach { row ->
                    queries.updateCategoryOrder(
                        sort_order = places.getValue(row.name.lowercase()).toLong(),
                        id = row.id,
                    )
                }
            }

            isComplete
        }

    suspend fun setSort(
        name: String,
        mangaSort: Char,
    ) {
        edit {
            rowsNamed(name).mapNotNull { key -> queries.findCategory(key) }.forEach { row ->
                queries.updateCategoryMangaSort(manga_sort = mangaSort.toString(), id = row.id)
                queries.clearCategoryPositions(category_id = row.id)
            }
        }
    }

    /** Keeps [orderedKeys] as the category's manual order, manga and novels counted together. */
    suspend fun rearrange(
        name: String,
        orderedKeys: List<WorkKey>,
    ): Boolean =
        edit {
            val rows = rowsNamed(name).mapNotNull { key -> queries.findCategory(key) }

            rows.forEach { row -> queries.clearCategoryPositions(category_id = row.id) }
            orderedKeys.forEachIndexed { index, key ->
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val row = rows.firstOrNull { category -> category.kind == work?.kind }

                if (work != null && row != null) {
                    queries.updateWorkCategoryPosition(
                        position = index.toLong(),
                        work_id = work.id,
                        category_id = row.id,
                    )
                }
            }

            rows.forEach { row -> queries.clearCategoryMangaSort(id = row.id) }

            rows.isNotEmpty()
        }

    /** Takes a work out of category [from] and into [to]; null is the default category, which has no row. */
    suspend fun moveWork(
        key: WorkKey,
        from: String?,
        to: String?,
    ): Boolean =
        edit {
            val kind = kindOf(key)

            kind != null &&
                memberships.moveWork(
                    key = key,
                    from = from?.let { name -> keyOf(name = name, kind = kind) },
                    to = to?.let { name -> ensure(name = name, kind = kind) },
                )
        }

    /** Adds [keys] to [added] and takes them out of [removed]; the result undoes it as a bulk edit does. */
    suspend fun assign(
        keys: Collection<WorkKey>,
        added: Set<String>,
        removed: Set<String>,
    ): MembershipSnapshot =
        edit {
            val kinds = keys.mapNotNullTo(mutableSetOf()) { key -> kindOf(key) }

            assigner.assign(
                keys = keys,
                added = added.flatMapTo(mutableSetOf()) { name -> kinds.mapNotNull { kind -> ensure(name, kind) } },
                removed = removed.flatMapTo(mutableSetOf()) { name -> rowsNamed(name) },
            )
        }

    private suspend fun <T> edit(change: () -> T): T =
        withContext(ioDispatcher) { queries.transactionWithResult { change() } }

    private fun kindOf(key: WorkKey): MediaKind? =
        queries
            .workByKey(source_id = key.sourceId, path = key.path)
            .executeAsOneOrNull()
            ?.let { work -> MediaKind.valueOf(work.kind) }

    private fun rowsNamed(name: String): List<CategoryKey> =
        queries
            .categories()
            .executeAsList()
            .filter { row -> row.name.equals(name, ignoreCase = true) }
            .map { row -> CategoryKey(kind = MediaKind.valueOf(row.kind), name = row.name) }

    private fun keyOf(
        name: String,
        kind: MediaKind,
    ): CategoryKey? = rowsNamed(name).firstOrNull { key -> key.kind == kind }

    // The new row takes the place, the sort and the parent of the other kind's, so the two stay one category.
    private fun ensure(
        name: String,
        kind: MediaKind,
    ): CategoryKey? {
        val existing = keyOf(name = name, kind = kind)
        val twin = rowsNamed(name).firstOrNull()?.takeIf { existing == null }?.let { key -> queries.findCategory(key) }

        if (twin != null && categories.createCategory(name = twin.name, kind = kind)) {
            val row = queries.findCategory(CategoryKey(kind = kind, name = twin.name))
            val parent = twin.parent_name?.takeIf { other -> keyOf(name = other, kind = kind) != null }

            if (row != null) {
                queries.updateCategoryOrder(sort_order = twin.sort_order, id = row.id)
                twin.manga_sort?.let { sort -> queries.updateCategoryMangaSort(manga_sort = sort, id = row.id) }
                parent?.let { other -> queries.updateCategoryParent(parent_name = other, id = row.id) }
            }
        }

        return keyOf(name = name, kind = kind)
    }
}
