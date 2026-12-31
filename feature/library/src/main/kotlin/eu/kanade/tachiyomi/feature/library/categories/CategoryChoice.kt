package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.runtime.Immutable

/** The options of a page of the menu, the one that is chosen and what a pick does. */
@Immutable
internal data class CategoryChoice(
    val options: List<String>,
    val selected: Int,
    val onSelect: (Int) -> Unit,
    val icons: List<Int> = emptyList(),
)
