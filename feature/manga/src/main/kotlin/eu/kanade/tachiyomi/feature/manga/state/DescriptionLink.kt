package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** A web address inside [EntryDescription.text], from [start] up to [end] exclusive. */
@Immutable
data class DescriptionLink(
    val start: Int,
    val end: Int,
    val url: String,
)
