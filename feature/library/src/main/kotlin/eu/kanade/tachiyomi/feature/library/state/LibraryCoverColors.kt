package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryCoverColors(
    val dominant: Int,
    val text: Int,
)
