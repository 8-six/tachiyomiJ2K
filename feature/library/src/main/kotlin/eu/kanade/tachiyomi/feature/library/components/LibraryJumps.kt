package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable

/** The categories on the page in order, the place of each header in the list and the one on screen. */
@Immutable
internal data class LibraryJumps(
    val titles: List<String>,
    val headerIndexes: List<Int>,
    val current: Int,
)
