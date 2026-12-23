package eu.kanade.tachiyomi.domain.library.update

/** A work a restriction or its update strategy left out of the run, and which one did. */
data class LibraryUpdateSkip(
    val work: LibraryUpdateWork,
    val reason: LibraryUpdateSkipReason,
)
