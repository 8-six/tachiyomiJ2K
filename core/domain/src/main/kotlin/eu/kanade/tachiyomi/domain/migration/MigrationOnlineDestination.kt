package eu.kanade.tachiyomi.domain.migration

data class MigrationOnlineDestination(
    val title: String,
    val author: String?,
    val artist: String?,
    val description: String?,
    val status: Int,
    val thumbnailUrl: String?,
    val genres: List<String>,
    val chapters: List<MigrationOnlineChapter>,
    /** The JSON object the extension keeps with the work, if it sent one. */
    val memo: String? = null,
)
