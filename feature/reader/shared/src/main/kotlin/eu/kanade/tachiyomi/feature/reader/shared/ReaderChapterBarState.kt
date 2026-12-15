package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.runtime.Immutable

@Immutable
data class ReaderChapterBarState(
    val isEnabled: Boolean = false,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
)
