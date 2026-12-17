package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.database.Chapter
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Writes a source's chapter list and details over the stored work, as J2K's `syncChaptersWithSource` did. */
class SourceChapterSync(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
) : LibraryChapterSync {
    private val queries: LibraryQueries = database.libraryQueries

    override suspend fun syncChapters(
        key: WorkKey,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult? =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                when {
                    work == null -> {
                        null
                    }

                    chapters.isEmpty() -> {
                        ChapterSyncResult()
                    }

                    else -> {
                        writeChapters(
                            work = work,
                            chapters = chapters.distinctBy { it.path },
                            fetchedAt = fetchedAt,
                        )
                    }
                }
            }
        }

    override suspend fun updateDetails(
        key: WorkKey,
        details: SourceWorkDetails,
        refreshCover: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work == null) {
                    false
                } else {
                    writeDetails(work = work, details = details, refreshCover = refreshCover)
                    true
                }
            }
        }

    private fun writeChapters(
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

        for (row in removed) {
            // J2K's history rows referenced the chapter and went with it.
            queries.deleteHistory(work_id = work.id, chapter_path = row.path)
            queries.deleteChapter(work_id = work.id, path = row.path)
        }

        val toAdd = chapters.withIndex().filter { (_, chapter) -> chapter.path !in stored }
        val readded = insertChapters(workId = work.id, toAdd = toAdd, removed = removed, fetchedAt = fetchedAt)

        writeLastUpdate(work = work, chapters = chapters, fallback = fetchedAt.takeIf { toAdd.isNotEmpty() })

        return ChapterSyncResult(
            added = toAdd.map { it.value.path }.filterNot { it in readded },
            updated = updated,
            removed = removed.map { it.path },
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
                row.source_order != sourceOrder.toLong()

        if (isChanged) {
            queries.updateChapterFromSource(
                title = chapter.title,
                scanlator = chapter.scanlator,
                chapter_number = chapter.chapterNumber,
                date_upload = chapter.dateUpload,
                source_order = sourceOrder.toLong(),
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
                read = replaced.any { it.read },
                bookmarked = false,
                scanlator = chapter.scanlator,
                bookmark_color = 0,
                blacklisted = false,
                // A re-uploaded chapter keeps its first fetch time so it does not show again in Updates.
                date_fetch = replaced.minOfOrNull { it.date_fetch } ?: staggeredFetch,
                date_upload = chapter.dateUpload,
                pages_left = 0,
                chapter_number = chapter.chapterNumber,
                memo = "{}",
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

    private fun writeDetails(
        work: Work,
        details: SourceWorkDetails,
        refreshCover: Boolean,
    ) {
        val sourceCover = details.thumbnailUrl?.takeIf { it.isNotBlank() }
        val cover =
            if (refreshCover ||
                work.thumbnail_url.isNullOrBlank()
            ) {
                sourceCover ?: work.thumbnail_url
            } else {
                work.thumbnail_url
            }

        // Null source values keep the stored ones, as J2K's SManga.copyFrom did.
        queries.updateWorkFromSource(
            title = details.title.ifBlank { work.title },
            artist = details.artist ?: work.artist,
            author = details.author ?: work.author,
            description = details.description ?: work.description,
            status = details.status.toLong(),
            thumbnail_url = cover,
            id = work.id,
        )

        // The contract has no null genre list; an empty one is read as "the source sent none".
        if (details.genres.isNotEmpty()) {
            queries.deleteWorkGenres(work.id)

            for ((position, genre) in details.genres.withIndex()) {
                queries.insertWorkGenre(work_id = work.id, position = position.toLong(), name = genre)
            }
        }
    }
}
