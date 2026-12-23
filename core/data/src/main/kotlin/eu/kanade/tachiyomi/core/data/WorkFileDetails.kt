package eu.kanade.tachiyomi.core.data

/** A work's details as they show: the source's, with the user's edits over them. */
data class WorkFileDetails(
    val title: String,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: Int = 0,
)
