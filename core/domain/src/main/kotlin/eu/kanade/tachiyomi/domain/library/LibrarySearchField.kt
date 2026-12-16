package eu.kanade.tachiyomi.domain.library

enum class LibrarySearchField(
    vararg val aliases: String,
    val isFieldOnly: Boolean = false,
) {
    TITLE("title"),
    AUTHOR("author"),
    ARTIST("artist"),
    DESCRIPTION("description", "desc", isFieldOnly = true),
    TAG("tag", "genre", "tags"),
    SOURCE("source", "src"),
    LANGUAGE("language", "lang", isFieldOnly = true),
    SOURCE_ID("source_id", "sourceid", "src_id", "srcid", isFieldOnly = true),
    SERIES_TYPE("type", "st", isFieldOnly = true),
    BOOKMARK_COLOR("bookmark_color", "bookmarkcolor", "bmcolor", isFieldOnly = true),
    ;

    companion object {
        private val lookup: Map<String, LibrarySearchField> =
            entries
                .flatMap { field -> field.aliases.map { alias -> alias.lowercase() to field } }
                .toMap()

        fun fromAlias(alias: String): LibrarySearchField? = lookup[alias.lowercase()]
    }
}
