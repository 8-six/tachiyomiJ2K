package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkChapters

sealed interface EntryEvent {
    /** [title] is the user's edited title, shown in place of the source one. */
    data class Loaded(
        val entry: WorkChapters,
        val title: String? = null,
    ) : EntryEvent

    data object Missing : EntryEvent

    data object Resumed : EntryEvent
}
