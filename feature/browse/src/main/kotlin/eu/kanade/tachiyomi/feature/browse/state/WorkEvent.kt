package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** What is done with a work of a source: opening it, or a long press that adds it to the library or removes it. */
sealed interface WorkEvent {
    data class Clicked(
        val item: CatalogItem,
    ) : WorkEvent

    /** The screen of [WorkState.opened] was shown. */
    data object Opened : WorkEvent

    data class LongClicked(
        val item: CatalogItem,
    ) : WorkEvent

    data object RemovalConfirmed : WorkEvent

    data object RemovalDismissed : WorkEvent

    data object RemovalUndone : WorkEvent

    data class CategoriesPicked(
        val names: Set<String>,
    ) : WorkEvent

    data object CategoryPickDismissed : WorkEvent

    data object NoticeShown : WorkEvent
}
