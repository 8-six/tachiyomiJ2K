package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class HighlightRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getHighlights(key: WorkKey): List<HighlightRecord> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (work == null) {
                emptyList()
            } else {
                queries.highlightsByWork(work.id).executeAsList().map { row -> mapHighlightRecord(row, key) }
            }
        }

    suspend fun getChapterHighlights(
        key: WorkKey,
        chapterPath: String,
    ): List<HighlightRecord> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (work == null) {
                emptyList()
            } else {
                queries
                    .highlightsByChapter(work_id = work.id, chapter_path = chapterPath)
                    .executeAsList()
                    .map { row -> mapHighlightRecord(row, key) }
            }
        }

    suspend fun addHighlight(highlight: HighlightRecord): Long? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work =
                    queries
                        .workByKey(source_id = highlight.workKey.sourceId, path = highlight.workKey.path)
                        .executeAsOneOrNull()
                val chapter =
                    work?.let {
                        queries.chapterByKey(work_id = it.id, path = highlight.chapterPath).executeAsOneOrNull()
                    }

                if (work == null || chapter == null) {
                    null
                } else {
                    queries.insertHighlight(
                        work_id = work.id,
                        chapter_path = highlight.chapterPath,
                        start = highlight.start.toLong(),
                        end = highlight.end.toLong(),
                        text = highlight.text,
                        color = highlight.color.toLong(),
                        note = highlight.note,
                        date_created = highlight.dateCreated,
                    )
                    queries.lastInsertRowId().executeAsOne()
                }
            }
        }

    suspend fun updateHighlight(
        id: Long,
        color: Int,
        note: String?,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing = queries.highlightById(id).executeAsOneOrNull()

                if (existing == null) {
                    false
                } else {
                    queries.updateHighlight(
                        color = color.toLong(),
                        note = note,
                        id = id,
                    )
                    true
                }
            }
        }

    suspend fun deleteHighlight(id: Long): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val existing = queries.highlightById(id).executeAsOneOrNull()

                if (existing == null) {
                    false
                } else {
                    queries.deleteHighlight(id)
                    true
                }
            }
        }
}
