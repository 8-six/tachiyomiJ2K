package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * J2K's "Edit" of a work: title, credits, description, status, genres and a custom cover. An edit of a work that lives
 * in [files] is written there too, after the database, which stays the one that shows.
 */
class WorkCustomEditing internal constructor(
    private val queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
    private val files: WorkFiles? = null,
) {
    private val editor = WorkCustomEditor(queries)

    /**
     * The user's overrides of the work, or null when nothing is edited. [withCover] false skips the cover
     * bytes and keeps only [WorkCustomInfo.hasCover].
     */
    suspend fun info(
        key: WorkKey,
        withCover: Boolean = true,
    ): WorkCustomInfo? =
        withContext(ioDispatcher) {
            editor.read(key = key, withCover = withCover)
        }

    /** Only the custom cover bytes, for the image loader; null when the work has none. */
    suspend fun cover(key: WorkKey): ByteArray? =
        withContext(ioDispatcher) {
            queries.customCoverByWorkKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()?.cover
        }

    /**
     * Saves the overrides in [info] over the source metadata. Values equal to the source fall back to it,
     * and a cover over [WorkCustomCover.MAX_BYTES] is refused before anything is written.
     */
    suspend fun edit(
        key: WorkKey,
        info: WorkCustomInfo,
        cover: CoverChange = CoverChange.Keep,
    ): WorkEditResult =
        withContext(ioDispatcher) {
            val kept = files?.takeIf { it.isKeptInFiles(key) }
            val before = kept?.let { editor.shownDetails(key) }
            val result = editor.edit(key = key, info = info, cover = cover)

            if (kept != null && result == WorkEditResult.SAVED) {
                val after = editor.shownDetails(key)

                if (after != null && after != before) kept.saveDetails(key = key, details = after)
                if (cover is CoverChange.Replace) kept.saveCover(key = key, bytes = cover.bytes)
            }

            result
        }

    /**
     * J2K's "Set as cover" of a reader page: replaces only the custom cover and keeps the other overrides. A source
     * work outside the library is refused, as J2K asks to add it first.
     */
    suspend fun setCover(
        key: WorkKey,
        bytes: ByteArray,
    ): WorkCoverResult =
        withContext(ioDispatcher) {
            val result = editor.setCover(key = key, bytes = bytes)

            if (result == WorkCoverResult.SAVED && files?.isKeptInFiles(key) == true) {
                files.saveCover(key = key, bytes = bytes)
            }

            result
        }

    /** What the last sync wrote in each detail of the work, keyed by the detail; see [setSynced]. */
    suspend fun synced(key: WorkKey): Map<String, String> =
        withContext(ioDispatcher) {
            queries
                .syncedDetailsByWorkKey(source_id = key.sourceId, path = key.path)
                .executeAsList()
                .associate { row -> row.detail to row.value_ }
        }

    /**
     * Keeps the [values] a sync from the trackers just saved, so a later one can tell them from what the user typed.
     * Details missing from [values] keep what they had.
     */
    suspend fun setSynced(
        key: WorkKey,
        values: Map<String, String>,
    ): Unit =
        withContext(ioDispatcher) {
            queries.transaction {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) {
                    values.forEach { (detail, value) ->
                        queries.setWorkSyncedDetail(work_id = work.id, detail = detail, value_ = value)
                    }
                }
            }
        }
}
