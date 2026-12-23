package eu.kanade.tachiyomi.data.library.update

/** The categories of J2K's Download new chapters setting. */
internal data class NewChapterCategories(
    val includedIds: Set<Long> = emptySet(),
    val excludedIds: Set<Long> = emptySet(),
)
