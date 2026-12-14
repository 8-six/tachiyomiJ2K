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
)
