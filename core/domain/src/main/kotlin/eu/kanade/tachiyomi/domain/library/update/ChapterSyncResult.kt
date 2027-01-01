package eu.kanade.tachiyomi.domain.library.update

/** The outcome of writing a source's chapter list over the stored one. */
data class ChapterSyncResult(
    /** Paths of chapters the work did not have, in the source's order. */
    val added: List<String> = emptyList(),
    val updated: Int = 0,
    /** Paths of stored chapters the source no longer lists, now deleted. */
    val removed: List<String> = emptyList(),
    /** The [updated] chapters that got another name or group. */
    val renamed: List<ChapterRename> = emptyList(),
) {
    val isChanged: Boolean get() = added.isNotEmpty() || updated > 0 || removed.isNotEmpty()
}
