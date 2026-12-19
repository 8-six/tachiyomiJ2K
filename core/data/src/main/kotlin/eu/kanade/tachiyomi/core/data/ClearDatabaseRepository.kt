package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * J2K's Clear database: removes works outside the library, with their chapters, history and tracking (by cascade),
 * for the chosen sources. Library works, their chapters, merged members, downloads on disk and backups are never
 * touched; download files are not database rows.
 */
class ClearDatabaseRepository(
    private val database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    suspend fun getNonLibrarySources(): List<NonLibrarySourceCount> =
        withContext(ioDispatcher) {
            database.clearDatabaseQueries
                .nonLibrarySourceCounts()
                .executeAsList()
                .map { row -> NonLibrarySourceCount(sourceId = row.source_id, works = row.work_count) }
        }

    /** Clears [sourceIds] in one transaction, then drops history rows that never recorded a read, as J2K. */
    suspend fun clear(
        sourceIds: Collection<Long>,
        isKeepingRead: Boolean,
    ) {
        if (sourceIds.isEmpty()) return

        withContext(ioDispatcher) {
            val queries = database.clearDatabaseQueries

            queries.transaction {
                if (isKeepingRead) {
                    queries.deleteNonLibraryUnreadWorks(sourceIds)
                } else {
                    queries.deleteNonLibraryWorks(sourceIds)
                }

                queries.deleteHistoryWithoutLastRead()
            }
        }
    }
}
