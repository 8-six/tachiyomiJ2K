package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting

private val InvertedSorts =
    setOf(LibrarySort.LAST_READ, LibrarySort.DATE_ADDED, LibrarySort.LATEST_CHAPTER, LibrarySort.DATE_FETCHED)

// Null for the groups that follow the library's sort.
internal fun LibrarySection.categoryId(): Long? {
    val category = key as? LibraryGroupKey.Category ?: return null

    return category.category?.id ?: UNCATEGORIZED_CATEGORY_ID
}

/** Whether the sort menu names drag and drop "Category", as J2K does for dynamic groups. */
val LibraryUiState.isSortDynamic: Boolean
    get() = grouping != LibraryGrouping.CATEGORY && grouping != LibraryGrouping.UNGROUPED

/** J2K: picking the current sort flips its direction, and any other sort starts ascending. */
fun LibrarySorting.picking(sort: LibrarySort): LibrarySorting =
    if (sort == this.sort && sort != LibrarySort.DRAG_AND_DROP) {
        copy(isAscending = !isAscending)
    } else {
        copy(sort = sort, isAscending = true)
    }

/** The event that picks [sort] in the menu of this section's header. */
internal fun LibrarySection.sortEvent(sort: LibrarySort): LibraryEvent {
    val picked = sorting.picking(sort)
    val categoryId = categoryId()

    return if (categoryId == null) {
        LibraryEvent.SortingChanged(picked)
    } else {
        LibraryEvent.CategorySortChanged(categoryId = categoryId, sorting = picked)
    }
}

/** J2K points the arrow down for an ascending sort, and the other way for the newest-first sorts. */
val LibrarySorting.isArrowDown: Boolean
    get() = if (sort in InvertedSorts) !isAscending else isAscending
