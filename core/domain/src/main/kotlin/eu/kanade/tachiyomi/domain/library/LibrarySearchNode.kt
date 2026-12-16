package eu.kanade.tachiyomi.domain.library

sealed interface LibrarySearchNode {
    data class And(
        val children: List<LibrarySearchNode>,
    ) : LibrarySearchNode

    data class Or(
        val children: List<LibrarySearchNode>,
    ) : LibrarySearchNode

    data class Not(
        val child: LibrarySearchNode,
    ) : LibrarySearchNode

    data class General(
        val value: String,
    ) : LibrarySearchNode

    data class Field(
        val field: LibrarySearchField,
        val value: String,
    ) : LibrarySearchNode

    data class Comparison(
        val field: LibrarySearchComparisonField,
        val comparator: LibrarySearchComparator,
        val value: String,
    ) : LibrarySearchNode

    data object Empty : LibrarySearchNode
}
