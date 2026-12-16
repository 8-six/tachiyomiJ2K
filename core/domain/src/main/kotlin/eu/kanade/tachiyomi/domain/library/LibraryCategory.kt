package eu.kanade.tachiyomi.domain.library

data class LibraryCategory(
    val id: Long,
    val name: String,
    val order: Int = 0,
    val mangaSort: Char? = null,
)

fun LibraryCategory?.sorting(default: LibrarySorting): LibrarySorting {
    val categorySort = LibrarySort.fromCategoryValue(this?.mangaSort) ?: return default

    return default.copy(
        sort = categorySort.first,
        isAscending = categorySort.second,
    )
}
