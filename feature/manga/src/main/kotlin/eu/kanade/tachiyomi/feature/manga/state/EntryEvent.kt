package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkChapters

sealed interface EntryEvent {
    data class Loaded(
        val entry: WorkChapters,
    ) : EntryEvent

    data object Missing : EntryEvent

    data object Resumed : EntryEvent
}
