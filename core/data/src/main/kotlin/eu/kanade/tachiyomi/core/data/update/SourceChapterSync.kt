package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.database.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Writes a source's chapter list and details over the stored work, as J2K's `syncChaptersWithSource` did.
 * [isDuplicateReadMarked] is read on every sync, so a change of the setting acts at once.
 */
class SourceChapterSync(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
    private val downloads: DownloadRenames? = null,
    isDuplicateReadMarked: () -> Boolean = { false },
) : LibraryChapterSync {
    private val queries: LibraryQueries = database.libraryQueries
    private val writer = ChapterListWriter(queries, isDuplicateReadMarked)

    override suspend fun syncChapters(
        key: WorkKey,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult? =
        withContext(ioDispatcher) {
            val written =
                queries.transactionWithResult {
                    queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()?.let { work ->
                        work.title to write(work = work, chapters = chapters, fetchedAt = fetchedAt)
                    }
                }

            written?.let { (title, result) ->
                downloads.follow(key = key, workTitle = title, result = result)
                result
            }
        }

    override suspend fun updateDetails(
        key: WorkKey,
        details: SourceWorkDetails,
        refreshCover: Boolean,
    ): Boolean =
        withContext(ioDispatcher) {
            val oldTitle =
                queries.transactionWithResult {
                    queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()?.let { work ->
                        writeDetails(work = work, details = details, refreshCover = refreshCover)
                        work.title
                    }
                }

            if (oldTitle != null && details.title.isNotBlank() && details.title != oldTitle) {
                // The title is stored: stopping now would leave the downloads under the old one.
                withContext(NonCancellable) {
                    downloads?.renameWork(key = key, oldTitle = oldTitle, title = details.title)
                }
            }

            oldTitle != null
        }

    override suspend fun updateCover(
        key: WorkKey,
        thumbnailUrl: String,
    ): Boolean =
        withContext(ioDispatcher) {
            queries
                .updateWorkThumbnail(thumbnail_url = thumbnailUrl, source_id = key.sourceId, path = key.path)
                .value > 0L
        }

    private fun write(
        work: Work,
        chapters: List<SourceChapter>,
        fetchedAt: Long,
    ): ChapterSyncResult =
        if (chapters.isEmpty()) {
            ChapterSyncResult()
        } else {
            writer.write(work = work, chapters = chapters.distinctBy { it.path }, fetchedAt = fetchedAt)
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
            update_strategy = details.updateStrategy.ordinal.toLong(),
            id = work.id,
        )
        details.memo?.let { memo -> queries.updateWorkMemo(memo = memo, source_id = work.source_id, path = work.path) }

        // The contract has no null genre list; an empty one is read as "the source sent none".
        if (details.genres.isNotEmpty()) {
            queries.deleteWorkGenres(work.id)

            for ((position, genre) in details.genres.withIndex()) {
                queries.insertWorkGenre(work_id = work.id, position = position.toLong(), name = genre)
            }
        }
    }
}
