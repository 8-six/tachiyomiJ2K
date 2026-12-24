package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface MergedSourcesEvent {
    /** What a member does in the merge. */
    sealed interface Change : MergedSourcesEvent

    /** What asks the user first, and the answers. */
    sealed interface Question : MergedSourcesEvent

    data object Opened : MergedSourcesEvent

    data object RestoredOpened : MergedSourcesEvent

    /** Moves a member [by] places, down when above zero; nothing is saved before [OrderSettled]. */
    data class Moved(
        val key: WorkKey,
        val by: Int,
    ) : Change

    data object OrderSettled : Change

    data class InfoPicked(
        val key: WorkKey,
    ) : Change

    data class UpdatesToggled(
        val key: WorkKey,
    ) : Change

    data class RemoveAsked(
        val key: WorkKey,
    ) : Question

    data object RemoveConfirmed : Question

    data object UnmergeAsked : Question

    /** [isKeepingAll] puts every member back in the library, not only the one the details come from. */
    data class UnmergeConfirmed(
        val isKeepingAll: Boolean,
    ) : Question

    data object DialogDismissed : Question
}
