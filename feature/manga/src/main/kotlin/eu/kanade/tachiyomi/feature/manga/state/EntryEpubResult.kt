package eu.kanade.tachiyomi.feature.manga.state

/** How an EPUB export ended. */
sealed interface EntryEpubResult {
    /** [chapters] went into the book; [skipped] were not downloaded or could not be read. */
    data class Exported(
        val chapters: Int,
        val skipped: Int,
    ) : EntryEpubResult

    /** None of the chapters was downloaded, so no book was written. */
    data object NothingToExport : EntryEpubResult

    /** [reason] is the system's message, when it gave one. */
    data class Failed(
        val reason: String?,
    ) : EntryEpubResult
}
