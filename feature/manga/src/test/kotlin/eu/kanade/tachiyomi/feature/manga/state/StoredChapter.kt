package eu.kanade.tachiyomi.feature.manga.state

/** A chapter row as [EntryFixture] stores it. */
internal data class StoredChapter(
    val path: String,
    val title: String = path,
    val sourceOrder: Long,
    val number: Double? = null,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false,
    val position: Long = 0L,
    val scanlator: String? = null,
    val dateUpload: Long = 0L,
)
