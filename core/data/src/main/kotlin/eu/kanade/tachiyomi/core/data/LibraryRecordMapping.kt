package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category
import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.Highlight
import eu.kanade.tachiyomi.core.database.History
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.MergedMembers
import eu.kanade.tachiyomi.core.database.Tracking
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails

internal fun mapWorkMetadata(
    queries: LibraryQueries,
    row: Work,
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
        lastUpdate = row.last_update,
        isInitialized = row.initialized,
        isTitleHidden = row.hide_title,
        filteredScanlators = row.filtered_scanlators,
        scanlatorPriority = row.scanlator_priority,
        smartMergeMode = row.smart_merge_mode.toInt(),
        preferredTracker = row.preferred_tracker.toInt(),
        updateStrategy = row.update_strategy.toInt(),
        memo = row.memo,
        isContentTypeLocked = row.content_type_locked,
    )

internal fun LibraryQueries.sourceDetails(key: WorkKey): SourceWorkDetails? =
    workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()?.let { row ->
        SourceWorkDetails(
            title = row.title,
            author = row.author,
            artist = row.artist,
            description = row.description,
            genres = genresByWork(row.id).executeAsList(),
            status = row.status.toInt(),
            thumbnailUrl = row.thumbnail_url,
            memo = row.memo,
            updateStrategy = UpdateStrategy.fromStored(row.update_strategy.toInt()),
        )
    }

internal fun mapCategoryRecord(row: Category): CategoryRecord =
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
        updateLastRun = row.update_last_run,
    )

internal fun mapChapterRecord(row: Chapter): ChapterRecord =
    ChapterRecord(
        path = row.path,
        title = row.title,
        sourceOrder = row.source_order,
        position = row.position,
        isRead = row.read,
        isBookmarked = row.bookmarked,
        scanlator = row.scanlator,
        bookmarkColor = row.bookmark_color.toInt(),
        isBlacklisted = row.blacklisted,
        dateFetch = row.date_fetch,
        dateUpload = row.date_upload,
        pagesLeft = row.pages_left,
        chapterNumber = row.chapter_number,
        memo = row.memo,
    )

internal fun mapTrackingRecord(row: Tracking): TrackingRecord =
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

internal fun mapHistoryRecord(row: History): HistoryRecord =
    HistoryRecord(
        chapterPath = row.chapter_path,
        lastRead = row.last_read,
        readDuration = row.read_duration,
    )

internal fun mapHighlightRecord(
    row: Highlight,
    workKey: WorkKey,
): HighlightRecord =
    HighlightRecord(
        id = row.id,
        workKey = workKey,
        chapterPath = row.chapter_path,
        start = row.start.toInt(),
        end = row.end.toInt(),
        text = row.text,
        color = row.color.toInt(),
        note = row.note,
        dateCreated = row.date_created,
    )

internal fun mapMergedMemberRecord(row: MergedMembers): MergedMemberRecord =
    MergedMemberRecord(
        id = row.id,
        memberKey = WorkKey(sourceId = row.member_source_id, path = row.member_path),
        priority = row.priority.toInt(),
        isInfo = row.is_info,
        getChapterUpdates = row.get_chapter_updates,
        title = row.member_title,
        thumbnailUrl = row.member_thumbnail_url,
        kind = MediaKind.valueOf(row.member_kind),
    )
