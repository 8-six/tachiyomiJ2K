package eu.kanade.tachiyomi.core.data.recents

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.NextUnreadChapters
import eu.kanade.tachiyomi.core.database.RecentsAdded
import eu.kanade.tachiyomi.core.database.RecentsHistory
import eu.kanade.tachiyomi.core.database.RecentsUpdates
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Reads what the J2K Recents tab shows: the reading history, the chapters library updates found,
 * and the next chapter to read for a work. The streams follow every change to their tables.
 */
class RecentsRepository(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val queries: LibraryQueries = database.libraryQueries

    /** Read chapters, newest first; history kept without a read time is left out. */
    fun historyStream(limit: Int): Flow<List<RecentsHistoryEntry>> {
        requireLimit(limit)

        return queries
            .recentsHistory(limit = limit.toLong())
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(::historyEntry) }
    }

    /** Chapters an update fetched after the work joined the library, newest fetch first, as J2K. */
    fun updatesStream(limit: Int): Flow<List<RecentsUpdate>> {
        requireLimit(limit)

        return queries
            .recentsUpdates(limit = limit.toLong())
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(::update) }
    }

    /** Library works, the newest addition first, for J2K's "New additions" in Recents. */
    fun addedStream(limit: Int): Flow<List<RecentsAddedWork>> {
        requireLimit(limit)

        return queries
            .recentsAdded(limit = limit.toLong())
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map(::added) }
    }

    /** The first unread chapter in reading order for each work that has one. */
    suspend fun nextUnreadChapters(workIds: Collection<Long>): Map<Long, RecentsChapter> =
        withContext(ioDispatcher) {
            workIds
                .toSet()
                .chunked(MAX_SQL_ARGUMENTS)
                .flatMap { chunk -> queries.nextUnreadChapters(workIds = chunk).executeAsList() }
                .groupBy { row -> row.work_id }
                .mapValues { (_, rows) -> nextChapter(rows.first()) }
        }

    /** Removes every history row of the work, as J2K's "remove all" does. */
    suspend fun deleteWorkHistory(key: WorkKey): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    false
                } else {
                    queries.deleteWorkHistory(work.id)
                    true
                }
            }
        }

    private fun historyEntry(row: RecentsHistory): RecentsHistoryEntry =
        RecentsHistoryEntry(
            work =
                RecentsWork(
                    id = row.work_id,
                    key = WorkKey(sourceId = row.source_id, path = row.work_path),
                    title = row.work_title,
                    kind = MediaKind.valueOf(row.kind),
                    coverUrl = row.thumbnail_url,
                    isFavorite = row.favorite,
                ),
            chapterPath = row.chapter_path,
            chapter =
                row.chapter_title?.let { title ->
                    RecentsChapter(
                        path = row.chapter_path,
                        title = title,
                        number = row.chapter_number,
                        sourceOrder = row.source_order ?: 0L,
                        isRead = row.chapter_read ?: false,
                        isBookmarked = row.bookmarked ?: false,
                        scanlator = row.scanlator,
                        dateFetch = row.date_fetch ?: 0L,
                        dateUpload = row.date_upload ?: 0L,
                        pagesLeft = row.pages_left ?: 0L,
                    )
                },
            lastRead = row.last_read,
            readDuration = row.read_duration,
        )

    private fun update(row: RecentsUpdates): RecentsUpdate =
        RecentsUpdate(
            work =
                RecentsWork(
                    id = row.work_id,
                    key = WorkKey(sourceId = row.source_id, path = row.work_path),
                    title = row.work_title,
                    kind = MediaKind.valueOf(row.kind),
                    coverUrl = row.thumbnail_url,
                    isFavorite = row.favorite,
                ),
            chapter =
                RecentsChapter(
                    path = row.chapter_path,
                    title = row.chapter_title,
                    number = row.chapter_number,
                    sourceOrder = row.source_order,
                    isRead = row.chapter_read,
                    isBookmarked = row.bookmarked,
                    scanlator = row.scanlator,
                    dateFetch = row.date_fetch,
                    dateUpload = row.date_upload,
                    pagesLeft = row.pages_left,
                ),
        )

    private fun added(row: RecentsAdded): RecentsAddedWork =
        RecentsAddedWork(
            work =
                RecentsWork(
                    id = row.work_id,
                    key = WorkKey(sourceId = row.source_id, path = row.work_path),
                    title = row.work_title,
                    kind = MediaKind.valueOf(row.kind),
                    coverUrl = row.thumbnail_url,
                    isFavorite = row.favorite,
                ),
            dateAdded = row.date_added,
        )

    private fun nextChapter(row: NextUnreadChapters): RecentsChapter =
        RecentsChapter(
            path = row.chapter_path,
            title = row.chapter_title,
            number = row.chapter_number,
            sourceOrder = row.source_order,
            isRead = row.chapter_read,
            isBookmarked = row.bookmarked,
            scanlator = row.scanlator,
            dateFetch = row.date_fetch,
            dateUpload = row.date_upload,
            pagesLeft = row.pages_left,
        )

    private fun requireLimit(limit: Int) {
        require(limit >= 0) { "limit must be >= 0, was $limit" }
    }

    private companion object {
        // SQLite's default limit on bound arguments is 999 on older Android versions.
        const val MAX_SQL_ARGUMENTS = 500
    }
}
