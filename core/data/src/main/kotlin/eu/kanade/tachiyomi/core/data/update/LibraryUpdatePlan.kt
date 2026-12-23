package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork

/** The works one run updates, sorted by title, and how many the restrictions left out. */
internal data class LibraryUpdatePlan(
    val works: List<LibraryUpdateWork>,
    val skipped: Int,
    val skippedWorks: List<LibraryUpdateSkip> = emptyList(),
)
