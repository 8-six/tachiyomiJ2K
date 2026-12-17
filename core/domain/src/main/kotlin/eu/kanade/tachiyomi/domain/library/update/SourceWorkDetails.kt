package eu.kanade.tachiyomi.domain.library.update

/** What a source reports for one work during a library update; the work's custom info stays apart. */
data class SourceWorkDetails(
    val title: String,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: Int = 0,
    val thumbnailUrl: String? = null,
)
