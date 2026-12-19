package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

/** The rows of J2K's "Move to categories", grouped by kind in library order. */
@Immutable
data class LibraryCategoryPicks(
    val items: List<LibraryCategoryPick> = emptyList(),
)
