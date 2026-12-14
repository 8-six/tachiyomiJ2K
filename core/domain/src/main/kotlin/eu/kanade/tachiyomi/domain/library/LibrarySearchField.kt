package eu.kanade.tachiyomi.domain.library

enum class LibrarySearchField(
    vararg val aliases: String,
) {
    TITLE("title"),
    AUTHOR("author"),
    ARTIST("artist"),
    DESCRIPTION("description", "desc"),
    TAG("tag", "genre", "tags"),
    SOURCE("source", "src"),
    ;

    companion object {
        private val lookup: Map<String, LibrarySearchField> =
            entries.flatMap { field -> field.aliases.map { it.lowercase() to field } }.toMap()

        fun fromAlias(alias: String): LibrarySearchField? = lookup[alias.lowercase()]
    }
}
