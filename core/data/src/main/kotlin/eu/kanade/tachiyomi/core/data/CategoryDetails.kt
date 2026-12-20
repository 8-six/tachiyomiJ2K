package eu.kanade.tachiyomi.core.data

/**
 * The fields of J2K's Manage category beyond the name: the parent category, the tracker status a smart category
 * follows (0 none) and the update schedule in hours (0 follows the global one).
 */
data class CategoryDetails(
    val parentName: String? = null,
    val trackerStatus: Int = 0,
    val updateInterval: Int = 0,
)
