package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** What the page around the Recents lists needs from the mode it shows. */
@Immutable
data class RecentsPageState(
    val isLoading: Boolean,
    val hasError: Boolean,
    val query: String,
    val kindFilter: RecentsKindFilter,
    val hasNovels: Boolean,
    val libraryUpdateNotice: UpdatesLibraryNotice?,
)

/** Whether the mode's list answers [search]; a mode seen before still holds the list of an older search. */
internal fun RecentsPageState.isReadyFor(search: String): Boolean =
    when {
        hasError -> true
        isLoading -> false
        else -> query == search
    }

/** Grouped and All share a ViewModel, so the page loads until it holds the sections of the mode asked for. */
internal fun RecentsUiState.page(isGrouped: Boolean): RecentsPageState {
    val isRegrouping = this.isGrouped != isGrouped && !hasError

    return RecentsPageState(
        isLoading = isLoading || isRegrouping,
        hasError = hasError,
        query = query,
        kindFilter = kindFilter,
        hasNovels = hasNovels,
        libraryUpdateNotice = libraryUpdateNotice,
    )
}

internal fun HistoryUiState.page(): RecentsPageState =
    RecentsPageState(
        isLoading = isLoading,
        hasError = hasError,
        query = query,
        kindFilter = kindFilter,
        hasNovels = hasNovels,
        libraryUpdateNotice = libraryUpdateNotice,
    )

internal fun UpdatesUiState.page(): RecentsPageState =
    RecentsPageState(
        isLoading = isLoading,
        hasError = hasError,
        query = query,
        kindFilter = kindFilter,
        hasNovels = hasNovels,
        libraryUpdateNotice = libraryUpdateNotice,
    )

internal fun UpcomingUiState.page(): RecentsPageState =
    RecentsPageState(
        isLoading = isLoading,
        hasError = hasError,
        query = query,
        kindFilter = kindFilter,
        hasNovels = hasNovels,
        libraryUpdateNotice = libraryUpdateNotice,
    )
