package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.FavoriteChapterTallies
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.MergeChapters
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.library.ChapterTally
import eu.kanade.tachiyomi.domain.library.LibraryChapters
import eu.kanade.tachiyomi.core.database.Work as WorkRow

// Under SQLite's limit of 999 variables in one statement.
private const val IDS_PER_QUERY = 900

/** What the library needs from one work's chapters. */
internal data class ReadChapters(
    val chapters: LibraryChapters = LibraryChapters(),
    val isAnyRead: Boolean = false,
    val lastFetchedAt: Long? = null,
)

/**
 * Counts the chapters of each of [works] in the database. Excluded scanlators and repeated chapter numbers are the
 * cases where a count is not a plain sum, so only those works have their chapters read, a few columns of each, and
 * counted by the same code as everywhere else.
 */
internal fun LibraryQueries.readChapters(works: List<WorkRow>): Map<Long, ReadChapters> {
    val counts = favoriteChapterTallies().executeAsList()
    val colors =
        favoriteBookmarkColors()
            .executeAsList()
            .groupBy(keySelector = { row -> row.work_id }, valueTransform = { row -> row.bookmark_color.toInt() })
    val worksById = works.associateBy { work -> work.id }
    val byChapter =
        counts
            .asSequence()
            .filter { row -> row.needsChapters(worksById[row.work_id]) }
            .map { row -> row.work_id }
            .chunked(IDS_PER_QUERY)
            .flatMap { ids -> mergeChapters(ids).executeAsList() }
            .groupBy { row -> row.work_id }

    return counts.associate { row ->
        val work = worksById[row.work_id]
        val chapters =
            byChapter[row.work_id]?.let { rows ->
                LibraryChapters.from(
                    chapters = rows.map(::mergeChapter),
                    filteredScanlators = work?.filtered_scanlators,
                    scanlatorPriority = work?.scanlator_priority,
                )
            } ?: row.toChapters(colors[row.work_id].orEmpty().toSet())

        row.work_id to
            ReadChapters(
                chapters = chapters,
                isAnyRead = row.read_listed > 0L,
                lastFetchedAt = row.latest_fetch.takeIf { fetched -> fetched > 0L },
            )
    }
}

private fun FavoriteChapterTallies.needsChapters(work: WorkRow?): Boolean =
    !work?.filtered_scanlators.isNullOrBlank() || numbered > distinct_numbers

private fun FavoriteChapterTallies.toChapters(colors: Set<Int>): LibraryChapters =
    LibraryChapters(
        listed = listed.toInt(),
        shown =
            ChapterTally(
                total = total.toInt(),
                read = read_count.toInt(),
                bookmarked = bookmarked.toInt(),
                bookmarkColors = colors,
            ),
    )

// The counting reads none of the columns left out here.
private fun mergeChapter(row: MergeChapters): Chapter =
    Chapter(
        path = "",
        title = "",
        sourceOrder = row.source_order,
        position = ReadingPosition.Page(0L),
        isRead = row.read,
        isBookmarked = row.bookmarked,
        scanlator = row.scanlator,
        chapterNumber = row.chapter_number,
        isBlacklisted = row.blacklisted,
        bookmarkColor = row.bookmark_color.toInt(),
    )
