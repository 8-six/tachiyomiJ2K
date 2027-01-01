package eu.kanade.tachiyomi.core.data.migration

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.domain.chapter.ChapterNumberRecognition
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineCandidate
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineChapter
import eu.kanade.tachiyomi.domain.migration.MigrationOnlineDestination
import eu.kanade.tachiyomi.core.database.Work as WorkRow

internal class MigrationDestinationImporter(
    private val queries: LibraryQueries,
) {
    fun import(
        candidate: MigrationOnlineCandidate,
        destination: MigrationOnlineDestination,
    ): Boolean {
        val existing = queries.workByKey(candidate.key.sourceId, candidate.key.path).executeAsOneOrNull()

        if (existing != null && existing.kind != candidate.kind.name) return false

        val workId = writeWork(candidate = candidate, destination = destination, existing = existing)

        (destination.memo ?: candidate.memo)?.let { memo ->
            queries.updateWorkMemo(memo = memo, source_id = candidate.key.sourceId, path = candidate.key.path)
        }

        writeGenres(workId = workId, genres = destination.genres)
        writeChapters(
            workId = workId,
            workTitle = destination.title.ifBlank { candidate.title },
            chapters = destination.chapters,
        )

        return true
    }

    private fun writeWork(
        candidate: MigrationOnlineCandidate,
        destination: MigrationOnlineDestination,
        existing: WorkRow?,
    ): Long {
        val title = destination.title.ifBlank { candidate.title }
        val author = destination.author ?: candidate.author

        if (existing == null) {
            queries.insertWork(
                source_id = candidate.key.sourceId,
                path = candidate.key.path,
                title = title,
                kind = candidate.kind.name,
                favorite = false,
                artist = destination.artist,
                author = author,
                description = destination.description,
                status = destination.status.toLong(),
                thumbnail_url = destination.thumbnailUrl,
                date_added = 0L,
                chapter_flags = 0L,
                viewer_flags = 0L,
            )

            return checkNotNull(queries.workByKey(candidate.key.sourceId, candidate.key.path).executeAsOneOrNull()) {
                "Inserted destination is missing: ${candidate.key.sourceId}:${candidate.key.path}"
            }.id
        }

        val status = if (destination.status != 0) destination.status.toLong() else existing.status

        queries.updateWork(
            title = title,
            favorite = existing.favorite,
            artist = destination.artist ?: existing.artist,
            author = author ?: existing.author,
            description = destination.description ?: existing.description,
            status = status,
            thumbnail_url = destination.thumbnailUrl ?: existing.thumbnail_url,
            date_added = existing.date_added,
            chapter_flags = existing.chapter_flags,
            viewer_flags = existing.viewer_flags,
            id = existing.id,
        )

        return existing.id
    }

    private fun writeGenres(
        workId: Long,
        genres: List<String>,
    ) {
        val distinct =
            genres
                .asSequence()
                .map { genre -> genre.trim() }
                .filter { genre -> genre.isNotEmpty() }
                .distinct()
                .toList()

        if (distinct.isEmpty()) return

        queries.deleteWorkGenres(workId)

        for ((index, genre) in distinct.withIndex()) {
            queries.insertWorkGenre(
                work_id = workId,
                position = index.toLong(),
                name = genre,
            )
        }
    }

    // As the refresh of a work writes them, so the destination has its dates and numbers before its first one.
    private fun writeChapters(
        workId: Long,
        workTitle: String,
        chapters: List<MigrationOnlineChapter>,
    ) {
        for (chapter in chapters) {
            if (chapter.path.isBlank()) continue

            val stored = queries.chapterByKey(workId, chapter.path).executeAsOneOrNull()

            if (stored == null) {
                queries.insertChapterRecord(
                    work_id = workId,
                    path = chapter.path,
                    title = chapter.title.ifBlank { chapter.path },
                    source_order = chapter.sourceOrder,
                    position = 0L,
                    read = false,
                    bookmarked = false,
                    scanlator = chapter.scanlator,
                    bookmark_color = 0L,
                    blacklisted = false,
                    date_fetch = 0L,
                    date_upload = chapter.dateUpload,
                    pages_left = 0L,
                    chapter_number =
                        chapter.chapterNumber
                            ?: ChapterNumberRecognition.recognize(chapterName = chapter.title, workTitle = workTitle),
                    memo = chapter.memo,
                )
            } else if (stored.memo != chapter.memo) {
                queries.updateChapterMemo(memo = chapter.memo, work_id = workId, path = chapter.path)
            }
        }
    }
}
