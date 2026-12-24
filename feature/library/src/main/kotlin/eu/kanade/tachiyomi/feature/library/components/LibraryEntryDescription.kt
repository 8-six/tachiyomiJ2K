package eu.kanade.tachiyomi.feature.library.components

import android.content.res.Resources
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

/** What a screen reader says for one entry: title, author and unread count, as SPEC §4.2 asks. */
internal fun libraryEntryDescription(
    entry: LibraryEntryItem,
    resources: Resources,
): String {
    val unread =
        if (entry.unreadCount > 0) {
            resources.getQuantityString(R.plurals.library_entry_unread, entry.unreadCount, entry.unreadCount)
        } else {
            null
        }

    return listOfNotNull(entry.title, entry.authorText(), unread).joinToString(separator = ", ")
}

/** Author and artist as one line, without repeating a creator who is both. */
internal fun LibraryEntryItem.authorText(): String? =
    listOfNotNull(author, artist)
        .asSequence()
        .flatMap { names -> names.split(',') }
        .map { name -> name.trim() }
        .filter { name -> name.isNotEmpty() }
        .distinct()
        .joinToString(separator = ", ")
        .ifEmpty { null }
