package eu.kanade.tachiyomi.domain.library.update

import eu.kanade.tachiyomi.core.domain.WorkKey

data class LibraryUpdateReport(
    val target: LibraryUpdateTarget,
    val newChapters: List<LibraryUpdateNewChapters> = emptyList(),
    val failures: List<LibraryUpdateFailure> = emptyList(),
    /** Chapters the sources stopped listing, now deleted, by work; their downloads may go too. */
    val removedChapterPaths: Map<WorkKey, List<String>> = emptyMap(),
    /** Works left out by the restrictions or their update strategy. */
    val skipped: Int = 0,
    val skippedWorks: List<LibraryUpdateSkip> = emptyList(),
    val isCancelled: Boolean = false,
)
