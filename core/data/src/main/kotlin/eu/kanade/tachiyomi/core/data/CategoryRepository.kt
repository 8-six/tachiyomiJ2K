package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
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
                .map(::mapCategoryRecord)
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
