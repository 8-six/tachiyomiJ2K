package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/**
 * J2K's category sheet, when adding to the library asks or the user edits a work's categories; [names] are the work
 * kind's categories in their order.
 */
@Immutable
data class EntryCategoryPick(
    val names: List<String>,
    val selected: Set<String> = emptySet(),
    val isEdit: Boolean = false,
    /** How many parents up each name sits; a name that is not here is at the top. */
    val depths: Map<String, Int> = emptyMap(),
)
