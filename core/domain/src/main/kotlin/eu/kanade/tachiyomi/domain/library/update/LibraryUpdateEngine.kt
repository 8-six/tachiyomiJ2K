package eu.kanade.tachiyomi.domain.library.update

/**
 * Runs one library update: picks the works, asks their sources (several sources at once, one work at a time per
 * source) and writes each work in its own transaction. Cancelling the caller stops it between works; the report then
 * has [LibraryUpdateReport.isCancelled] set and holds only the works that finished.
 */
interface LibraryUpdateEngine {
    suspend fun run(
        request: LibraryUpdateRequest,
        settings: LibraryUpdateSettings,
        onProgress: suspend (LibraryUpdateProgress) -> Unit = {},
    ): LibraryUpdateReport
}
