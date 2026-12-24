package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable

/** How the part of [EntryDescription.text] from [start] up to [end] exclusive is drawn. */
@Immutable
data class DescriptionStyle(
    val start: Int,
    val end: Int,
    val mark: DescriptionMark,
)
