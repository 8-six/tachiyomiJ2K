package eu.kanade.tachiyomi.core.data

data class WorkMetadata(
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val thumbnailUrl: String? = null,
    val dateAdded: Long = 0,
    val chapterFlags: Int = 0,
    val viewerFlags: Int = 0,
    val lastUpdate: Long = 0,
    val isInitialized: Boolean = false,
    val isTitleHidden: Boolean = false,
    val filteredScanlators: String? = null,
    val scanlatorPriority: String? = null,
    val smartMergeMode: Int = 0,
    val preferredTracker: Int = 0,
    val updateStrategy: Int = 0,
    val memo: String = "{}",
    val isContentTypeLocked: Boolean = false,
)
