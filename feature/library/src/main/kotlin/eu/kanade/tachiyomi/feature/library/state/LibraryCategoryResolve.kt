package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibraryCategory

/** The id of the category at J2K's stored [order], or null for all categories and for one that is gone. */
internal fun resolveSelection(
    order: Int,
    categories: List<LibraryCategory>,
): Long? {
    if (order == LibraryPreferenceSnapshot.ALL_CATEGORY_ORDER) {
        return null
    }

    return categories.firstOrNull { category -> category.order == order }?.id
}
