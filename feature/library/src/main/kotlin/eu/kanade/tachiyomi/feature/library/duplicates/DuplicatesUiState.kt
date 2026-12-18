package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.runtime.Immutable

/** The duplicates page: every group of works with the same title, as `LibraryDuplicates` finds them. */
@Immutable
data class DuplicatesUiState(
    val isLoading: Boolean = true,
    val groups: List<DuplicateGroup> = emptyList(),
)
