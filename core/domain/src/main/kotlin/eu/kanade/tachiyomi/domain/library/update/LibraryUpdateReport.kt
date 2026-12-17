package eu.kanade.tachiyomi.domain.library.update

data class LibraryUpdateReport(
    val target: LibraryUpdateTarget,
    val newChapters: List<LibraryUpdateNewChapters> = emptyList(),
    val failures: List<LibraryUpdateFailure> = emptyList(),
    /** Works left out by the restrictions or their update strategy. */
    val skipped: Int = 0,
    val isCancelled: Boolean = false,
)
