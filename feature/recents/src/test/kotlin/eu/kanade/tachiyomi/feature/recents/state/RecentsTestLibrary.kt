package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind

/** Fills the database of a test with works, chapters and what was read of them. */
internal class RecentsTestLibrary(
    private val database: TachiDatabase,
) {
    fun work(
        path: String,
        title: String,
        kind: MediaKind = MediaKind.MANGA,
        status: Long = 0L,
        dateAdded: Long = 0L,
    ): Long {
        database.libraryQueries.insertWork(
            source_id = 1L,
            path = path,
            title = title,
            kind = kind.name,
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = status,
            thumbnail_url = null,
            date_added = dateAdded,
            chapter_flags = 0,
            viewer_flags = 0,
        )

        return database.libraryQueries
            .workByKey(1L, path)
            .executeAsOne()
            .id
    }

    fun chapter(
        workId: Long,
        path: String,
        sourceOrder: Long = 0L,
        isRead: Boolean = false,
        position: Long = 0L,
    ) {
        database.libraryQueries.insertChapter(
            work_id = workId,
            path = path,
            title = "Chapter $path",
            source_order = sourceOrder,
            position = position,
            read = isRead,
            bookmarked = false,
        )
    }

    fun read(
        workId: Long,
        path: String,
        lastRead: Long,
    ) {
        database.libraryQueries.insertHistory(
            work_id = workId,
            chapter_path = path,
            last_read = lastRead,
            read_duration = 0L,
        )
    }
}
