package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/**
 * The library's titles, for J2K's `browse_show_duplicate_in_library_items` badge: a browse result is a duplicate when a
 * library work of the same kind and title, by the [LibraryDuplicates.key] rule, comes from another source.
 */
class LibraryTitles(
    works: Collection<Work>,
) {
    private val sourcesByTitle: Map<Pair<MediaKind, String>, Set<Long>> =
        works
            .filter { work -> work.title.isNotBlank() }
            .groupBy { work -> work.kind to LibraryDuplicates.key(work.title) }
            .mapValues { (_, group) -> group.mapTo(mutableSetOf()) { work -> work.key.sourceId } }

    /** J2K badges only results that are not in the library themselves. */
    fun isDuplicate(
        item: CatalogItem,
        isInLibrary: Boolean,
    ): Boolean =
        !isInLibrary &&
            item.title.isNotBlank() &&
            sourcesByTitle[item.kind to LibraryDuplicates.key(item.title)].orEmpty().any { it != item.key.sourceId }

    companion object {
        val EMPTY = LibraryTitles(emptyList())
    }
}
