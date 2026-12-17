package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable

/** The two labels of a J2K filter group, such as `Downloaded` and `Not downloaded`. */
@Immutable
internal data class LibraryFilterLabels(
    val first: String,
    val second: String,
)
