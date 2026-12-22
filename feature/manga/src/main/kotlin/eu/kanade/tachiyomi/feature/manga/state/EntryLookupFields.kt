package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** A null field is one nothing was said about. */
@Immutable
data class EntryLookupFields(
    val title: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val status: Int? = null,
    val genres: List<String>? = null,
)
