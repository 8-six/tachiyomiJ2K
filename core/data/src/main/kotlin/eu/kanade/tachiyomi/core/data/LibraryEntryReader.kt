package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryActivity
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryContent
import eu.kanade.tachiyomi.domain.library.LibraryCredits
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryPublication
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.LibraryTracking
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.core.database.CategoriesByWork as CategoryRow
import eu.kanade.tachiyomi.core.database.Chapter as ChapterRow
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class LibraryEntryReader(
    private val queries: LibraryQueries,
) {
    fun entries(): List<LibraryEntry> =
        queries.transactionWithResult {
            queries.favoriteWorks().executeAsList().flatMap(::entriesForWork)
        }

    private fun entriesForWork(row: WorkRow): List<LibraryEntry> {
        val kind = MediaKind.valueOf(row.kind)
        val work =
            Work(
                key = WorkKey(sourceId = row.source_id, path = row.path),
                title = row.title,
                kind = kind,
                isFavorite = row.favorite,
            )
        val chapters = queries.chapters(row.id).executeAsList().map { chapter -> mapChapter(chapter, kind) }
        val genres = queries.genresByWork(row.id).executeAsList()
        val history = queries.historyByWork(row.id).executeAsList()
        val tracking = queries.trackingByWork(row.id).executeAsList()
        val trackingStatus =
            tracking.firstNotNullOfOrNull { track ->
                TrackingStatusMapper.map(syncId = track.sync_id.toInt(), status = track.status.toInt())
            }

        val categories = queries.categoriesByWork(row.id).executeAsList().filter { it.kind == row.kind }
        val details =
            LibraryDetails(
                credits = LibraryCredits(author = row.author, artist = row.artist),
                content = LibraryContent(description = row.description, tags = genres),
                source = LibrarySource(),
                publication = LibraryPublication(status = publicationStatus(row.status)),
                activity =
                    LibraryActivity(
                        dateAdded = row.date_added,
                        lastReadAt = history.maxOfOrNull { it.last_read }?.takeIf { it > 0L },
                        tracking =
                            LibraryTracking(
                                trackedBy = tracking.map { it.sync_id }.toSet(),
                                status = trackingStatus,
                            ),
                    ),
            )

        return if (categories.isEmpty()) {
            listOf(LibraryEntry(work = work, chapters = chapters, details = details))
        } else {
            categories.map { category ->
                LibraryEntry(
                    work = work,
                    chapters = chapters,
                    details = details.copy(category = mapCategory(category)),
                )
            }
        }
    }

    private fun mapCategory(row: CategoryRow): LibraryCategory =
        LibraryCategory(
            id = row.id,
            name = row.name,
            order = row.sort_order.toInt(),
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

    private fun publicationStatus(status: Long): PublicationStatus =
        PublicationStatus.entries.getOrNull(status.toInt()) ?: PublicationStatus.UNKNOWN
}
