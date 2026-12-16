package eu.kanade.tachiyomi.domain.library

data class LibrarySearch(
    val terms: List<LibrarySearchTerm> = emptyList(),
    val expression: LibrarySearchNode? = null,
) {
    companion object {
        fun parse(query: String): LibrarySearch = LibrarySearchParser().parse(query)
    }
}
