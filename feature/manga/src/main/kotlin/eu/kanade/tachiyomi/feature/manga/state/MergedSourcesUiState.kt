package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

@Immutable
data class MergedSourcesUiState(
    val rows: List<MergedSourceRow> = emptyList(),
    val isLoading: Boolean = true,
    /** The member whose removal waits for the user's confirmation. */
    val pendingRemoval: MergedSourceRow? = null,
    val isUnmergeAsked: Boolean = false,
    /** The work that took the merge's place after an unmerge; the app opens it once. */
    val restoredKey: WorkKey? = null,
) {
    // A merge keeps at least one member; unmerging is the way to end it.
    val isRemovable: Boolean get() = rows.size > 1
}
