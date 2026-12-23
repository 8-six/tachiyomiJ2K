package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.database.Work as WorkRow

/**
 * Writes the user's overrides over the source metadata, as J2K's edit dialog does: a value equal to
 * the source one, or blank, falls back to the source, and a row with nothing left is deleted.
 */
internal class WorkCustomEditor(
    private val queries: LibraryQueries,
) {
    fun read(
        key: WorkKey,
        withCover: Boolean,
    ): WorkCustomInfo? =
        queries.transactionWithResult {
            queries
                .workByKey(source_id = key.sourceId, path = key.path)
                .executeAsOneOrNull()
                ?.let { row -> mapCustomInfo(queries = queries, workId = row.id, includeCovers = withCover) }
        }

    /** The details of the work as they show, for the files of a local title; null when the work is missing. */
    fun shownDetails(key: WorkKey): WorkFileDetails? =
        queries.transactionWithResult {
            queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()?.let { row ->
                val custom = mapCustomInfo(queries = queries, workId = row.id, includeCovers = false)

                WorkFileDetails(
                    title = custom?.title ?: row.title,
                    author = custom?.author ?: row.author,
                    artist = custom?.artist ?: row.artist,
                    description = custom?.description ?: row.description,
                    genres = custom?.genres ?: queries.genresByWork(row.id).executeAsList(),
                    status = custom?.status ?: row.status.toInt(),
                )
            }
        }

    fun edit(
        key: WorkKey,
        info: WorkCustomInfo,
        cover: CoverChange,
    ): WorkEditResult {
        val isTooLarge = cover is CoverChange.Replace && cover.bytes.size > WorkCustomCover.MAX_BYTES

        return if (isTooLarge) {
            WorkEditResult.COVER_TOO_LARGE
        } else {
            queries.transactionWithResult {
                val row = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (row == null) {
                    WorkEditResult.MISSING
                } else {
                    write(row = row, info = overridesOf(row, info), cover = coverBytes(row.id, cover))
                    WorkEditResult.SAVED
                }
            }
        }
    }

    fun setCover(
        key: WorkKey,
        bytes: ByteArray,
    ): WorkCoverResult =
        if (bytes.size > WorkCustomCover.MAX_BYTES) {
            WorkCoverResult.TOO_LARGE
        } else {
            queries.transactionWithResult {
                val row = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                when {
                    row == null -> {
                        WorkCoverResult.MISSING
                    }

                    // J2K edits a source work's cover only once it is in the library; a local title always.
                    !row.favorite && row.source_id != LOCAL_SOURCE_ID -> {
                        WorkCoverResult.NOT_IN_LIBRARY
                    }

                    else -> {
                        val info = mapCustomInfo(queries = queries, workId = row.id, includeCovers = false)

                        write(row = row, info = info ?: WorkCustomInfo(), cover = bytes)
                        WorkCoverResult.SAVED
                    }
                }
            }
        }

    private fun coverBytes(
        workId: Long,
        cover: CoverChange,
    ): ByteArray? =
        when (cover) {
            CoverChange.Keep -> queries.customInfoWithCoverByWork(workId).executeAsOneOrNull()?.cover
            CoverChange.Remove -> null
            is CoverChange.Replace -> cover.bytes
        }

    private fun overridesOf(
        row: WorkRow,
        info: WorkCustomInfo,
    ): WorkCustomInfo {
        val sourceGenres = queries.genresByWork(row.id).executeAsList()
        val genres =
            info.genres?.run {
                asSequence()
                    .map(String::trim)
                    .filter(String::isNotEmpty)
                    .distinctBy(String::lowercase)
                    .toList()
            }

        return WorkCustomInfo(
            title = overrideOf(value = info.title, source = row.title),
            author = overrideOf(value = info.author, source = row.author),
            artist = overrideOf(value = info.artist, source = row.artist),
            description = overrideOf(value = info.description, source = row.description),
            genres = genres?.takeUnless { it == sourceGenres },
            status = info.status?.takeUnless { it.toLong() == row.status },
        )
    }

    private fun write(
        row: WorkRow,
        info: WorkCustomInfo,
        cover: ByteArray?,
    ) {
        queries.deleteWorkCustomGenres(row.id)

        if (cover == null && !info.hasMetadataOverrides) {
            queries.deleteWorkCustomInfo(row.id)
        } else {
            queries.insertWorkCustomInfo(
                work_id = row.id,
                title = info.title,
                artist = info.artist,
                author = info.author,
                description = info.description,
                status = info.status?.toLong(),
                genres_overridden = if (info.genres == null) 0L else 1L,
                cover = cover,
            )

            for ((index, genre) in info.genres.orEmpty().withIndex()) {
                queries.insertWorkCustomGenre(work_id = row.id, position = index.toLong(), name = genre)
            }
        }
    }

    private fun overrideOf(
        value: String?,
        source: String?,
    ): String? = value?.run { trim().takeUnless { it.isEmpty() || it == source?.trim() } }

    private companion object {
        const val LOCAL_SOURCE_ID = 0L
    }
}
