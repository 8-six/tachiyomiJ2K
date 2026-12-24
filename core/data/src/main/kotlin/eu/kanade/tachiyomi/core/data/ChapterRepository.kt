package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class ChapterRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    suspend fun getChapters(key: WorkKey): List<ChapterRecord> =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

            if (work == null) {
                emptyList()
            } else {
                queries.chapters(work.id).executeAsList().map(::mapChapterRecord)
            }
        }

    suspend fun getChapter(
        key: WorkKey,
        chapterPath: String,
    ): ChapterRecord? =
        withContext(ioDispatcher) {
            val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
            val chapter = work?.let { queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull() }

            chapter?.let(::mapChapterRecord)
        }

    suspend fun saveChapter(
        key: WorkKey,
        chapter: ChapterRecord,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null || chapter.path.isBlank() || chapter.position < 0) {
                    false
                } else {
                    writeChapter(workId = work.id, chapter = chapter)
                    true
                }
            }
        }

    suspend fun saveChapters(
        key: WorkKey,
        chapters: List<ChapterRecord>,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val isValid =
                    work != null &&
                        chapters.all { chapter -> chapter.path.isNotBlank() && chapter.position >= 0 } &&
                        chapters.map { chapter -> chapter.path }.distinct().size == chapters.size

                if (!isValid) {
                    false
                } else {
                    for (chapter in chapters) {
                        writeChapter(workId = work.id, chapter = chapter)
                    }

                    true
                }
            }
        }

    /** J2K's hide chapter: a hidden chapter keeps its history and bookmark but leaves the list and the counts. */
    suspend fun setChapterHidden(
        key: WorkKey,
        chapterPath: String,
        isHidden: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    false
                } else {
                    queries.setChapterBlacklisted(blacklisted = isHidden, work_id = work.id, path = chapterPath)
                    true
                }
            }
        }

    suspend fun setChapterBookmark(
        key: WorkKey,
        chapterPath: String,
        isBookmarked: Boolean,
        bookmarkColor: Int,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapter =
                    work?.let { queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull() }

                if (work == null || chapter == null) {
                    false
                } else {
                    queries.setChapterBookmark(
                        bookmarked = isBookmarked,
                        bookmark_color = bookmarkColor.toLong(),
                        work_id = work.id,
                        path = chapterPath,
                    )
                    true
                }
            }
        }

    /** Marks the chapters of [paths] read or unread; unread ones restart at page one. Returns how many changed. */
    suspend fun setChaptersRead(
        key: WorkKey,
        paths: Collection<String>,
        isRead: Boolean,
    ): Int =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    0
                } else {
                    paths.distinct().sumOf { path ->
                        queries.setChapterRead(read = isRead, work_id = work.id, path = path).value.toInt()
                    }
                }
            }
        }

    /** Undoes a read mark: [chapterPath] gets back the mark and the place it had. False when it is gone. */
    suspend fun restoreChapterRead(
        key: WorkKey,
        chapterPath: String,
        isRead: Boolean,
        position: Long,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                work != null &&
                    queries
                        .restoreChapterRead(read = isRead, position = position, work_id = work.id, path = chapterPath)
                        .value > 0L
            }
        }

    suspend fun deleteChapter(
        key: WorkKey,
        chapterPath: String,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()
                val chapter =
                    work?.let { queries.chapterByKey(work_id = it.id, path = chapterPath).executeAsOneOrNull() }

                if (work == null || chapter == null) {
                    false
                } else {
                    queries.deleteChapter(work_id = work.id, path = chapterPath)
                    true
                }
            }
        }

    private fun writeChapter(
        workId: Long,
        chapter: ChapterRecord,
    ) {
        val stored = queries.chapterByKey(work_id = workId, path = chapter.path).executeAsOneOrNull()

        if (stored == null) {
            queries.insertChapterRecord(
                work_id = workId,
                path = chapter.path,
                title = chapter.title,
                source_order = chapter.sourceOrder,
                position = chapter.position,
                read = chapter.isRead,
                bookmarked = chapter.isBookmarked,
                scanlator = chapter.scanlator,
                bookmark_color = chapter.bookmarkColor.toLong(),
                blacklisted = chapter.isBlacklisted,
                date_fetch = chapter.dateFetch,
                date_upload = chapter.dateUpload,
                pages_left = chapter.pagesLeft,
                chapter_number = chapter.chapterNumber,
                memo = chapter.memo,
            )
        } else {
            queries.updateChapterRecord(
                title = chapter.title,
                source_order = chapter.sourceOrder,
                position = chapter.position,
                read = chapter.isRead,
                bookmarked = chapter.isBookmarked,
                scanlator = chapter.scanlator,
                bookmark_color = chapter.bookmarkColor.toLong(),
                blacklisted = chapter.isBlacklisted,
                date_fetch = chapter.dateFetch,
                date_upload = chapter.dateUpload,
                pages_left = chapter.pagesLeft,
                chapter_number = chapter.chapterNumber,
                memo = chapter.memo,
                work_id = workId,
                path = chapter.path,
            )
        }
    }
}
