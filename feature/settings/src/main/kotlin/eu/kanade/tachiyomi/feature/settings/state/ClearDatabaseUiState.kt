package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

@Immutable
data class ClearDatabaseUiState(
    val isLoading: Boolean = true,
    val sources: List<ClearDatabaseSource> = emptyList(),
    val selected: Set<Long> = emptySet(),
    val sort: ClearDatabaseSort = ClearDatabaseSort.ALPHABETICAL,
    val isConfirmVisible: Boolean = false,
    /** J2K ticks "Keep entries with read chapters" by default. */
    val isKeepingRead: Boolean = true,
    val isClearing: Boolean = false,
    /** Set once a clear finished, until the snackbar showed it. */
    val isCompleted: Boolean = false,
) {
    val hasUninstalled: Boolean get() = sources.any { source -> !source.isInstalled }
}
