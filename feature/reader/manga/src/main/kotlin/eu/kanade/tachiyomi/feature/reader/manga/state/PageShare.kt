package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.runtime.Immutable

/**
 * A page ready for the share sheet: the content URI of its file and what J2K's share text names. [chapterNumber] is
 * the formatted number, or null when the chapter has none and its title is named instead.
 */
@Immutable
data class PageShare(
    val uri: String,
    val workTitle: String,
    val chapterTitle: String,
    val chapterNumber: String?,
    val pageNumbers: List<Int>,
)
