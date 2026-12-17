package eu.kanade.tachiyomi.core.data

/** One category a work sat in, with its manual position there. */
data class WorkMembership(
    val category: CategoryKey,
    val position: Long?,
)
