package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class HistoryRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getHistory(key: WorkKey): List<HistoryRecord> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (work == null) {
                emptyList()
            } else {
                queries.historyByWork(work.id).executeAsList().map(::mapHistoryRecord)
            }
        }

    suspend fun getHistoryEntry(
        key: WorkKey,
        chapterPath: String,
    ): HistoryRecord? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val entry =
                work?.let { queries.historyByKey(work_id = it.id, chapter_path = chapterPath).executeAsOneOrNull() }

            entry?.let(::mapHistoryRecord)
        }

    suspend fun getRecentHistory(limit: Int = Int.MAX_VALUE): List<HistoryEntry> {
        require(limit >= 0) { "limit must be >= 0, was $limit" }

        return withContext(ioDispatcher) {
            queries
                .recentHistory(limit = limit.toLong())
                .executeAsList()
                .map { row ->
                    HistoryEntry(
                        workKey = WorkKey(sourceId = row.source_id, path = row.work_path),
                        workTitle = row.work_title,
                        kind = MediaKind.valueOf(row.kind),
                        chapterPath = row.chapter_path,
                        chapterTitle = row.chapter_title,
                        sourceOrder = row.source_order,
                        lastRead = row.last_read,
                        readDuration = row.read_duration,
                    )
                }
        }
    }

    suspend fun saveHistory(
        key: WorkKey,
        record: HistoryRecord,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val isValid =
                    work != null &&
                        record.chapterPath.isNotBlank() &&
                        record.lastRead >= 0 &&
                        record.readDuration >= 0

                if (!isValid) {
                    false
                } else {
                    val stored =
                        queries
                            .historyByKey(work_id = work.id, chapter_path = record.chapterPath)
                            .executeAsOneOrNull()

                    if (stored == null) {
                        queries.insertHistory(
                            work_id = work.id,
                            chapter_path = record.chapterPath,
                            last_read = record.lastRead,
                            read_duration = record.readDuration,
                        )
                    } else {
                        queries.updateHistory(
                            last_read = record.lastRead,
                            read_duration = record.readDuration,
                            work_id = work.id,
                            chapter_path = record.chapterPath,
                        )
                    }

                    true
                }
            }
        }

    /** Adds a reading of [durationMillis] that ended at [readAt] to the chapter's history. False when it is gone. */
    suspend fun addReading(
        key: WorkKey,
        chapterPath: String,
        readAt: Long,
        durationMillis: Long,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapter =
                    work?.let { queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull() }

                if (work == null || chapter == null) {
                    false
                } else {
                    val stored =
                        queries.historyByKey(work_id = work.id, chapter_path = chapterPath).executeAsOneOrNull()

                    if (stored == null) {
                        queries.insertHistory(
                            work_id = work.id,
                            chapter_path = chapterPath,
                            last_read = readAt,
                            read_duration = durationMillis,
                        )
                    } else {
                        queries.updateHistory(
                            last_read = maxOf(a = stored.last_read, b = readAt),
                            read_duration = stored.read_duration + durationMillis,
                            work_id = work.id,
                            chapter_path = chapterPath,
                        )
                    }

                    true
                }
            }
        }

    suspend fun deleteHistory(
        key: WorkKey,
        chapterPath: String,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val stored =
                    work?.let {
                        queries.historyByKey(work_id = it.id, chapter_path = chapterPath).executeAsOneOrNull()
                    }

                if (work == null || stored == null) {
                    false
                } else {
                    queries.deleteHistory(work_id = work.id, chapter_path = chapterPath)
                    true
                }
            }
        }

    suspend fun clearHistory() {
        withContext(ioDispatcher) {
            queries.clearHistory()
        }
    }

    suspend fun deleteHistoryWithoutLastRead() {
        withContext(ioDispatcher) {
            queries.deleteHistoryWithoutLastRead()
        }
    }
}
