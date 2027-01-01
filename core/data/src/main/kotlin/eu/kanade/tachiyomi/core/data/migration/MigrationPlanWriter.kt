package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.MigrationQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.domain.migration.MigrationPlan
import eu.kanade.tachiyomi.domain.migration.MigrationReadHistory
import eu.kanade.tachiyomi.domain.migration.MigrationTracking

internal class MigrationPlanWriter(
    private val queries: LibraryQueries,
    private val migrationQueries: MigrationQueries,
) {
    fun apply(plan: MigrationPlan): MigrationApplyReport {
        validate(plan)
        val workId = upsertDestinationWork(plan)
        val chapterCount = writeChapters(workId, plan)

        copyMarks(workId, plan)

        val historyCount = writeHistory(workId, plan.history)
        val categoryCount = linkCategories(workId, plan)
        val trackCount = writeTracking(workId, plan.tracking)

        copyCustomInfo(plan, workId)

        if (plan.mode == MigrationMode.MOVE) {
            migrationQueries.favoriteWork(
                favorite = false,
                source_id = plan.source.key.sourceId,
                path = plan.source.key.path,
            )
        }

        return MigrationApplyReport(
            destination = plan.destination.key,
            writtenChapters = chapterCount,
            writtenHistoryEntries = historyCount,
            linkedCategories = categoryCount,
            writtenTracking = trackCount,
            downloads = plan.downloads,
        )
    }

    private fun validate(plan: MigrationPlan) {
        val kind = plan.destination.kind

        rejectIf(plan.source.kind != kind) {
            "source kind ${plan.source.kind} differs from destination kind $kind"
        }

        rejectIf(plan.source.key == plan.destination.key) {
            "source and destination are the same work ${plan.source.key}"
        }

        for (chapter in plan.chapters) {
            validatePosition(kind = kind, path = chapter.path, position = chapter.position)
        }

        val existingSource = queries.workByKey(plan.source.key.sourceId, plan.source.key.path).executeAsOneOrNull()

        if (existingSource != null) {
            rejectIf(existingSource.kind != plan.source.kind.name) {
                "stored source kind ${existingSource.kind} differs from planned kind ${plan.source.kind}"
            }
        }

        val existingDestination =
            queries.workByKey(plan.destination.key.sourceId, plan.destination.key.path).executeAsOneOrNull()

        if (existingDestination != null) {
            rejectIf(existingDestination.kind != kind.name) {
                "stored destination kind ${existingDestination.kind} differs from planned kind $kind"
            }
        }
    }

    private fun validatePosition(
        kind: MediaKind,
        path: String,
        position: ReadingPosition,
    ) {
        val hasMatchingPosition =
            when (kind) {
                MediaKind.MANGA -> position is ReadingPosition.Page
                MediaKind.NOVEL -> position is ReadingPosition.Text
            }

        rejectIf(!hasMatchingPosition) {
            "chapter $path position does not match kind $kind"
        }
    }

    private fun rejectIf(
        isRejected: Boolean,
        message: () -> String,
    ) {
        if (isRejected) {
            throw MigrationPlanRejectedException(message())
        }
    }

    private fun upsertDestinationWork(plan: MigrationPlan): Long {
        val key = plan.destination.key
        val existing = queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()

        return if (existing == null) {
            queries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = plan.destination.title,
                kind = plan.destination.kind.name,
                favorite = true,
                artist = null,
                author = plan.destinationAuthor,
                description = null,
                status = 0,
                thumbnail_url = null,
                date_added = plan.destinationDateAdded,
                chapter_flags = 0,
                viewer_flags = 0,
            )
            val stored =
                checkNotNull(queries.workByKey(key.sourceId, key.path).executeAsOneOrNull()) {
                    "Inserted work is missing: ${key.sourceId}:${key.path}"
                }

            stored.id
        } else {
            queries.updateWork(
                title = plan.destination.title,
                favorite = true,
                artist = existing.artist,
                author = existing.author ?: plan.destinationAuthor,
                description = existing.description,
                status = existing.status,
                thumbnail_url = existing.thumbnail_url,
                date_added = plan.destinationDateAdded,
                chapter_flags = existing.chapter_flags,
                viewer_flags = existing.viewer_flags,
                id = existing.id,
            )

            existing.id
        }
    }

    private fun writeChapters(
        workId: Long,
        plan: MigrationPlan,
    ): Int {
        for (chapter in plan.chapters) {
            val existing = queries.chapterByKey(workId, chapter.path).executeAsOneOrNull()

            if (existing == null) {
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
                    position = maxOf(a = existing.position, b = chapter.position.index),
                    read = existing.read || chapter.isRead,
                    bookmarked = existing.bookmarked || chapter.isBookmarked,
                    work_id = workId,
                    path = chapter.path,
                )
            }
        }

        return plan.chapters.size
    }

    private fun copyMarks(
        workId: Long,
        plan: MigrationPlan,
    ) {
        val sourceId =
            queries.workByKey(plan.source.key.sourceId, plan.source.key.path).executeAsOneOrNull()?.id ?: return

        for (chapter in plan.chapters) {
            val replaced =
                chapter.sourcePaths.mapNotNull { path -> queries.chapterByKey(sourceId, path).executeAsOneOrNull() }

            if (replaced.isEmpty()) continue

            val stored = queries.chapterByKey(workId, chapter.path).executeAsOne()

            migrationQueries.updateChapterMarks(
                bookmark_color =
                    replaced.map { row -> row.bookmark_color }.firstOrNull { it != 0L } ?: stored.bookmark_color,
                blacklisted = stored.blacklisted || replaced.any { row -> row.blacklisted },
                date_fetch = replaced.maxOf { row -> row.date_fetch },
                work_id = workId,
                path = chapter.path,
            )
        }
    }

    private fun writeHistory(
        workId: Long,
        entries: List<MigrationReadHistory>,
    ): Int {
        for (entry in entries) {
            val existing = queries.historyByKey(workId, entry.chapterPath).executeAsOneOrNull()

            if (existing == null) {
                queries.insertHistory(
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                    last_read = entry.lastRead,
                    read_duration = entry.readDuration,
                )
            } else {
                queries.updateHistory(
                    last_read = maxOf(a = existing.last_read, b = entry.lastRead),
                    read_duration = maxOf(a = existing.read_duration, b = entry.readDuration),
                    work_id = workId,
                    chapter_path = entry.chapterPath,
                )
            }
        }

        return entries.size
    }

    private fun linkCategories(
        workId: Long,
        plan: MigrationPlan,
    ): Int {
        val kind = plan.destination.kind.name

        for (name in plan.categories) {
            queries.insertCategory(
                name = name,
                kind = kind,
                sort_order = 0,
                flags = 0,
                manga_sort = null,
                parent_name = null,
                tracker_status = 0,
                update_interval = 0,
                date_added = 0,
                date_modified = 0,
            )
            val category =
                checkNotNull(queries.categoryByNameKind(name, kind).executeAsOneOrNull()) {
                    "Inserted category is missing: $kind:$name"
                }

            queries.insertWorkCategory(work_id = workId, category_id = category.id)
        }

        return plan.categories.size
    }

    private fun copyCustomInfo(
        plan: MigrationPlan,
        workId: Long,
    ) {
        val metadata = plan.customInfo
        val sourceWork = queries.workByKey(plan.source.key.sourceId, plan.source.key.path).executeAsOneOrNull()
        val sourceInfo = sourceWork?.let { queries.customInfoWithCoverByWork(it.id).executeAsOneOrNull() }
        val destinationInfo = queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()
        val sourceCover = if (plan.hasCustomCover) sourceInfo?.cover else null

        when {
            metadata == null && sourceCover == null -> {
                return
            }

            metadata == null -> {
                queries.insertWorkCustomInfo(
                    work_id = workId,
                    title = destinationInfo?.title,
                    artist = destinationInfo?.artist,
                    author = destinationInfo?.author,
                    description = destinationInfo?.description,
                    status = destinationInfo?.status,
                    genres_overridden = destinationInfo?.genres_overridden ?: 0L,
                    cover = sourceCover,
                )
            }

            else -> {
                queries.insertWorkCustomInfo(
                    work_id = workId,
                    title = metadata.title,
                    artist = metadata.artist,
                    author = metadata.author,
                    description = metadata.description,
                    status = metadata.status?.toLong(),
                    genres_overridden = if (metadata.genres == null) 0L else 1L,
                    cover = sourceCover ?: destinationInfo?.cover,
                )
                queries.deleteWorkCustomGenres(workId)

                for ((index, genre) in metadata.genres.orEmpty().withIndex()) {
                    queries.insertWorkCustomGenre(
                        work_id = workId,
                        position = index.toLong(),
                        name = genre,
                    )
                }
            }
        }
    }

    private fun writeTracking(
        workId: Long,
        tracks: List<MigrationTracking>,
    ): Int {
        for (track in tracks) {
            val syncId = track.syncId.toLong()

            migrationQueries.deleteTrackingByKey(work_id = workId, sync_id = syncId)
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
        }

        return tracks.size
    }
}
