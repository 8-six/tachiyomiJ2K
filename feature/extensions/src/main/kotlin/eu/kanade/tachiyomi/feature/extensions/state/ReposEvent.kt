package eu.kanade.tachiyomi.feature.extensions.state

sealed interface ReposEvent {
    data class KindPicked(
        val kind: RepoKind,
    ) : ReposEvent

    /** Opens the add dialog, filled with [url] when a link asked for it; the user still has to save it. */
    data class AddClicked(
        val url: String = "",
    ) : ReposEvent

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
