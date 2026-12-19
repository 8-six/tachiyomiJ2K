package eu.kanade.tachiyomi.domain.chapter

import eu.kanade.tachiyomi.domain.library.SmartMergeMode

/**
 * What J2K's scanlator sheet saves. [priority] is null when the order was not touched and empty when it was reset to
 * the coverage order.
 */
data class ScanlatorEdit(
    val mergeMode: SmartMergeMode,
    val priority: List<String>?,
    val hidden: Set<String>,
)
