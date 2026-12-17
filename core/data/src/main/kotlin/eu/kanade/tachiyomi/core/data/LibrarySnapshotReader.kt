package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class LibrarySnapshotReader(
    private val queries: LibraryQueries,
) {
    fun getWork(key: WorkKey): WorkChapters? =
        queries.transactionWithResult {
            val row = queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()

            row?.let(::workChapters)
        }

    fun metadata(key: WorkKey): WorkMetadata? =
        queries.transactionWithResult {
            queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()?.let { row ->
                mapWorkMetadata(queries, row)
            }
        }

    fun snapshot(): List<WorkChapters> =
        queries.transactionWithResult {
            queries.works().executeAsList().map(::workChapters)
        }

    fun read(includeCovers: Boolean = false): LibraryState =
        queries.transactionWithResult {
            val categories = queries.categories().executeAsList().map(::mapCategoryRecord)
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
        val metadata = mapWorkMetadata(queries, row)
        val categories = queries.categoriesByWork(row.id).executeAsList()
        val categoryKeys =
            categories.map { category ->
                CategoryKey(kind = MediaKind.valueOf(category.kind), name = category.name)
            }

        val associationPositions =
            categories.mapNotNull { category ->
                category.position?.let { position ->
                    CategoryKey(kind = MediaKind.valueOf(category.kind), name = category.name) to position.toInt()
                }
            }

        val categoryPositions = associationPositions.toMap()

        val chapterRows = queries.chapters(row.id).executeAsList()
        val chapters = chapterRows.map { chapter -> mapChapter(chapter, kind) }
        val chapterDetails = chapterRows.map(::mapChapterRecord)
        val history = queries.historyByWork(row.id).executeAsList().map(::mapHistoryRecord)

        val tracking = queries.trackingByWork(row.id).executeAsList().map(::mapTrackingRecord)
        val customInfo = mapCustomInfo(queries, row.id, includeCovers)

        return WorkRecord(
            work = work,
            metadata = metadata,
            categoryKeys = categoryKeys,
            categoryPositions = categoryPositions,
            chapters = chapters,
            history = history,
            tracking = tracking,
            customInfo = customInfo,
            chapterDetails = chapterDetails,
            highlights = mapHighlights(row, work.key),
            mergedMembers = mapMergedMembers(row),
        )
    }

    private fun mapHighlights(
        row: WorkRow,
        workKey: WorkKey,
    ): List<HighlightRecord> =
        queries
            .highlightsByWork(row.id)
            .executeAsList()
            .map { highlight -> mapHighlightRecord(highlight, workKey) }

    private fun mapMergedMembers(row: WorkRow): List<MergedMemberRecord> =
        queries
            .mergedMembers(row.id)
            .executeAsList()
            .map(::mapMergedMemberRecord)

    private fun mapWork(
        sourceId: Long,
        path: String,
        title: String,
        kind: String,
        favorite: Boolean,
    ): Work =
        Work(
            key = WorkKey(sourceId = sourceId, path = path),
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
            scanlator = row.scanlator,
            chapterNumber = row.chapter_number,
            isBlacklisted = row.blacklisted,
            bookmarkColor = row.bookmark_color.toInt(),
            dateUpload = row.date_upload,
        )
    }
}

internal fun mapCustomInfo(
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
