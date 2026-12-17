package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** J2K's "Edit" of a work: title, credits, description, status, genres and a custom cover. */
class WorkCustomEditing internal constructor(
    queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val editor = WorkCustomEditor(queries)

    /** The user's overrides of the work, with the custom cover bytes, or null when nothing is edited. */
    suspend fun info(key: WorkKey): WorkCustomInfo? =
        withContext(ioDispatcher) {
            editor.read(key)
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
            editor.edit(key = key, info = info, cover = cover)
        }
}
