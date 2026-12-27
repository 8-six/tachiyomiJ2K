package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** The repositories screen: both kinds, the open dialogs and whether the indexes are being read. */
@Immutable
data class ReposUiState(
    val isLoading: Boolean = true,
    val isFailed: Boolean = false,
    val repos: List<RepoInfo> = emptyList(),
    val editor: RepoEditor? = null,
    val removing: RepoInfo? = null,
    val isRefreshing: Boolean = false,
    val message: ReposMessage? = null,
) {
    /** The repositories of each kind that has any. */
    val groups: Map<RepoKind, List<RepoInfo>>
        get() = repos.groupBy { repo -> repo.kind }.toSortedMap()
}
