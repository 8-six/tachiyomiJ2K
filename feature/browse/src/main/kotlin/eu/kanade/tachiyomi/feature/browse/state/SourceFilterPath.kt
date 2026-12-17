package eu.kanade.tachiyomi.feature.browse.state

/** Where a filter sits in a source's list: its index, and the index of a child when it is inside a group. */
data class SourceFilterPath(
    val index: Int,
    val child: Int? = null,
)
