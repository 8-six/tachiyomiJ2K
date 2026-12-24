package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** The works picked in the merge search, and what merging them led to, which the app reads once. */
@Immutable
data class MergePickUiState(
    /** In the order they were picked, which is the order they join the merge in. */
    val picked: List<WorkKey> = emptyList(),
    /** The work that is merged into and what is in it already: none of them can be picked. */
    val members: Set<WorkKey> = emptySet(),
    val isMerging: Boolean = false,
    val result: MergePickResult? = null,
)
