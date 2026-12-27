package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.library.LibraryTitles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** What the library says of the covers of a source: which are in it, and which it has from another source. */
internal class LibraryMarks(
    private val keys: Set<WorkKey>,
    private val titles: LibraryTitles,
    private val isInLibraryHidden: Boolean,
    private val isDuplicateBadgeShown: Boolean,
) {
    fun shelf(shelf: SourceShelf): BrowseShelf {
        val entries =
            shelf.items
                .orEmpty()
                .asSequence()
                .map { item -> CatalogEntry(item = item, isInLibrary = item.key in keys) }
                .filterNot { entry -> isInLibraryHidden && entry.isInLibrary }
                .toList()

        return BrowseShelf(
            entries = entries,
            duplicateKeys =
                entries
                    .filter { entry -> isMarkedDuplicate(entry) }
                    .mapTo(mutableSetOf()) { entry -> entry.item.key },
            isAwaited = shelf.isLoading && shelf.items == null,
            failure = shelf.failure.takeIf { shelf.items == null },
            webUrl = shelf.webUrl,
        )
    }

    private fun isMarkedDuplicate(entry: CatalogEntry): Boolean =
        isDuplicateBadgeShown && titles.isDuplicate(item = entry.item, isInLibrary = entry.isInLibrary)
}

/** The marks as the library changes, with J2K's `browse_hide_in_library_items` and its duplicate badge. */
internal fun SourceServices.libraryMarks(): Flow<LibraryMarks> =
    combine(
        flow = library.keys(),
        flow2 = library.titles(),
        flow3 = preferences.hideInLibraryItems().changes(),
        flow4 = preferences.showDuplicateInLibraryItems().changes(),
    ) { keys, titles, isHidden, isBadgeShown ->
        LibraryMarks(
            keys = keys,
            titles = titles,
            isInLibraryHidden = isHidden,
            isDuplicateBadgeShown = isBadgeShown,
        )
    }
