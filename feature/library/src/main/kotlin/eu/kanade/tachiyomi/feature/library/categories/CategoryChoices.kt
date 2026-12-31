package eu.kanade.tachiyomi.feature.library.categories

import eu.kanade.tachiyomi.feature.library.R

// J2K's smart category statuses, by their stored `tracker_status` value.
internal val TrackerStatuses =
    listOf(
        0 to R.string.library_category_status_none,
        1 to R.string.library_category_status_reading,
        2 to R.string.library_category_status_completed,
        3 to R.string.library_category_status_planning,
        4 to R.string.library_category_status_on_hold,
        5 to R.string.library_category_status_dropped,
    )

// J2K's category update schedules in hours; 0 follows the global one.
internal val UpdateIntervals =
    listOf(
        0 to R.string.library_category_interval_global,
        6 to R.string.library_category_interval_6h,
        12 to R.string.library_category_interval_12h,
        24 to R.string.library_category_interval_daily,
        48 to R.string.library_category_interval_2d,
        72 to R.string.library_category_interval_3d,
        168 to R.string.library_category_interval_weekly,
    )

internal val CategoryFlag.label: Int
    get() =
        when (this) {
            CategoryFlag.DEFAULT -> R.string.library_category_flag_default
            CategoryFlag.INCLUDED -> R.string.library_category_flag_included
            CategoryFlag.EXCLUDED -> R.string.library_category_flag_excluded
        }

/** The categories that can hold [row]: neither itself nor one of its descendants, so no cycle forms. */
internal fun CategoryRows.parentOptions(row: CategoryRow): List<String> {
    val blocked = mutableSetOf(row.name)
    var frontier = setOf(row.name)

    while (frontier.isNotEmpty()) {
        frontier =
            items.filter { other -> other.details.parentName in frontier }.map { other -> other.name }.toSet() - blocked
        blocked += frontier
    }

    return items.map { other -> other.name }.filterNot { name -> name in blocked }
}
