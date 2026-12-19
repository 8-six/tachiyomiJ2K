package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** A run of Recents rows; [group] is null in the ungrouped view, which has no headers. */
@Immutable
data class RecentsSection(
    val group: RecentsGroup?,
    val entries: List<RecentsEntry>,
)
