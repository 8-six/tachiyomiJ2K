package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** A chapter of a [RecentsItem]. */
@Immutable
data class RecentsItemChapter(
    val path: String,
    val title: String,
    val number: Double?,
    val scanlator: String?,
    val isRead: Boolean,
)
