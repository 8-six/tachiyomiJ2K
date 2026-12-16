package eu.kanade.tachiyomi.domain.library

enum class LibrarySearchComparisonField(
    vararg val aliases: String,
) {
    ID("id"),
    DATE_ADDED("added"),
    UNREAD("unread"),
    READ("read"),
    TOTAL("total"),
    SCORE("score"),
    ;

    companion object {
        private val lookup: Map<String, LibrarySearchComparisonField> =
            entries
                .flatMap { field -> field.aliases.map { alias -> alias.lowercase() to field } }
                .toMap()

        fun fromAlias(alias: String): LibrarySearchComparisonField? = lookup[alias.lowercase()]
    }
}
