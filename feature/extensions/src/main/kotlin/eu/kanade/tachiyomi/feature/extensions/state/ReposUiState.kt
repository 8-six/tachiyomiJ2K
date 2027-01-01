package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** The repositories of the Extensions tab: both kinds, the open dialogs and whether the indexes are being read. */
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
    /** True once it is known that there is no repository to get an extension from. */
    val isNone: Boolean get() = !isLoading && !isFailed && repos.isEmpty()
}

private const val OLD_INDEX = "/index.min.json"

private val RepoInfo.folder: String get() = url.removeSuffix(OLD_INDEX)

/** The name of the repository whose index has [url], which an old index gives without its file. */
internal fun ReposUiState.nameOf(url: String?): String? =
    repos.firstOrNull { repo -> url == repo.url || url == repo.folder }?.title
