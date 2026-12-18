package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Changes the kind a work is stored with, for works saved with the wrong one; see [WorkKindConverter]. */
class WorkKindEditing internal constructor(
    queries: LibraryQueries,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val converter = WorkKindConverter(queries)

    /** Works of [sourceId] stored as [kind] whose kind the user did not lock. */
    suspend fun unlockedWorks(
        sourceId: Long,
        kind: MediaKind,
    ): List<WorkKey> =
        withContext(ioDispatcher) {
            converter.unlockedWorks(sourceId = sourceId, kind = kind)
        }

    /**
     * Stores a work as [to] when it is stored as [from], keeping its chapters, progress, history, tracking and
     * categories. False when it is missing, already another kind, locked by the user or part of a merge.
     */
    suspend fun convert(
        key: WorkKey,
        from: MediaKind,
        to: MediaKind,
    ): Boolean =
        withContext(ioDispatcher) {
            converter.convert(key = key, from = from, to = to)
        }

    /** J2K's "Read as book" or "Read as comic": stores the work as [kind] and locks it; see [WorkKindConverter]. */
    suspend fun readAs(
        key: WorkKey,
        kind: MediaKind,
    ): Boolean =
        withContext(ioDispatcher) {
            converter.readAs(key = key, to = kind)
        }
}
