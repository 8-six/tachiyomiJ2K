package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.WorkKey

/** Works removed from the library while J2K's Undo is offered; their downloads go once the offer is gone. */
internal class LibraryRemoval(
    private val library: SourceLibrary,
) {
    private var pending: Pair<Set<WorkKey>, MembershipSnapshot>? = null

    suspend fun remove(keys: Set<WorkKey>) {
        val snapshot = library.remove(keys)

        settle()
        pending = keys to snapshot
    }

    /** Takes the removal to restore, so what follows the Undo finds nothing to delete. */
    fun taken(): MembershipSnapshot? = pending?.second.also { pending = null }

    /** A work added again keeps its files. Nothing is left to undo then, so the other removed works lose theirs. */
    fun forget(keys: Set<WorkKey>) {
        val removed = pending?.first ?: return

        if (removed.none { key -> key in keys }) return

        pending = null
        library.deleteRemovedDownloads(removed - keys)
    }

    fun settle() {
        pending?.let { (keys, _) -> library.deleteRemovedDownloads(keys) }
        pending = null
    }
}
