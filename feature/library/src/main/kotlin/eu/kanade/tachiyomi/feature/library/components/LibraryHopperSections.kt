package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable

/**
 * Section names in order, the item index of each header in the grid and the position of the
 * section on screen, for the hopper.
 */
@Immutable
internal data class LibraryHopperSections(
    val titles: List<String>,
    val headerIndexes: List<Int>,
    val current: Int,
    // The entries of each section, or empty while the item counts are off.
    val counts: List<Int> = emptyList(),
    val isPreviousEnabled: Boolean = current > 0,
    val isNextEnabled: Boolean = current < titles.lastIndex,
)
