package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryFilterOptions(
    val sources: List<LibrarySourceOption> = emptyList(),
    val tags: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
)
