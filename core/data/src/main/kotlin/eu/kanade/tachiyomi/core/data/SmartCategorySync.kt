package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.database.Category
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.domain.library.TrackingStatus

/**
 * J2K's smart categories: a category bound to a tracker status (`tracker_status`) holds exactly the works whose
 * tracking has that status. A bound subcategory only takes part when its parent is one of the work's categories or
 * their ancestors, so a work filed under one branch is never pulled into another; a bound top-level category always
 * takes part.
 */
internal object SmartCategorySync {
    const val STATUS_NONE = 0
    const val STATUS_READING = 1
    const val STATUS_COMPLETED = 2
    const val STATUS_PLANNING = 3
    const val STATUS_ON_HOLD = 4
    const val STATUS_DROPPED = 5

    // J2K's precedence when trackers disagree: completed, reading, on hold, dropped, then planning.
    private val precedence = listOf(STATUS_COMPLETED, STATUS_READING, STATUS_ON_HOLD, STATUS_DROPPED, STATUS_PLANNING)

    fun statusOf(statuses: List<TrackingStatus>): Int {
        val buckets =
            statuses.mapNotNull { status ->
                when (status) {
                    TrackingStatus.COMPLETED -> STATUS_COMPLETED
                    TrackingStatus.READING -> STATUS_READING
                    TrackingStatus.ON_HOLD -> STATUS_ON_HOLD
                    TrackingStatus.DROPPED -> STATUS_DROPPED
                    TrackingStatus.PLANNED -> STATUS_PLANNING
                    TrackingStatus.REREADING -> null
                }
            }

        return precedence.firstOrNull { status -> status in buckets } ?: STATUS_NONE
    }

    /** The category names [membership] reaches: the categories themselves and every ancestor. */
    fun reachable(
        membership: Set<String>,
        parents: Map<String, String?>,
    ): Set<String> {
        val result = mutableSetOf<String>()

        for (start in membership) {
            var current: String? = start

            while (current != null && result.add(current)) {
                current = parents[current]
            }
        }

        return result
    }

    /** The membership after applying [status] to every eligible bound category; [categories] are of one kind. */
    fun apply(
        membership: Set<String>,
        categories: List<Category>,
        status: Int,
    ): Set<String> {
        val reachable =
            reachable(membership, categories.associate { category -> category.name to category.parent_name })
        val result = membership.toMutableSet()

        for (category in categories.filter { row -> row.tracker_status != STATUS_NONE.toLong() }) {
            val parent = category.parent_name
            val isEligible = parent == null || parent in reachable

            if (isEligible) {
                if (category.tracker_status == status.toLong()) result += category.name else result -= category.name
            }
        }

        return result
    }

    /** Applies the rule to one stored work; call it inside a transaction after its tracking changed. */
    fun sync(
        queries: LibraryQueries,
        workId: Long,
        kind: String,
    ) {
        val categories = queries.categories().executeAsList().filter { category -> category.kind == kind }

        if (categories.all { category -> category.tracker_status == STATUS_NONE.toLong() }) return

        val tracking = queries.trackingByWork(workId).executeAsList()

        if (tracking.isEmpty()) return

        val status =
            statusOf(
                tracking.mapNotNull { track ->
                    TrackingStatusMapper.map(syncId = track.sync_id.toInt(), status = track.status.toInt())
                },
            )
        val membership =
            queries
                .categoriesByWork(workId)
                .executeAsList()
                .filter { row -> row.kind == kind }
                .map { row -> row.name }
                .toSet()
        val updated = apply(membership = membership, categories = categories, status = status)
        val byName = categories.associateBy { category -> category.name }

        for (name in updated - membership) {
            byName[name]?.let { category -> queries.insertWorkCategory(work_id = workId, category_id = category.id) }
        }

        for (name in membership - updated) {
            byName[name]?.let { category -> queries.deleteWorkCategory(work_id = workId, category_id = category.id) }
        }
    }
}
