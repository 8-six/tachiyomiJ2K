package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.runtime.Immutable

/**
 * A chapter in the reader's list. A null [title] is a chapter with no usable name, which the list numbers. [heading]
 * is the name the chapter opens with, when that says more than its title.
 */
@Immutable
data class ReaderChapterItem(
    val path: String,
    val title: String?,
    val heading: String? = null,
    val scanlator: String? = null,
    val dateUpload: Long = 0,
    val isRead: Boolean = false,
    val isBookmarked: Boolean = false,
    val bookmarkColor: Int = 0,
)
