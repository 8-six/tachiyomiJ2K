package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** The per-work choices J2K keeps on the work row; each returns false when the work is not stored. */
class WorkChapterSettings internal constructor(
    private val queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
) {
    /** Writes J2K's `chapter_flags`, built with `ChapterFlags`. */
    suspend fun setChapterFlags(
        key: WorkKey,
        flags: Int,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) queries.updateWorkChapterFlags(chapter_flags = flags.toLong(), id = work.id)

                work != null
            }
        }

    /** Writes J2K's `viewer_flags`: the reader's reading mode and orientation for this work. */
    suspend fun setViewerFlags(
        key: WorkKey,
        flags: Int,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) queries.updateWorkViewerFlags(viewer_flags = flags.toLong(), id = work.id)

                work != null
            }
        }

    suspend fun setScanlators(
        key: WorkKey,
        settings: ScanlatorSettings,
    ): Boolean =
        withContext(ioDispatcher) {
            queries.transactionWithResult {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) {
                    queries.updateWorkScanlators(
                        filtered_scanlators = settings.storedHidden,
                        scanlator_priority = settings.storedPriority,
                        smart_merge_mode = settings.storedMergeMode.toLong(),
                        id = work.id,
                    )
                }

                work != null
            }
        }
}
