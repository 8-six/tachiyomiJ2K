package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class SearchMetadataRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getAllSearchMetadata(): List<SearchMetadataRecord> =
        withContext(ioDispatcher) {
            queries.searchMetadataAll().executeAsList().map(::mapSearchMetadata)
        }

    suspend fun getSearchMetadata(key: WorkKey): SearchMetadataRecord? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val metadata = work?.let { queries.searchMetadataByWork(it.id).executeAsOneOrNull() }

            metadata?.let { row -> mapSearchMetadata(row = row, workKey = key) }
        }

    suspend fun findByIndexedExtra(indexedExtra: String): List<SearchMetadataRecord> =
        withContext(ioDispatcher) {
            queries.searchMetadataByIndexedExtra(indexedExtra).executeAsList().map(::mapSearchMetadata)
        }

    suspend fun findByUploader(uploader: String): List<SearchMetadataRecord> =
        withContext(ioDispatcher) {
            queries.searchMetadataByUploader(uploader).executeAsList().map(::mapSearchMetadata)
        }

    suspend fun saveSearchMetadata(record: SearchMetadataRecord): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work =
                    queries
                        .workByKey(source_id = record.workKey.sourceId, path = record.workKey.path)
                        .executeAsOneOrNull()

                if (work == null) {
                    false
                } else {
                    queries.upsertSearchMetadata(
                        work_id = work.id,
                        uploader = record.uploader,
                        extra = record.extra,
                        indexed_extra = record.indexedExtra,
                        extra_version = record.extraVersion.toLong(),
                    )
                    true
                }
            }
        }

    suspend fun deleteSearchMetadata(key: WorkKey): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val existing = work?.let { queries.searchMetadataByWork(it.id).executeAsOneOrNull() }

                if (work == null || existing == null) {
                    false
                } else {
                    queries.deleteSearchMetadata(work.id)
                    true
                }
            }
        }

    suspend fun clearSearchMetadata() {
        withContext(ioDispatcher) {
            queries.transaction {
                queries.clearSearchMetadata()
            }
        }
    }
}
