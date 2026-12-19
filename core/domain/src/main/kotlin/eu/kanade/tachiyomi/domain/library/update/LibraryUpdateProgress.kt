package eu.kanade.tachiyomi.domain.library.update

/** Progress of a running update: [done] of [total] works, with the ones being fetched now. */
data class LibraryUpdateProgress(
    val done: Int,
    val total: Int,
    val current: List<LibraryUpdateWork> = emptyList(),
)
