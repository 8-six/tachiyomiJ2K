package eu.kanade.tachiyomi.core.data.recents

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.NextUnreadChapters
import eu.kanade.tachiyomi.core.database.RecentsAdded
import eu.kanade.tachiyomi.core.database.RecentsHistory
import eu.kanade.tachiyomi.core.database.RecentsUpdates
import eu.kanade.tachiyomi.core.database.ReleaseDates
import eu.kanade.tachiyomi.core.database.ReleasingWorks
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterListing
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.release.ReleaseChapter
import eu.kanade.tachiyomi.domain.release.ReleaseHistory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

private const val RELEASE_WORKS_CHUNK = 250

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

    /**
     * The chapter dates of every library work whose publishing status is in [statuses], from [since] on, in epoch
     * milliseconds. A chapter without an upload date counts by the date it was fetched.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun releaseHistoriesStream(
        statuses: Set<Int>,
        since: Long,
    ): Flow<List<RecentsReleaseHistory>> =
        queries
            .releasingWorks(statuses.map { status -> status.toLong() })
            .asFlow()
            .mapToList(ioDispatcher)
            .mapLatest { works -> queries.releaseHistories(works = works, since = since) }
            // Reading progress rewrites chapter rows without touching their dates.
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    /**
     * The chapter J2K offers next for each work: the first unread one in reading order under the work's own sort,
     * among those its scanlator choices and bookmark filter keep. [defaults] apply where the work sets none.
     */
    suspend fun nextUnreadChapters(
        workIds: Collection<Long>,
        defaults: ChapterListSettings,
        isSmartMergeGlobal: Boolean,
    ): Map<Long, RecentsChapter> =
        withContext(ioDispatcher) {
            val works =
                workIds
                    .toSet()
                    .chunked(MAX_SQL_ARGUMENTS)
                    .flatMap { chunk -> queries.nextUnreadChapters(workIds = chunk).executeAsList() }
                    .groupBy { row -> row.work_id }

            buildMap {
                works.forEach { (workId, rows) ->
                    offered(rows, defaults, isSmartMergeGlobal)?.let { row -> put(workId, nextChapter(row)) }
                }
            }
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
            position = row.position ?: 0L,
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

private fun offered(
    rows: List<NextUnreadChapters>,
    defaults: ChapterListSettings,
    isSmartMergeGlobal: Boolean,
): NextUnreadChapters? {
    val work = rows.first()
    val settings = ChapterFlags.settings(flags = work.chapter_flags.toInt(), defaults = defaults)
    val visible =
        ChapterListing.visible(
            chapters = rows.map { row -> domainChapter(row) },
            settings = settings.copy(unread = ChapterTriState.ANY, downloaded = ChapterTriState.ANY),
            scanlators =
                ScanlatorSettings.fromStored(
                    hidden = work.filtered_scanlators,
                    priority = work.scanlator_priority,
                    mergeMode = work.smart_merge_mode.toInt(),
                ),
            isSmartMergeGlobal = isSmartMergeGlobal,
            isDownloaded = { true },
        )
    val next = ChapterListing.nextUnread(visible = visible, sort = settings.sort)

    return rows.firstOrNull { row -> row.chapter_path == next?.path }
}

// Android reads a query again from its first row for every 2 MB of result, so the dates come in parts.
private suspend fun LibraryQueries.releaseHistories(
    works: List<ReleasingWorks>,
    since: Long,
): List<RecentsReleaseHistory> =
    works.chunked(RELEASE_WORKS_CHUNK).flatMap { chunk ->
        currentCoroutineContext().ensureActive()

        val dates =
            releaseDates(workIds = chunk.map { work -> work.work_id }, since = since)
                .executeAsList()
                .groupBy { row -> row.work_id }

        chunk.mapNotNull { work -> dates[work.work_id]?.let { rows -> releaseHistory(work = work, dates = rows) } }
    }

private fun releaseHistory(
    work: ReleasingWorks,
    dates: List<ReleaseDates>,
): RecentsReleaseHistory =
    RecentsReleaseHistory(
        work =
            RecentsWork(
                id = work.work_id,
                key = WorkKey(sourceId = work.source_id, path = work.work_path),
                title = work.work_title,
                kind = MediaKind.valueOf(work.kind),
                coverUrl = work.thumbnail_url,
                isFavorite = work.favorite,
            ),
        history =
            ReleaseHistory(
                status = work.status.toInt(),
                dateAdded = work.date_added,
                chapters =
                    dates.map { row ->
                        ReleaseChapter(
                            number = row.chapter_number,
                            dateUpload = row.date_upload,
                            dateFetch = row.date_fetch,
                        )
                    },
            ),
    )

private fun domainChapter(row: NextUnreadChapters): Chapter =
    Chapter(
        path = row.chapter_path,
        title = row.chapter_title,
        sourceOrder = row.source_order,
        position = ReadingPosition.Page(0),
        isRead = row.chapter_read,
        isBookmarked = row.bookmarked,
        scanlator = row.scanlator,
        chapterNumber = row.chapter_number,
        dateUpload = row.date_upload,
    )
