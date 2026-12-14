package eu.kanade.tachiyomi.feature.library.state

sealed interface LibraryImportStatus {
    data object Idle : LibraryImportStatus

    data object Running : LibraryImportStatus

    data class Done(
        val works: Int,
        val chapters: Int,
        val skipped: Int,
    ) : LibraryImportStatus

    data class Failed(
        val reason: String,
    ) : LibraryImportStatus
}
