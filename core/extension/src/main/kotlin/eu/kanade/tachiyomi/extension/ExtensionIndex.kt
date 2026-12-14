package eu.kanade.tachiyomi.extension

/** What one fetched index file says: extensions, or the address of the real index. */
sealed interface ExtensionIndex {
    data class Entries(
        val extensions: List<AvailableExtension>,
        val metadata: RepoMetadata?,
    ) : ExtensionIndex

    /** A `repo.json` that only points to the index (`index_v2`). */
    data class Pointer(
        val indexUrl: String,
        val metadata: RepoMetadata?,
    ) : ExtensionIndex
}
