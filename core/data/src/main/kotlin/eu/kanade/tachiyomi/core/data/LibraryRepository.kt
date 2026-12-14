package eu.kanade.tachiyomi.core.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

class LibraryRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    fun getLibraryStream(): Flow<List<Work>> = queries.library(::mapWork).asFlow().mapToList(ioDispatcher)

    suspend fun getWork(key: WorkKey): WorkChapters? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()?.let(::getWorkChapters)
            }
        }

    suspend fun snapshot(): List<WorkChapters> =
        withContext(ioDispatcher) {
            queries.transactionWithResult { queries.works().executeAsList().map(::getWorkChapters) }
        }

    suspend fun restoreMissing(entries: List<WorkChapters>): Unit =
        withContext(ioDispatcher) {
            queries.transaction {
                for (entry in entries) {
                    val (work, chapters) = entry
                    val (sourceId, path) = work.key

                    queries.insertWork(
                        source_id = sourceId,
                        path = path,
                        title = work.title,
                        kind = work.kind.name,
                        favorite = work.isFavorite,
                    )

                    val stored = queries.workByKey(sourceId, path).executeAsOne()

                    if (stored.kind != work.kind.name) continue

                    for (chapter in chapters) {
                        queries.insertChapter(
                            work_id = stored.id,
                            path = chapter.path,
                            title = chapter.title,
                            source_order = chapter.sourceOrder,
                            position = chapter.position.index,
                            read = chapter.isRead,
                            bookmarked = chapter.isBookmarked,
                        )
                    }
                }
            }
        }

    suspend fun saveProgress(
        key: WorkKey,
        chapterPath: String,
        position: ReadingPosition,
        read: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()
                val kind =
                    when (position) {
                        is ReadingPosition.Page -> MediaKind.MANGA
                        is ReadingPosition.Text -> MediaKind.NOVEL
                    }

                if (work == null || work.kind != kind.name || position.index < 0) {
                    false
                } else if (queries.chapterByKey(work.id, chapterPath).executeAsOneOrNull() == null) {
                    false
                } else {
                    queries.saveProgress(position = position.index, read = read, work_id = work.id, path = chapterPath)
                    true
                }
            }
        }

    private fun getWorkChapters(row: WorkRow): WorkChapters {
        val work =
            mapWork(
                sourceId = row.source_id,
                path = row.path,
                title = row.title,
                kind = row.kind,
                favorite = row.favorite,
            )
        val chapters = queries.chapters(row.id).executeAsList().map { chapter -> mapChapter(chapter, work.kind) }

        return WorkChapters(work, chapters)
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

    private fun mapChapter(
        row: ChapterRow,
        kind: MediaKind,
    ): Chapter {
        val position =
            when (kind) {
                MediaKind.MANGA -> ReadingPosition.Page(row.position)
                MediaKind.NOVEL -> ReadingPosition.Text(row.position)
            }

        return Chapter(
            path = row.path,
            title = row.title,
            sourceOrder = row.source_order,
            position = position,
            isRead = row.read,
            isBookmarked = row.bookmarked,
        )
    }
}
