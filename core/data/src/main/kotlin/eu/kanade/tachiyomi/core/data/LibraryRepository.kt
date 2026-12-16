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
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow

@Suppress("TooManyFunctions") // One query wrapper per library read and write operation.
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

    suspend fun getWorkMetadata(key: WorkKey): WorkMetadata? =
        withContext(ioDispatcher) {
            snapshotReader.metadata(key)
        }

    /** Titles and chapter order for one chapter, or null when the work or chapter is not stored. */
    suspend fun chapterDownloadInfo(
        key: WorkKey,
        chapterPath: String,
    ): DownloadChapterInfo? =
        withContext(ioDispatcher) {
            val query =
                queries.chapterDownloadInfo(
                    sourceId = key.sourceId,
                    workPath = key.path,
                    chapterPath = chapterPath,
                )
            val row = query.executeAsOneOrNull()

            row?.let { info ->
                DownloadChapterInfo(
                    workTitle = info.work_title,
                    chapterTitle = info.chapter_title,
                    sourceOrder = info.source_order,
                )
            }
        }

    suspend fun snapshot(): List<WorkChapters> =
        withContext(ioDispatcher) {
            snapshotReader.snapshot()
        }

    suspend fun fullSnapshot(): LibraryState =
        withContext(ioDispatcher) {
            snapshotReader.read(includeCovers = true)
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

    suspend fun chapterProgress(
        key: WorkKey,
        chapterPath: String,
    ): ProgressSnapshot? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val chapter =
                work?.let {
                    queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull()
                }

            if (work == null || chapter == null) {
                null
            } else {
                val position =
                    when (MediaKind.valueOf(work.kind)) {
                        MediaKind.MANGA -> {
                            ReadingPosition.Page(chapter.position)
                        }

                        MediaKind.NOVEL -> {
                            ReadingPosition.Text(chapter.position)
                        }
                    }

                ProgressSnapshot(chapterPath = chapter.path, position = position, isRead = chapter.read)
            }
        }

    /** Marks one chapter read or unread; marking unread resets its stored position to zero. */
    suspend fun setChapterRead(
        key: WorkKey,
        chapterPath: String,
        read: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapter =
                    work?.let {
                        queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull()
                    }

                if (work == null || chapter == null) {
                    false
                } else {
                    val position = if (read) chapter.position else 0L

                    queries.saveProgress(
                        position = position,
                        read = read,
                        work_id = work.id,
                        path = chapterPath,
                    )
                    true
                }
            }
        }

    /**
     * Stores reading progress for one chapter. [previous] is what the session last knew was stored; if the chapter
     * was reset to unread after that snapshot, the stale write is ignored and the reset progress is returned.
     */
    suspend fun saveReaderProgress(
        key: WorkKey,
        progress: ProgressSnapshot,
        previous: ProgressSnapshot? = null,
    ): ProgressSnapshot? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val kind =
                    when (progress.position) {
                        is ReadingPosition.Page -> MediaKind.MANGA
                        is ReadingPosition.Text -> MediaKind.NOVEL
                    }

                val chapter =
                    work?.let {
                        queries.chapterByKey(work_id = it.id, path = progress.chapterPath).executeAsOneOrNull()
                    }

                if (work == null || chapter == null || progress.position.index < 0) {
                    null
                } else if (work.kind != kind.name) {
                    null
                } else {
                    saveChapterProgress(queries = queries, progress = progress, chapter = chapter, previous = previous)
                }
            }
        }
}

private fun saveChapterProgress(
    queries: LibraryQueries,
    progress: ProgressSnapshot,
    chapter: ChapterRow,
    previous: ProgressSnapshot?,
): ProgressSnapshot {
    val storedPosition =
        when (progress.position) {
            is ReadingPosition.Page -> ReadingPosition.Page(chapter.position)
            is ReadingPosition.Text -> ReadingPosition.Text(chapter.position)
        }

    val isReset =
        previous != null &&
            previous.chapterPath == progress.chapterPath &&
            isChapterProgressReset(previous = previous, chapter = chapter)

    if (isReset) {
        return ProgressSnapshot(chapterPath = chapter.path, position = storedPosition, isRead = chapter.read)
    }

    val index = maxOf(a = chapter.position, b = progress.position.index)
    val position =
        when (progress.position) {
            is ReadingPosition.Page -> ReadingPosition.Page(index)
            is ReadingPosition.Text -> ReadingPosition.Text(index)
        }

    val merged = progress.copy(position = position, isRead = chapter.read || progress.isRead)

    queries.saveProgress(
        position = index,
        read = merged.isRead,
        work_id = chapter.work_id,
        path = chapter.path,
    )

    return merged
}

private fun isChapterProgressReset(
    previous: ProgressSnapshot,
    chapter: ChapterRow,
): Boolean =
    when {
        previous.position.index > chapter.position -> true
        previous.isRead && !chapter.read -> true
        else -> false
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
