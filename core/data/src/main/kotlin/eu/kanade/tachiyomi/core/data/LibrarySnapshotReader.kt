package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Category as CategoryRow
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.Tracking as TrackingRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class LibrarySnapshotReader(
    private val queries: LibraryQueries,
) {
    fun getWork(key: WorkKey): WorkChapters? =
        queries.transactionWithResult {
            val row = queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()

            row?.let(::workChapters)
        }

    fun snapshot(): List<WorkChapters> =
        queries.transactionWithResult {
            queries.works().executeAsList().map(::workChapters)
        }

    fun read(includeCovers: Boolean = false): LibraryState =
        queries.transactionWithResult {
            val categories = queries.categories().executeAsList().map(::mapCategory)
            val works = queries.works().executeAsList().map { row -> mapWorkRecord(row, includeCovers) }

            LibraryState(categories = categories, works = works)
        }

    private fun workChapters(row: WorkRow): WorkChapters {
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

    private fun mapWorkRecord(
        row: WorkRow,
        includeCovers: Boolean,
    ): WorkRecord {
        val kind = MediaKind.valueOf(row.kind)
        val work =
            mapWork(
                sourceId = row.source_id,
                path = row.path,
                title = row.title,
                kind = row.kind,
                favorite = row.favorite,
            )
        val metadata = mapMetadata(queries, row)
        val categoryKeys =
            queries
                .categoriesByWork(row.id)
                .executeAsList()
                .map { CategoryKey(kind = MediaKind.valueOf(it.kind), name = it.name) }

        val chapters = queries.chapters(row.id).executeAsList().map { chapter -> mapChapter(chapter, kind) }
        val history =
            queries
                .historyByWork(row.id)
                .executeAsList()
                .map { item ->
                    HistoryRecord(
                        chapterPath = item.chapter_path,
                        lastRead = item.last_read,
                        readDuration = item.read_duration,
                    )
                }

        val tracking = queries.trackingByWork(row.id).executeAsList().map(::mapTracking)
        val customInfo = mapCustomInfo(queries, row.id, includeCovers)

        return WorkRecord(
            work = work,
            metadata = metadata,
            categoryKeys = categoryKeys,
            chapters = chapters,
            history = history,
            tracking = tracking,
            customInfo = customInfo,
        )
    }

    private fun mapCategory(row: CategoryRow): CategoryRecord =
        CategoryRecord(
            name = row.name,
            kind = MediaKind.valueOf(row.kind),
            order = row.sort_order.toInt(),
            flags = row.flags.toInt(),
            mangaSort = row.manga_sort?.firstOrNull(),
            parentName = row.parent_name,
            trackerStatus = row.tracker_status.toInt(),
            updateInterval = row.update_interval.toInt(),
            dateAdded = row.date_added,
            dateModified = row.date_modified,
        )

    private fun mapTracking(row: TrackingRow): TrackingRecord =
        TrackingRecord(
            syncId = row.sync_id.toInt(),
            libraryId = row.library_id,
            mediaId = row.media_id,
            trackingUrl = row.tracking_url,
            title = row.title,
            lastChapterRead = row.last_chapter_read.toFloat(),
            totalChapters = row.total_chapters.toInt(),
            score = row.score.toFloat(),
            status = row.status.toInt(),
            startedReadingDate = row.started_reading_date,
            finishedReadingDate = row.finished_reading_date,
            isPrivate = row.is_private,
        )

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

private fun mapMetadata(
    queries: LibraryQueries,
    row: WorkRow,
): WorkMetadata =
    WorkMetadata(
        author = row.author,
        artist = row.artist,
        description = row.description,
        genres = queries.genresByWork(row.id).executeAsList(),
        status = row.status.toInt(),
        thumbnailUrl = row.thumbnail_url,
        dateAdded = row.date_added,
        chapterFlags = row.chapter_flags.toInt(),
        viewerFlags = row.viewer_flags.toInt(),
    )

private fun mapCustomInfo(
    queries: LibraryQueries,
    workId: Long,
    includeCovers: Boolean,
): WorkCustomInfo? =
    if (includeCovers) {
        queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()?.let { info ->
            WorkCustomInfo(
                title = info.title,
                author = info.author,
                artist = info.artist,
                description = info.description,
                genres = customGenres(queries, workId, info.genres_overridden != 0L),
                status = info.status?.toInt(),
                cover = toCustomCover(info.cover),
                hasCover = info.has_cover != 0L,
            )
        }
    } else {
        queries.customInfoByWork(workId).executeAsOneOrNull()?.let { info ->
            WorkCustomInfo(
                title = info.title,
                author = info.author,
                artist = info.artist,
                description = info.description,
                genres = customGenres(queries, workId, info.genres_overridden != 0L),
                status = info.status?.toInt(),
                hasCover = info.has_cover != 0L,
            )
        }
    }

private fun toCustomCover(bytes: ByteArray?): WorkCustomCover? = bytes?.let(::WorkCustomCover)

private fun customGenres(
    queries: LibraryQueries,
    workId: Long,
    isOverridden: Boolean,
): List<String>? =
    if (isOverridden) {
        queries.customGenresByWork(workId).executeAsList()
    } else {
        null
    }
