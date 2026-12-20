package eu.kanade.tachiyomi.feature.library.categories

/** The one-time category sorts J2K offers; the result becomes the saved category order. */
enum class CategorySortMode {
    NAME_ASCENDING,
    NAME_DESCENDING,
    DATE_ADDED_NEWEST,
    DATE_ADDED_OLDEST,
    DATE_MODIFIED_NEWEST,
}
