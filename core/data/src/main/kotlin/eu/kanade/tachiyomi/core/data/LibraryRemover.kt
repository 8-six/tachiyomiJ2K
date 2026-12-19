package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.domain.WorkKey

/** J2K's library "Remove from library" over many works, keeping their categories for undo. */
internal class LibraryRemover(
    private val queries: LibraryQueries,
) {
    /** Takes each of [keys] that is in the library out of it; returns their categories before. */
    fun remove(keys: Collection<WorkKey>): MembershipSnapshot =
        queries.transactionWithResult {
            val removed = mutableMapOf<WorkKey, List<WorkMembership>>()

            for (key in keys.distinct()) {
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null && work.favorite) {
                    removed[key] = queries.membershipsOf(work.id)
                    queries.updateWorkFavorite(favorite = false, id = work.id)
                    queries.deleteWorkMemberships(work_id = work.id)
                }
            }

            MembershipSnapshot(memberships = removed)
        }

    /** Puts the works of [snapshot] back in the library and in the categories they had. */
    fun restore(snapshot: MembershipSnapshot) {
        queries.transaction {
            snapshot.memberships.keys.forEach { key ->
                val work = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOneOrNull()

                if (work != null) queries.updateWorkFavorite(favorite = true, id = work.id)
            }

            queries.restoreMemberships(snapshot)
        }
    }
}
