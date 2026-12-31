package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * One run of the library update. [categoryIds] limits it to those categories; [keys] to given works, which then skip
 * the category and restriction filters, as a manual pick does in J2K.
 */
data class LibraryUpdateRequest(
    val target: LibraryUpdateTarget = LibraryUpdateTarget.CHAPTERS,
    val categoryIds: Set<Long> = emptySet(),
    val keys: Set<WorkKey> = emptySet(),
    val isAutomatic: Boolean = false,
)
