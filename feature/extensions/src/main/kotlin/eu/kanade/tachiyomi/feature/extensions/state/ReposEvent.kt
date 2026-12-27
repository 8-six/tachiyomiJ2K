package eu.kanade.tachiyomi.feature.extensions.state

sealed interface ReposEvent {
    /** Opens the add dialog, filled with [url] when a link asked for it; the user still has to save it. */
    data class AddClicked(
        val url: String = "",
    ) : ReposEvent

    data class EditClicked(
        val repo: RepoInfo,
    ) : ReposEvent

    /** What the new repository of the add dialog lists. */
    data class KindPicked(
        val kind: RepoKind,
    ) : ReposEvent

    data class TextChanged(
        val text: String,
    ) : ReposEvent

    data object EditSaved : ReposEvent

    data object EditDismissed : ReposEvent

    data class EnabledToggled(
        val repo: RepoInfo,
    ) : ReposEvent

    /** Remove, in the menu of [repo]; a confirmation follows, as in J2K. */
    data class RemoveClicked(
        val repo: RepoInfo,
    ) : ReposEvent

    data object RemoveConfirmed : ReposEvent

    data object RemoveDismissed : ReposEvent

    data class RemoveUndone(
        val repo: RepoInfo,
    ) : ReposEvent

    data object MessageShown : ReposEvent

    data object Retried : ReposEvent
}
