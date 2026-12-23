package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * How the default category sorts, which has no category row to hold it: its own [mangaSort], else the order its works
 * were dragged into, else the library sort.
 */
data class LibraryDefaultOrder(
    val mangaSort: Char? = null,
    val manualOrder: Map<WorkKey, Int> = emptyMap(),
)

fun LibraryDefaultOrder.sorting(default: LibrarySorting): LibrarySorting {
    val own = LibrarySort.fromCategoryValue(mangaSort)

    return when {
        own != null -> default.copy(sort = own.first, isAscending = own.second)
        manualOrder.isNotEmpty() -> default.copy(sort = LibrarySort.DRAG_AND_DROP, isAscending = true)
        else -> default
    }
}
