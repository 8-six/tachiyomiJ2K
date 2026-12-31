package eu.kanade.tachiyomi.domain.library

data class LibraryCategory(
    val id: Long,
    val name: String,
    val order: Int = 0,
    val mangaSort: Char? = null,
    val parentName: String? = null,
    /** Its rows in the database: one for manga, one for novels, or [id] alone. */
    val ids: Set<Long> = setOf(id),
) {
    /** J2K's name for a header: a subcategory is shown as "Parent › Child". */
    val displayName: String
        get() = parentName?.let { parent -> "$parent › $name" } ?: name
}

fun LibraryCategory?.sorting(default: LibrarySorting): LibrarySorting {
    val categorySort = LibrarySort.fromCategoryValue(this?.mangaSort) ?: return default

    return default.copy(
        sort = categorySort.first,
        isAscending = categorySort.second,
    )
}
