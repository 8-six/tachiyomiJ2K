package eu.kanade.tachiyomi.feature.extensions.state

sealed interface ReposEvent {
    data class KindPicked(
        val kind: RepoKind,
    ) : ReposEvent

    data object AddClicked : ReposEvent

    data class EditClicked(
        val repo: RepoInfo,
    ) : ReposEvent

    data class TextChanged(
        val text: String,
    ) : ReposEvent

    data object EditSaved : ReposEvent

    data object EditDismissed : ReposEvent

    data class EnabledToggled(
        val repo: RepoInfo,
    ) : ReposEvent

    /** The Delete button of the edit dialog; a confirmation follows, as in J2K. */
    data object RemoveClicked : ReposEvent

    data object RemoveConfirmed : ReposEvent

    data object RemoveDismissed : ReposEvent

    data class RemoveUndone(
        val repo: RepoInfo,
    ) : ReposEvent

    data object MessageShown : ReposEvent

    data object Retried : ReposEvent
}
