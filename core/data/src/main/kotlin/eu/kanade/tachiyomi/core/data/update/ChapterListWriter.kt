package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.domain.library.update.ChapterRename
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.SourceChapter

/**
 * Writes a chapter list over a stored work. It does not open a transaction, so a caller can write several works in
 * one (as a merged work and its members are). While [isDuplicateReadMarked] says so, a new chapter whose number is
 * already read, such as another scanlator's, arrives read, as with J2K's "Mark duplicate read chapter as read" after
 * fetching.
 */
internal class ChapterListWriter(
    private val queries: LibraryQueries,
    private val isDuplicateReadMarked: () -> Boolean = { false },
) {
    fun write(
        work: Work,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult = writeNumbered(work, chapters.numbered(work.title), fetchedAt)

    private fun writeNumbered(
        work: Work,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult {
        val stored = queries.chapters(work.id).executeAsList().associateBy { it.path }
        val sourcePaths = chapters.mapTo(HashSet()) { it.path }
        val removed = stored.values.filter { it.path !in sourcePaths }
        val updated =
            chapters.withIndex().count { (index, chapter) ->
                stored[chapter.path]?.let { row -> updateChapter(row = row, chapter = chapter, sourceOrder = index) }
                    ?: false
            }

        val renamed = chapters.mapNotNull { chapter -> stored[chapter.path]?.renameTo(chapter) }

        for (row in removed) {
            // J2K's history rows referenced the chapter and went with it.
            queries.deleteHistory(work_id = work.id, chapter_path = row.path)
            queries.deleteChapter(work_id = work.id, path = row.path)
        }

        val toAdd = chapters.withIndex().filter { (_, chapter) -> chapter.path !in stored }
        val readNumbers = if (isDuplicateReadMarked()) stored.values.readNumbers() else emptySet()
        val readded =
            insertChapters(
                workId = work.id,
                toAdd = toAdd,
                removed = removed,
                readNumbers = readNumbers,
                fetchedAt = fetchedAt,
            )
        val news = toAdd.map { it.value }.filterNot { it.path in readded || it.chapterNumber in readNumbers }

        writeLastUpdate(work = work, chapters = chapters, fallback = fetchedAt.takeIf { toAdd.isNotEmpty() })

        return ChapterSyncResult(
            added = news.map { it.path },
            updated = updated,
            removed = removed.map { it.path },
            renamed = renamed,
        )
    }

    private fun updateChapter(
        row: Chapter,
        chapter: SourceChapter,
        sourceOrder: Int,
    ): Boolean {
        val isChanged =
            row.title != chapter.title ||
                row.scanlator != chapter.scanlator ||
                row.chapter_number != chapter.chapterNumber ||
                row.date_upload != chapter.dateUpload ||
                row.source_order != sourceOrder.toLong() ||
                row.memo != chapter.memo

        if (isChanged) {
            queries.updateChapterFromSource(
                title = chapter.title,
                scanlator = chapter.scanlator,
                chapter_number = chapter.chapterNumber,
                date_upload = chapter.dateUpload,
                source_order = sourceOrder.toLong(),
                memo = chapter.memo,
                work_id = row.work_id,
                path = row.path,
            )
        }

        return isChanged
    }

    private fun insertChapters(
        workId: Long,
        toAdd: List<IndexedValue<SourceChapter>>,
        removed: List<Chapter>,
        readNumbers: Set<Double>,
        fetchedAt: Long,
    ): Set<String> {
        val removedByNumber = removed.filter { it.chapter_number != null }.groupBy { it.chapter_number }
        // Paths that replaced a removed chapter with the same number; they are not news to the reader.
        val readded = HashSet<String>()

        for ((addIndex, indexed) in toAdd.withIndex()) {
            val chapter = indexed.value
            val replaced =
                chapter.chapterNumber
                    ?.takeIf { it >= 0 }
                    ?.let { removedByNumber[it] }
                    .orEmpty()
            // Sources list newest first; later fetch times on newer chapters keep that order when sorting by fetch.
            val staggeredFetch = fetchedAt + (toAdd.size - 1 - addIndex)

            if (replaced.isNotEmpty()) {
                readded += chapter.path
            }

            queries.insertChapterRecord(
                work_id = workId,
                path = chapter.path,
                title = chapter.title,
                source_order = indexed.index.toLong(),
                position = 0,
                read = replaced.any { it.read } || chapter.chapterNumber in readNumbers,
                bookmarked = false,
                scanlator = chapter.scanlator,
                bookmark_color = 0,
                blacklisted = false,
                // A re-uploaded chapter keeps its first fetch time so it does not show again in Updates.
                date_fetch = replaced.minOfOrNull { it.date_fetch } ?: staggeredFetch,
                date_upload = chapter.dateUpload,
                pages_left = 0,
                chapter_number = chapter.chapterNumber,
                memo = chapter.memo,
            )
        }

        return readded
    }

    private fun writeLastUpdate(
        work: Work,
        chapters: List<SourceChapter>,
        fallback: Long?,
    ) {
        // As in J2K, the newest upload date wins; the fallback covers sources that send no dates.
        val newestUpload = chapters.maxOf { it.dateUpload }
        val lastUpdate = if (newestUpload > 0) newestUpload else fallback

        if (lastUpdate != null && lastUpdate != work.last_update) {
            queries.updateWorkLastUpdate(last_update = lastUpdate, id = work.id)
        }
    }
}

private fun Chapter.renameTo(chapter: SourceChapter): ChapterRename? =
    if (title == chapter.title && scanlator == chapter.scanlator) {
        null
    } else {
        ChapterRename(
            path = path,
            oldTitle = title,
            oldScanlator = scanlator,
            title = chapter.title,
            scanlator = chapter.scanlator,
        )
    }

// Only recognized numbers: an unknown one is null or negative, and says nothing about the chapter.
private fun Collection<Chapter>.readNumbers(): Set<Double> =
    mapNotNullTo(HashSet()) { row -> row.chapter_number?.takeIf { number -> row.read && number >= 0 } }
