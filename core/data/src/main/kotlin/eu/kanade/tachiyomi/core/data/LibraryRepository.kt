package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class LibraryRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries
    private val snapshotReader = LibrarySnapshotReader(queries)
    private val restoreWriter = LibraryRestoreWriter(queries)
    private val entryReader = LibraryEntryReader(queries)

    fun getLibraryStream(): Flow<List<Work>> = queries.library(::mapWork).asFlow().mapToList(ioDispatcher)

    suspend fun getLibraryEntries(): List<LibraryEntry> =
        withContext(ioDispatcher) {
            entryReader.entries()
        }

    suspend fun getWork(key: WorkKey): WorkChapters? =
        withContext(ioDispatcher) {
            snapshotReader.getWork(key)
        }

    suspend fun snapshot(): List<WorkChapters> =
        withContext(ioDispatcher) {
            snapshotReader.snapshot()
        }

    suspend fun fullSnapshot(): LibraryState =
        withContext(ioDispatcher) {
            snapshotReader.read()
        }

    suspend fun restoreMissing(entries: List<WorkChapters>): Unit =
        withContext(ioDispatcher) {
            restoreWriter.restoreMissing(entries)
        }

    suspend fun restore(state: LibraryState): RestoreSummary =
        withContext(ioDispatcher) {
            restoreWriter.restore(state)
        }

    suspend fun saveProgress(
        key: WorkKey,
        chapterPath: String,
        position: ReadingPosition,
        read: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val kind =
                    when (position) {
                        is ReadingPosition.Page -> MediaKind.MANGA
                        is ReadingPosition.Text -> MediaKind.NOVEL
                    }

                if (work == null || work.kind != kind.name || position.index < 0) {
                    false
                } else if (queries.chapterByKey(work_id = work.id, path = chapterPath).executeAsOneOrNull() == null) {
                    false
                } else {
                    queries.saveProgress(
                        position = position.index,
                        read = read,
                        work_id = work.id,
                        path = chapterPath,
                    )
                    true
                }
            }
        }

    private fun mapWork(
        sourceId: Long,
        path: String,
        title: String,
        kind: String,
        favorite: Boolean,
    ): Work =
        Work(
            key = WorkKey(sourceId, path),
            title = title,
            kind = MediaKind.valueOf(kind),
            isFavorite = favorite,
        )
}
