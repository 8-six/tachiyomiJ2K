package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** A search that picks works instead of opening them: the [picked] ones and the [merged] ones are marked. */
@Immutable
data class GlobalSearchPick(
    val picked: Set<WorkKey> = emptySet(),
    /** The works that are merged already, which cannot be picked. */
    val merged: Set<WorkKey> = emptySet(),
    /** What is done with the picks, under the results. */
    val bar: @Composable () -> Unit = {},
)
