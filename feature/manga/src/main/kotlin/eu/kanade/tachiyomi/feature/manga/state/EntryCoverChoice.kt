package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

@Immutable
data class EntryCoverChoice(
    val url: String,
    val service: String,
    val width: Int? = null,
    val height: Int? = null,
    /** "volume", "season" and so on. */
    val type: String? = null,
    val index: String? = null,
    val language: String? = null,
    val note: String? = null,
)
