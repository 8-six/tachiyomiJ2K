package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** The text the edit dialog shows for each field; [status] is the stored publication status. */
@Immutable
data class WorkEditFields(
    val title: String = "",
    val author: String = "",
    val artist: String = "",
    val description: String = "",
    val status: Int = 0,
    val genres: List<String> = emptyList(),
)
