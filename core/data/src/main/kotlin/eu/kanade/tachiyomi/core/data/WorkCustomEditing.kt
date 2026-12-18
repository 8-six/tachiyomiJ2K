package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** J2K's "Edit" of a work: title, credits, description, status, genres and a custom cover. */
class WorkCustomEditing internal constructor(
    private val queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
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
            editor.edit(key = key, info = info, cover = cover)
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
            editor.setCover(key = key, bytes = bytes)
        }
}
