package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryUiState(
    val isLoading: Boolean = true,
    val rows: List<LibraryRow> = emptyList(),
    val importStatus: LibraryImportStatus = LibraryImportStatus.Idle,
)

fun LibraryUiState.reduce(event: LibraryEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.ImportPicked -> copy(importStatus = LibraryImportStatus.Running)
        is LibraryEvent.ImportStatusDismissed -> copy(importStatus = LibraryImportStatus.Idle)
        is LibraryEvent.EntriesLoaded -> copy(isLoading = false, rows = event.rows)
        is LibraryEvent.ImportFinished -> copy(importStatus = event.status)
        LibraryEvent.Resumed -> this
    }
