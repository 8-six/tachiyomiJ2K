package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Immutable

/** What the progress row shows: where the reader is, out of how much, and which chapters it can leave for. */
@Immutable
data class ReaderProgressState(
    val position: String,
    val total: String,
    val hasPreviousChapter: Boolean,
    val hasNextChapter: Boolean,
)
