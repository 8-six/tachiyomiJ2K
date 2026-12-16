package eu.kanade.tachiyomi.domain.library

internal sealed interface LibrarySearchToken {
    data object LParen : LibrarySearchToken

    data object RParen : LibrarySearchToken

    data object And : LibrarySearchToken

    data object Or : LibrarySearchToken

    data object Not : LibrarySearchToken

    data class CompField(
        val field: String,
        val comparator: String,
        val value: String,
    ) : LibrarySearchToken

    data class Field(
        val field: String,
        val value: String,
    ) : LibrarySearchToken

    data class General(
        val value: String,
    ) : LibrarySearchToken
}
