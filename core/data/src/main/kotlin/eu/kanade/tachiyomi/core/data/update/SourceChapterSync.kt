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
import kotlinx.coroutines.withContext

/**
 * Writes a source's chapter list and details over the stored work, as J2K's `syncChaptersWithSource` did.
 * [isDuplicateReadMarked] is read on every sync, so a change of the setting acts at once.
 */
class SourceChapterSync(
    database: TachiDatabase,
    private val ioDispatcher: CoroutineDispatcher,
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
                        writer.write(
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

    override suspend fun updateCover(
        key: WorkKey,
        thumbnailUrl: String,
    ): Boolean =
        withContext(ioDispatcher) {
            queries
                .updateWorkThumbnail(thumbnail_url = thumbnailUrl, source_id = key.sourceId, path = key.path)
                .value > 0L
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
