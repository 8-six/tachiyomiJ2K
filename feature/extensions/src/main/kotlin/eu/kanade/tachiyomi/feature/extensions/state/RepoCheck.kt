package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** What the last read of a repository found. A repository not read since the app started has none. */
@Immutable
sealed interface RepoCheck {
    /** The index was read and lists [count] extensions or plugins. */
    data class Read(
        val count: Int,
    ) : RepoCheck

    data object Failed : RepoCheck
}
