package eu.kanade.tachiyomi.feature.library.state

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.library.R

/** The fields of J2K's search builder, in its order, with the short word each one types into the search. */
enum class LibrarySearchOption(
    @param:StringRes val label: Int,
    val token: String,
    val kind: Kind = Kind.TEXT,
) {
    TITLE(R.string.library_sort_title, token = "title"),
    AUTHOR(R.string.library_sort_author, token = "author"),
    ARTIST(R.string.library_sort_artist, token = "artist"),
    DESCRIPTION(R.string.library_search_description, token = "desc"),
    TAG(R.string.library_group_by_tag, token = "tag"),
    SOURCE(R.string.library_sort_source, token = "src"),
    LANGUAGE(R.string.library_group_by_language, token = "lang"),
    SERIES_TYPE(R.string.library_search_series_type, token = "st", kind = Kind.VALUES),
    BOOKMARK_COLOR(R.string.library_search_bookmark_color, token = "bmcolor", kind = Kind.VALUES),
    DATE_ADDED(R.string.library_sort_date_added, token = "added", kind = Kind.DATE),
    UNREAD(R.string.library_search_unread, token = "unread", kind = Kind.NUMBER),
    READ(R.string.library_search_read, token = "read", kind = Kind.NUMBER),
    TOTAL(R.string.library_sort_total_chapters, token = "total", kind = Kind.NUMBER),
    SCORE(R.string.library_search_score, token = "score", kind = Kind.NUMBER),
    ;

    enum class Kind {
        /** The user types the value, between quotes. */
        TEXT,

        /** The value comes from a menu. */
        VALUES,

        /** More than, exactly or fewer than a number the user types. */
        NUMBER,

        /** After, on or before a picked day, or between two. */
        DATE,
    }
}
