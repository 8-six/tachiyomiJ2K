package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey

internal data class LibraryRestoreOutcome(
    val summary: RestoreSummary,
    val acceptedKeys: Set<WorkKey>,
    val restoredSearchMetadata: Int,
    val restoredMergedMembers: Int,
)
