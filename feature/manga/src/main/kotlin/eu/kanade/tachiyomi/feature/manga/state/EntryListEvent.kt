package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit

/** J2K's chapter sort and filter sheet and its scanlator sheet. */
sealed interface EntryListEvent {
    data class SortChanged(
        val sort: ChapterSortOrder,
        val isDescending: Boolean,
    ) : EntryListEvent

    data class FilterChanged(
        val filter: EntryChapterFilter,
        val state: ChapterTriState,
    ) : EntryListEvent

    data class TitlesHidden(
        val isHidden: Boolean,
    ) : EntryListEvent

    /** "Set as default": the shown sort becomes the global one and this work follows it again. */
    data object SortSetAsDefault : EntryListEvent

    data object FiltersSetAsDefault : EntryListEvent

    data object SortReset : EntryListEvent

    data object FiltersReset : EntryListEvent

    /** J2K's "Show hidden chapters", remembered for every work. */
    data class HiddenShown(
        val isShown: Boolean,
    ) : EntryListEvent

    /** The read button dragged to another place, remembered for every work. */
    data class ReadButtonMoved(
        val side: ReadButtonSide,
    ) : EntryListEvent

    data class ScanlatorsSaved(
        val edit: ScanlatorEdit,
    ) : EntryListEvent
}
