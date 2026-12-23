package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.data.MembershipSnapshot
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A work removed from the library while J2K's Undo is offered; its downloads go once the offer is gone. */
internal class LibraryRemoval(
    private val library: SourceLibrary,
) {
    private var pending: Pair<WorkKey, MembershipSnapshot>? = null

    suspend fun remove(key: WorkKey) {
        val snapshot = library.remove(key)

        settle()
        pending = key to snapshot
    }

    /** Takes the removal to restore, so what follows the Undo finds nothing to delete. */
    fun taken(): MembershipSnapshot? = pending?.second.also { pending = null }

    /** A work added again keeps its files: nothing is left to undo or delete for it. */
    fun forget(key: WorkKey) {
        if (pending?.first == key) pending = null
    }

    fun settle() {
        pending?.let { (key, _) -> library.deleteRemovedDownloads(key) }
        pending = null
    }
}
