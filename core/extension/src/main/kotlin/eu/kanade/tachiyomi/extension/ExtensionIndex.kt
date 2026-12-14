package eu.kanade.tachiyomi.extension

/** What one fetched index file says: extensions, or the address of the real index. */
sealed interface ExtensionIndex {
    /** [isLegacy] marks the old JSON array, which a sibling `repo.json` may replace with a richer index. */
    data class Entries(
        val extensions: List<AvailableExtension>,
        val metadata: RepoMetadata?,
        val isLegacy: Boolean = false,
    ) : ExtensionIndex

    /** A `repo.json` that only points to the index (`index_v2`). */
    data class Pointer(
        val indexUrl: String,
        val metadata: RepoMetadata?,
    ) : ExtensionIndex
}
