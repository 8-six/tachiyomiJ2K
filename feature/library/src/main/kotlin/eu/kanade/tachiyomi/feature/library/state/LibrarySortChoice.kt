package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting

/** The sort target of the library sort, which dynamic groups and the default category follow. */
const val LIBRARY_SORT_TARGET = -1L

private val InvertedSorts =
    setOf(LibrarySort.LAST_READ, LibrarySort.DATE_ADDED, LibrarySort.LATEST_CHAPTER, LibrarySort.DATE_FETCHED)

/** The sort a header changes: its own category's, or [LIBRARY_SORT_TARGET] for the library sort. */
fun LibrarySection.sortTarget(): Long {
    val category = (key as? LibraryGroupKey.Category)?.category

    return if (category != null && category.id != UNCATEGORIZED_CATEGORY_ID) category.id else LIBRARY_SORT_TARGET
}

/** The sort the header sheet of [target] shows. */
fun LibraryUiState.sortingFor(target: Long): LibrarySorting {
    if (target == LIBRARY_SORT_TARGET) return sorting

    val section =
        sections.firstOrNull { candidate ->
            (candidate.key as? LibraryGroupKey.Category)?.category?.id == target
        }

    return section?.sorting ?: sorting
}

/** Whether the sort sheet names drag and drop "Category", as J2K does for dynamic groups. */
val LibraryUiState.isSortDynamic: Boolean
    get() = grouping != LibraryGrouping.CATEGORY && grouping != LibraryGrouping.UNGROUPED

/** J2K: picking the current sort flips its direction, and any other sort starts ascending. */
fun LibrarySorting.picking(sort: LibrarySort): LibrarySorting =
    if (sort == this.sort && sort != LibrarySort.DRAG_AND_DROP) {
        copy(isAscending = !isAscending)
    } else {
        copy(sort = sort, isAscending = true)
    }

/** The event a pick in the sheet of [target] sends. */
fun LibraryUiState.sortEvent(
    target: Long,
    sort: LibrarySort,
): LibraryEvent {
    val picked = sortingFor(target).picking(sort)

    return if (target == LIBRARY_SORT_TARGET) {
        LibraryEvent.SortingChanged(sorting.copy(sort = picked.sort, isAscending = picked.isAscending))
    } else {
        LibraryEvent.CategorySortChanged(categoryId = target, sorting = picked)
    }
}

/** J2K points the arrow down for an ascending sort, and the other way for the newest-first sorts. */
val LibrarySorting.isArrowDown: Boolean
    get() = if (sort in InvertedSorts) !isAscending else isAscending
