package eu.kanade.tachiyomi.domain.library.update

/**
 * The preferences one update run reads, taken once at its start. The three skips are J2K's
 * `library_update_manga_restriction` values; the categories are its include and exclude lists, by category id.
 */
data class LibraryUpdateSettings(
    val isSkippingCompleted: Boolean = true,
    val isSkippingWithUnread: Boolean = true,
    val isSkippingNotStarted: Boolean = true,
    val includedCategories: Set<Long> = emptySet(),
    val excludedCategories: Set<Long> = emptySet(),
    val isRefreshingCovers: Boolean = true,
)
