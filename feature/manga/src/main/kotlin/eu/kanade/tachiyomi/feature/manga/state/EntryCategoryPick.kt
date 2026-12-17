package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** J2K's category sheet when adding to the library asks; [names] are the work kind's categories in their order. */
@Immutable
data class EntryCategoryPick(
    val names: List<String>,
    val selected: Set<String> = emptySet(),
)
