package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One run of the library update. [categoryId] limits it to a category; [keys] to given works, which then skip the
 * category and restriction filters, as a manual pick does in J2K.
 */
data class LibraryUpdateRequest(
    val target: LibraryUpdateTarget = LibraryUpdateTarget.CHAPTERS,
    val categoryId: Long? = null,
    val keys: Set<WorkKey> = emptySet(),
    val isAutomatic: Boolean = false,
)
