package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind

internal fun LibraryQueries.insertWorkRow(seed: WorkSeed = WorkSeed()): Long {
    insertWork(
        source_id = seed.sourceId,
        path = seed.path,
        title = seed.title,
        kind = seed.kind.name,
        favorite = seed.isFavorite,
        artist = seed.artist,
        author = seed.author,
        description = seed.description,
        status = seed.status,
        thumbnail_url = null,
        date_added = seed.dateAdded,
        chapter_flags = 0,
        viewer_flags = 0,
    )

    return workByKey(source_id = seed.sourceId, path = seed.path).executeAsOne().id
}

internal fun LibraryQueries.insertCategoryRow(
    name: String,
    kind: MediaKind,
    order: Long = 0L,
    mangaSort: Char? = null,
): Long {
    insertCategory(
        name = name,
        kind = kind.name,
        sort_order = order,
        flags = 0,
        manga_sort = mangaSort?.toString(),
        parent_name = null,
        tracker_status = 0,
        update_interval = 0,
        date_added = 0,
        date_modified = 0,
    )

    return categoryByNameKind(name = name, kind = kind.name).executeAsOne().id
}

internal fun LibraryQueries.attachCategory(
    workId: Long,
    categoryId: Long,
) {
    insertWorkCategory(work_id = workId, category_id = categoryId)
}

internal fun LibraryQueries.insertChapterRow(
    workId: Long,
    seed: ChapterSeed,
) {
    insertChapter(
        work_id = workId,
        path = seed.path,
        title = seed.title,
        source_order = seed.sourceOrder,
        position = seed.position,
        read = seed.isRead,
        bookmarked = seed.isBookmarked,
    )
}

internal fun LibraryQueries.insertHistoryRow(
    workId: Long,
    chapterPath: String,
    lastRead: Long,
    readDuration: Long = 0L,
) {
    insertHistory(
        work_id = workId,
        chapter_path = chapterPath,
        last_read = lastRead,
        read_duration = readDuration,
    )
}

internal fun LibraryQueries.insertTrackingRow(
    workId: Long,
    syncId: Long,
    status: Long = 1L,
    score: Double = 0.0,
) {
    insertTracking(
        work_id = workId,
        sync_id = syncId,
        library_id = 10,
        media_id = 20,
        tracking_url = "",
        title = "",
        last_chapter_read = 0.0,
        total_chapters = 0,
        score = score,
        status = status,
        started_reading_date = 0,
        finished_reading_date = 0,
        is_private = false,
    )
}

internal fun LibraryQueries.insertGenreRow(
    workId: Long,
    position: Long,
    name: String,
) {
    insertWorkGenre(work_id = workId, position = position, name = name)
}
