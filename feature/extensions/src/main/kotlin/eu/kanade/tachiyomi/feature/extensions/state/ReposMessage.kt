package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** A snackbar on the repositories of the Extensions tab. */
@Immutable
sealed interface ReposMessage {
    /** J2K's "Repo deleted", with Undo. */
    data class Removed(
        val repo: RepoInfo,
    ) : ReposMessage

    data object ChangeFailed : ReposMessage
}
