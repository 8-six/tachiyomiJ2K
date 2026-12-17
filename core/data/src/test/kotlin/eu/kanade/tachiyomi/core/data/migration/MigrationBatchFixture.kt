package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.data.CategoryKey
import eu.kanade.tachiyomi.core.data.CategoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineChapter
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination

/** Two library works from source 1 and their copies on sources 2 and 3. */
internal object MigrationBatchFixture {
    val frieren = WorkKey(sourceId = 1L, path = "/frieren")
    val dandadan = WorkKey(sourceId = 1L, path = "/dandadan")
    val gone = WorkKey(sourceId = 1L, path = "/gone")
    private val reading = CategoryKey(kind = MediaKind.MANGA, name = "Reading")

    fun library(): LibraryState =
        LibraryState(
            categories = listOf(CategoryRecord(name = "Reading", kind = MediaKind.MANGA)),
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = frieren, title = "Frieren", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Yamada", dateAdded = 50L),
                        categoryKeys = listOf(reading),
                        chapters =
                            listOf(
                                chapter(path = "/frieren/1", title = "Chapter 1", isRead = true),
                                chapter(path = "/frieren/2", title = "Chapter 2"),
                            ),
                        history = listOf(HistoryRecord("/frieren/1", lastRead = 300, readDuration = 60)),
                        tracking = listOf(TrackingRecord(syncId = 1, libraryId = 7, mediaId = 9, lastChapterRead = 1f)),
                    ),
                    WorkRecord(
                        work = Work(key = dandadan, title = "Dandadan", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Tatsu"),
                        chapters = listOf(chapter(path = "/dandadan/1", title = "Chapter 1", isRead = true)),
                    ),
                ),
        )

    fun candidate(
        sourceId: Long,
        path: String,
        title: String,
        sourceName: String = "Source $sourceId",
    ): MigrationOnlineCandidate =
        MigrationOnlineCandidate(
            key = WorkKey(sourceId = sourceId, path = path),
            sourceName = sourceName,
            title = title,
            author = null,
            kind = MediaKind.MANGA,
        )

    fun destination(
        title: String,
        chapters: Int,
    ): MigrationOnlineDestination =
        MigrationOnlineDestination(
            title = title,
            author = null,
            artist = null,
            description = null,
            status = 0,
            thumbnailUrl = null,
            genres = emptyList(),
            chapters =
                (1..chapters).map { number ->
                    MigrationOnlineChapter(
                        path = "/$title/$number",
                        title = "Chapter $number",
                        sourceOrder = number.toLong(),
                    )
                },
        )

    private fun chapter(
        path: String,
        title: String,
        isRead: Boolean = false,
    ): Chapter =
        Chapter(
            path = path,
            title = title,
            sourceOrder = 0,
            position = ReadingPosition.Page(0),
            isRead = isRead,
            isBookmarked = false,
        )
}
