package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import java.util.Locale

/**
 * J2K's bulk edit of status, series type and tags, written as the same overrides the single edit keeps. A series
 * type is a tag in J2K, so setting one swaps the type tags, and a new type resets the reading mode.
 */
internal class WorkBulkEditor(
    private val queries: LibraryQueries,
) {
    fun state(
        keys: Collection<WorkKey>,
        sourceNames: Map<Long, String>,
    ): WorkBulkEditState =
        queries.transactionWithResult {
            val works = keys.distinct().mapNotNull(::read)

            if (works.isEmpty()) WorkBulkEditState() else stateOf(works = works, sourceNames = sourceNames)
        }

    fun edit(
        keys: Collection<WorkKey>,
        edit: WorkBulkEdit,
        sourceNames: Map<Long, String>,
    ): WorkEditSnapshot =
        queries.transactionWithResult {
            val changes = Changes(edit)
            val backups =
                keys.distinct().mapNotNull { key ->
                    read(key)?.let { work -> changes.apply(work = work, sourceName = sourceNames[key.sourceId]) }
                }

            WorkEditSnapshot(backups)
        }

    /** Puts each work's overrides back as [snapshot] kept them; works gone since then are skipped. */
    fun restore(snapshot: WorkEditSnapshot) {
        queries.transaction {
            for (backup in snapshot.works) {
                val row =
                    queries.workByKey(source_id = backup.key.sourceId, path = backup.key.path).executeAsOneOrNull()

                if (row != null) {
                    val custom = backup.custom

                    writeOverrides(
                        workId = row.id,
                        base = custom,
                        status = custom?.status,
                        genres = custom?.genres,
                    )
                    queries.updateWorkViewerFlags(viewer_flags = backup.viewerFlags, id = row.id)
                }
            }
        }
    }

    private fun read(key: WorkKey): BulkWork? {
        val row = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull() ?: return null

        return BulkWork(
            key = key,
            id = row.id,
            sourceStatus = row.status.toInt(),
            viewerFlags = row.viewer_flags,
            sourceGenres = queries.genresByWork(row.id).executeAsList(),
            custom = mapCustomInfo(queries = queries, workId = row.id, includeCovers = false),
        )
    }

    private fun stateOf(
        works: List<BulkWork>,
        sourceNames: Map<Long, String>,
    ): WorkBulkEditState {
        val commonType =
            works
                .map { work -> SeriesTypeClassifier.classify(work.genres, sourceNames[work.key.sourceId]) }
                .distinct()
                .singleOrNull()
        val shared =
            sharedOf(works.map(BulkWork::genres)).map { tag ->
                WorkBulkTag(name = tag, isCustom = works.all { work -> work.customTags.any { it.sameTag(tag) } })
            }

        return WorkBulkEditState(
            commonStatus = works.map(BulkWork::status).distinct().singleOrNull(),
            commonSeriesType = commonType,
            sharedTags = shared,
            sourceSharedTags = sharedOf(works.map(BulkWork::sourceGenres)).map(::WorkBulkTag),
        )
    }

    // Keeps the edited fields and the cover; a row with nothing left over the source goes, as in the single edit.
    private fun writeOverrides(
        workId: Long,
        base: WorkCustomInfo?,
        status: Int?,
        genres: List<String>?,
    ) {
        val existing = queries.customInfoByWork(workId).executeAsOneOrNull()
        val next = (base ?: WorkCustomInfo()).copy(status = status, genres = genres)
        val hasCover = existing != null && existing.has_cover != 0L

        queries.deleteWorkCustomGenres(workId)

        when {
            !next.hasMetadataOverrides && !hasCover -> {
                queries.deleteWorkCustomInfo(workId)
            }

            existing == null -> {
                queries.insertWorkCustomInfo(
                    work_id = workId,
                    title = next.title,
                    artist = next.artist,
                    author = next.author,
                    description = next.description,
                    status = next.status?.toLong(),
                    genres_overridden = if (next.genres == null) 0L else 1L,
                    cover = null,
                )
            }

            else -> {
                queries.updateWorkCustomStatusGenres(
                    status = next.status?.toLong(),
                    genres_overridden = if (next.genres == null) 0L else 1L,
                    work_id = workId,
                )
            }
        }

        if (next.hasMetadataOverrides || hasCover) {
            for ((index, genre) in next.genres.orEmpty().withIndex()) {
                queries.insertWorkCustomGenre(work_id = workId, position = index.toLong(), name = genre)
            }
        }
    }

    private inner class Changes(
        private val edit: WorkBulkEdit,
    ) {
        private val added = cleanTags(edit.addedTags)
        private val removed = cleanTags(edit.removedTags)

        /** Writes the edit over [work]; returns its old overrides, or null when nothing changed. */
        fun apply(
            work: BulkWork,
            sourceName: String?,
        ): WorkEditBackup? {
            val tags = tagsOf(work)
            val typed = typedTags(work = work, tags = tags, sourceName = sourceName)
            val isTagChange = edit.areTagsReset || !sameTags(first = typed, second = work.genres)
            val genres =
                if (isTagChange) {
                    typed.takeUnless { candidate ->
                        sameTags(first = candidate, second = work.sourceGenres)
                    }
                } else {
                    work.custom?.genres
                }

            val status =
                when {
                    edit.isStatusReset -> null
                    edit.status != null -> edit.status.takeUnless { it == work.sourceStatus }
                    else -> work.custom?.status
                }

            val isViewerReset = work.viewerFlags != 0L && isTypeChanged(work = work, sourceName = sourceName)
            val isChanged = genres != work.custom?.genres || status != work.custom?.status || isViewerReset

            return if (isChanged) {
                writeOverrides(workId = work.id, base = work.custom, status = status, genres = genres)

                if (isViewerReset) queries.updateWorkViewerFlags(viewer_flags = 0L, id = work.id)
                WorkEditBackup(key = work.key, custom = work.custom, viewerFlags = work.viewerFlags)
            } else {
                null
            }
        }

        private fun tagsOf(work: BulkWork): List<String> {
            val base = if (edit.areTagsReset) work.sourceGenres else work.genres
            val kept = base.filterNot { tag -> removed.any { it.sameTag(tag) } }

            return kept + added.filter { tag -> kept.none { it.sameTag(tag) } }
        }

        private fun typedTags(
            work: BulkWork,
            tags: List<String>,
            sourceName: String?,
        ): List<String> {
            val type = edit.seriesType

            return when {
                edit.isSeriesTypeReset -> defaultTypeTags(sourceTags = work.sourceGenres, tags = tags)
                type == null || SeriesTypeClassifier.classify(tags, sourceName) == type -> tags
                else -> tags.filterNot(SeriesTypeClassifier::isSeriesTag) + SeriesTypeClassifier.tagOf(type)
            }
        }

        // J2K resets the reading mode when the type the work is read as changes.
        private fun isTypeChanged(
            work: BulkWork,
            sourceName: String?,
        ): Boolean {
            val target: SeriesType? =
                if (edit.isSeriesTypeReset) {
                    SeriesTypeClassifier.classify(work.sourceGenres, sourceName)
                } else {
                    edit.seriesType
                }

            return target != null && target != SeriesTypeClassifier.classify(work.genres, sourceName)
        }
    }

    private data class BulkWork(
        val key: WorkKey,
        val id: Long,
        val sourceStatus: Int,
        val viewerFlags: Long,
        val sourceGenres: List<String>,
        val custom: WorkCustomInfo?,
    ) {
        val genres: List<String> get() = custom?.genres ?: sourceGenres
        val status: Int get() = custom?.status ?: sourceStatus
        val customTags: List<String>
            get() = custom?.genres.orEmpty().filter { tag -> sourceGenres.none { it.sameTag(tag) } }
    }
}

// The source's type tags come back; when they were the only change, the source list comes back whole.
private fun defaultTypeTags(
    sourceTags: List<String>,
    tags: List<String>,
): List<String> {
    val kept = tags.filterNot(SeriesTypeClassifier::isSeriesTag)

    return if (sameTags(first = kept, second = sourceTags.filterNot(SeriesTypeClassifier::isSeriesTag))) {
        sourceTags
    } else {
        kept + sourceTags.filter { tag -> SeriesTypeClassifier.isSeriesTag(tag) && kept.none { it.sameTag(tag) } }
    }
}

private fun sharedOf(lists: List<List<String>>): List<String> =
    lists
        .first()
        .filter { tag -> lists.drop(1).all { other -> other.any { it.sameTag(tag) } } }
        .distinctBy { tag -> tag.lowercase(Locale.ROOT) }

private fun cleanTags(tags: List<String>): List<String> =
    tags
        .asSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinctBy { tag -> tag.lowercase(Locale.ROOT) }
        .toList()

private fun sameTags(
    first: List<String>,
    second: List<String>,
): Boolean = first.size == second.size && first.zip(second).all { (a, b) -> a.sameTag(b) }

private fun String.sameTag(other: String): Boolean = equals(other, ignoreCase = true)
