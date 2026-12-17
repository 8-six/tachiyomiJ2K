package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** The repositories screen: both lists, the tab on show, the open dialogs and whether the indexes are being read. */
@Immutable
data class ReposUiState(
    val kind: RepoKind = RepoKind.EXTENSION,
    val isLoading: Boolean = true,
    val isFailed: Boolean = false,
    val repos: List<RepoInfo> = emptyList(),
    val editor: RepoEditor? = null,
    val removing: RepoInfo? = null,
    val isRefreshing: Boolean = false,
    val message: ReposMessage? = null,
) {
    val shown: List<RepoInfo>
        get() = repos.filter { repo -> repo.kind == kind }
}
