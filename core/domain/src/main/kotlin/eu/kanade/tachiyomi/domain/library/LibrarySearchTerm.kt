package eu.kanade.tachiyomi.domain.library

data class LibrarySearchTerm(
    val field: LibrarySearchField? = null,
    val value: String,
    val isNegated: Boolean = false,
)
