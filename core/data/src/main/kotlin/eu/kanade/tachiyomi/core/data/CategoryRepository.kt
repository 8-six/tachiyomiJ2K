package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class CategoryRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getCategories(kind: MediaKind? = null): List<CategoryRecord> =
        withContext(ioDispatcher) {
            queries
                .categories()
                .executeAsList()
                .filter { category -> kind == null || category.kind == kind.name }
                .inTreeOrder()
                .map(::mapCategoryRecord)
        }

    suspend fun getLibraryCategories(kind: MediaKind? = null): List<LibraryCategory> =
        withContext(ioDispatcher) {
            val rows =
                queries
                    .categories()
                    .executeAsList()
                    .filter { category -> kind == null || category.kind == kind.name }

            val orders = rows.treeOrders()

            rows
                .inTreeOrder()
                .map { category ->
                    LibraryCategory(
                        id = category.id,
                        name = category.name,
                        order = orders.getValue(category.id),
                        mangaSort = category.manga_sort?.firstOrNull(),
                        parentName = category.parent_name,
                    )
                }
        }

    /** The names of the categories [key] sits in, in category order; empty when the work is not stored. */
    suspend fun getWorkCategoryNames(key: WorkKey): List<String> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            work
                ?.let { row -> queries.categoriesByWork(row.id).executeAsList().map { category -> category.name } }
                .orEmpty()
        }

    /** The ids of the categories [key] sits in; empty when the work is in none or is not stored. */
    suspend fun getWorkCategoryIds(key: WorkKey): Set<Long> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            work
                ?.let { row -> queries.categoriesByWork(row.id).executeAsList() }
                .orEmpty()
                .mapTo(mutableSetOf()) { category -> category.id }
        }

    suspend fun getCategory(key: CategoryKey): CategoryRecord? =
        withContext(ioDispatcher) {
            queries
                .categoryByNameKind(name = key.name, kind = key.kind.name)
                .executeAsOneOrNull()
                ?.let(::mapCategoryRecord)
        }

    suspend fun saveCategory(
        key: CategoryKey,
        record: CategoryRecord,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing =
                    queries
                        .categoryByNameKind(name = key.name, kind = key.kind.name)
                        .executeAsOneOrNull()
                val isSameCategory = record.name == key.name && record.kind == key.kind

                if (existing == null || !isSameCategory) {
                    false
                } else {
                    queries.updateCategoryRecord(
                        sort_order = record.order.toLong(),
                        flags = record.flags.toLong(),
                        manga_sort = record.mangaSort?.toString(),
                        parent_name = record.parentName,
                        tracker_status = record.trackerStatus.toLong(),
                        update_interval = record.updateInterval.toLong(),
                        update_last_run = record.updateLastRun,
                        date_added = record.dateAdded,
                        date_modified = record.dateModified,
                        name = key.name,
                        kind = key.kind.name,
                    )

                    if (record.mangaSort != null) {
                        queries.clearCategoryPositions(category_id = existing.id)
                    }

                    true
                }
            }
        }

    suspend fun rearrangeCategory(
        key: CategoryKey,
        orderedWorkKeys: List<WorkKey>,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val category =
                    queries
                        .categoryByNameKind(name = key.name, kind = key.kind.name)
                        .executeAsOneOrNull()

                if (category == null) {
                    false
                } else {
                    queries.clearCategoryPositions(category_id = category.id)

                    for ((index, workKey) in orderedWorkKeys.withIndex()) {
                        val work =
                            queries
                                .workByKey(source_id = workKey.sourceId, path = workKey.path)
                                .executeAsOneOrNull()

                        if (work != null) {
                            queries.updateWorkCategoryPosition(
                                position = index.toLong(),
                                work_id = work.id,
                                category_id = category.id,
                            )
                        }
                    }

                    queries.clearCategoryMangaSort(id = category.id)
                    true
                }
            }
        }

    suspend fun setUpdateLastRun(
        key: CategoryKey,
        timestamp: Long,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing =
                    queries
                        .categoryByNameKind(name = key.name, kind = key.kind.name)
                        .executeAsOneOrNull()

                if (existing == null) {
                    false
                } else {
                    queries.updateCategoryLastRun(
                        update_last_run = timestamp,
                        name = key.name,
                        kind = key.kind.name,
                    )
                    true
                }
            }
        }
}
