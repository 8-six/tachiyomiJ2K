package eu.kanade.tachiyomi.feature.extensions.state

import androidx.compose.runtime.Immutable

/** A snackbar on the repositories screen. */
@Immutable
sealed interface ReposMessage {
    /** J2K's "Store deleted", with Undo. */
    data class Removed(
        val repo: RepoInfo,
    ) : ReposMessage

    data object ChangeFailed : ReposMessage
}
