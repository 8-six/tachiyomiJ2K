package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Category as CategoryRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class LibraryRestoreWriter(
    private val queries: LibraryQueries,
) {
    fun restoreMissing(entries: List<WorkChapters>) {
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
                    artist = null,
                    author = null,
                    description = null,
                    status = 0,
                    thumbnail_url = null,
                    date_added = 0,
                    chapter_flags = 0,
                    viewer_flags = 0,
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

    fun restore(state: LibraryState): RestoreSummary =
        queries.transactionWithResult {
            val ignored = mutableListOf<RestoreIssue>()
            val existingByKey =
                queries
                    .categories()
                    .executeAsList()
                    .associateBy { CategoryKey(kind = MediaKind.valueOf(it.kind), name = it.name) }

            val categoryIds = restoreCategories(state.categories, existingByKey)
            var restoredWorks = 0
            var restoredChapters = 0
            var restoredHistoryEntries = 0
            var restoredTracks = 0

            for (record in state.works) {
                val counts = restoreWork(record, categoryIds, ignored)

                if (counts != null) {
                    restoredWorks += 1
                    restoredChapters += counts.chapters
                    restoredHistoryEntries += counts.history
                    restoredTracks += counts.tracks
                }
            }

            RestoreSummary(
                restoredWorks = restoredWorks,
                restoredCategories = state.categories.size,
                restoredChapters = restoredChapters,
                restoredHistoryEntries = restoredHistoryEntries,
                restoredTracks = restoredTracks,
                ignored = ignored,
            )
        }

    private fun restoreCategories(
        categories: List<CategoryRecord>,
        existingByKey: Map<CategoryKey, CategoryRow>,
    ): Map<CategoryKey, Long> {
        val categoryIds = mutableMapOf<CategoryKey, Long>()

        for (category in categories) {
            val key = CategoryKey(kind = category.kind, name = category.name)
            val existing = existingByKey[key]
            val categoryId =
                existing?.id
                    ?: run {
                        queries.insertCategory(
                            name = category.name,
                            kind = category.kind.name,
                            sort_order = category.order.toLong(),
                            flags = category.flags.toLong(),
                            manga_sort = category.mangaSort?.toString(),
                            parent_name = category.parentName,
                            tracker_status = category.trackerStatus.toLong(),
                            update_interval = category.updateInterval.toLong(),
                            date_added = category.dateAdded,
                            date_modified = category.dateModified,
                        )
                        val query =
                            queries.categoryByNameKind(
                                name = category.name,
                                kind = category.kind.name,
                            )
                        val inserted =
                            checkNotNull(query.executeAsOneOrNull()) {
                                "Inserted category is missing: ${category.kind}:${category.name}"
                            }

                        inserted.id
                    }

            categoryIds[key] = categoryId
        }

        return categoryIds
    }

    private fun restoreWork(
        record: WorkRecord,
        categoryIds: Map<CategoryKey, Long>,
        ignored: MutableList<RestoreIssue>,
    ): WorkRestoreCounts? {
        val work = record.work
        val workKey = work.key
        val existing = queries.workByKey(workKey.sourceId, workKey.path).executeAsOneOrNull()

        if (existing != null && existing.kind != work.kind.name) {
            ignored +=
                RestoreIssue(
                    location = "work ${workKey.sourceId}:${workKey.path}",
                    reason = "existing kind ${existing.kind} differs from backup kind ${work.kind.name}",
                )

            return null
        }

        val workId = writeWork(record, existing)

        record.customInfo?.let { customInfo -> restoreCustomInfo(workId = workId, customInfo = customInfo) }
        restoreMemberships(
            workId = workId,
            workKey = workKey,
            record = record,
            categoryIds = categoryIds,
            ignored = ignored,
        )
        val chapters = restoreChapters(workId, record.chapters)
        val history = restoreHistory(workId, record.history)
        val tracks = restoreTracking(workId, record.tracking)

        return WorkRestoreCounts(chapters = chapters, history = history, tracks = tracks)
    }

    private fun writeWork(
        record: WorkRecord,
        existing: WorkRow?,
    ): Long {
        val work = record.work
        val metadata = record.metadata
        val workKey = work.key
        val workId =
            if (existing == null) {
                queries.insertWork(
                    source_id = workKey.sourceId,
                    path = workKey.path,
                    title = work.title,
                    kind = work.kind.name,
                    favorite = work.isFavorite,
                    artist = metadata.artist,
                    author = metadata.author,
                    description = metadata.description,
                    status = metadata.status.toLong(),
                    thumbnail_url = metadata.thumbnailUrl,
                    date_added = metadata.dateAdded,
                    chapter_flags = metadata.chapterFlags.toLong(),
                    viewer_flags = metadata.viewerFlags.toLong(),
                )
                val inserted = queries.workByKey(workKey.sourceId, workKey.path).executeAsOneOrNull()

                checkNotNull(inserted) {
                    "Inserted work is missing: ${workKey.sourceId}:${workKey.path}"
                }.id
            } else {
                queries.updateWork(
                    title = work.title,
                    favorite = work.isFavorite,
                    artist = metadata.artist,
                    author = metadata.author,
                    description = metadata.description,
                    status = metadata.status.toLong(),
                    thumbnail_url = metadata.thumbnailUrl,
                    date_added = metadata.dateAdded,
                    chapter_flags = metadata.chapterFlags.toLong(),
                    viewer_flags = metadata.viewerFlags.toLong(),
                    id = existing.id,
                )
                existing.id
            }

        queries.deleteWorkGenres(workId)

        for ((index, genre) in metadata.genres.withIndex()) {
            queries.insertWorkGenre(
                work_id = workId,
                position = index.toLong(),
                name = genre,
            )
        }

        return workId
    }

    private fun restoreChapters(
        workId: Long,
        chapters: List<Chapter>,
    ): Int {
        for (chapter in chapters) {
            val stored = queries.chapterByKey(workId, chapter.path).executeAsOneOrNull()

            if (stored == null) {
                queries.insertChapter(
                    work_id = workId,
                    path = chapter.path,
                    title = chapter.title,
                    source_order = chapter.sourceOrder,
                    position = chapter.position.index,
                    read = chapter.isRead,
                    bookmarked = chapter.isBookmarked,
                )
            } else {
                queries.updateChapter(
                    title = chapter.title,
                    source_order = chapter.sourceOrder,
                    position = maxOf(a = stored.position, b = chapter.position.index),
                    read = stored.read || chapter.isRead,
                    bookmarked = stored.bookmarked || chapter.isBookmarked,
                    work_id = workId,
                    path = chapter.path,
                )
            }
        }

        return chapters.size
    }

    private fun restoreCustomInfo(
        workId: Long,
        customInfo: WorkCustomInfo,
    ) {
        val existingCover = queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()?.cover
        val cover = customInfo.cover?.bytes ?: existingCover

        queries.insertWorkCustomInfo(
            work_id = workId,
            title = customInfo.title,
            artist = customInfo.artist,
            author = customInfo.author,
            description = customInfo.description,
            status = customInfo.status?.toLong(),
            genres_overridden = if (customInfo.genres == null) 0L else 1L,
            cover = cover,
        )
        queries.deleteWorkCustomGenres(workId)

        for ((index, genre) in customInfo.genres.orEmpty().withIndex()) {
            queries.insertWorkCustomGenre(
                work_id = workId,
                position = index.toLong(),
                name = genre,
            )
        }
    }

    private fun restoreMemberships(
        workId: Long,
        workKey: WorkKey,
        record: WorkRecord,
        categoryIds: Map<CategoryKey, Long>,
        ignored: MutableList<RestoreIssue>,
    ) {
        for (categoryKey in record.categoryKeys) {
            val categoryId = categoryIds[categoryKey]

            if (categoryId == null) {
                ignored +=
                    RestoreIssue(
                        location = "work ${workKey.sourceId}:${workKey.path}",
                        reason = "missing category ${categoryKey.kind}:${categoryKey.name}",
                    )
                continue
            }

            queries.insertWorkCategory(work_id = workId, category_id = categoryId)
        }
    }

    private fun restoreHistory(
        workId: Long,
        history: List<HistoryRecord>,
    ): Int {
        for (entry in history) {
            val stored = queries.historyByKey(workId, entry.chapterPath).executeAsOneOrNull()

            if (stored == null) {
                queries.insertHistory(
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                    last_read = entry.lastRead,
                    read_duration = entry.readDuration,
                )
            } else {
                queries.updateHistory(
                    last_read = maxOf(a = stored.last_read, b = entry.lastRead),
                    read_duration = maxOf(a = stored.read_duration, b = entry.readDuration),
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                )
            }
        }

        return history.size
    }

    private fun restoreTracking(
        workId: Long,
        tracking: List<TrackingRecord>,
    ): Int {
        for (track in tracking) {
            val syncId = track.syncId.toLong()
            val query =
                queries.trackingByKey(
                    work_id = workId,
                    sync_id = syncId,
                )
            val stored = query.executeAsOneOrNull()

            if (stored == null) {
                queries.insertTracking(
                    work_id = workId,
                    sync_id = syncId,
                    library_id = track.libraryId,
                    media_id = track.mediaId,
                    tracking_url = track.trackingUrl,
                    title = track.title,
                    last_chapter_read = track.lastChapterRead.toDouble(),
                    total_chapters = track.totalChapters.toLong(),
                    score = track.score.toDouble(),
                    status = track.status.toLong(),
                    started_reading_date = track.startedReadingDate,
                    finished_reading_date = track.finishedReadingDate,
                    is_private = track.isPrivate,
                )
            } else {
                queries.updateTrackingIdentity(
                    library_id = track.libraryId,
                    media_id = track.mediaId,
                    last_chapter_read = maxOf(a = stored.last_chapter_read, b = track.lastChapterRead.toDouble()),
                    work_id = workId,
                    sync_id = syncId,
                )
            }
        }

        return tracking.size
    }

    private data class WorkRestoreCounts(
        val chapters: Int,
        val history: Int,
        val tracks: Int,
    )
}
