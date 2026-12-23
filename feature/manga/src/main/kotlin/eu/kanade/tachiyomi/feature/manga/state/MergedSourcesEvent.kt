package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface MergedSourcesEvent {
    data object Opened : MergedSourcesEvent

    data class Moved(
        val key: WorkKey,
        val isUp: Boolean,
    ) : MergedSourcesEvent

    data class InfoPicked(
        val key: WorkKey,
    ) : MergedSourcesEvent

    data class UpdatesToggled(
        val key: WorkKey,
    ) : MergedSourcesEvent

    data class RemoveAsked(
        val key: WorkKey,
    ) : MergedSourcesEvent

    data object RemoveConfirmed : MergedSourcesEvent

    data object UnmergeAsked : MergedSourcesEvent

    data object UnmergeConfirmed : MergedSourcesEvent

    data object DialogDismissed : MergedSourcesEvent

    data object RestoredOpened : MergedSourcesEvent
}
