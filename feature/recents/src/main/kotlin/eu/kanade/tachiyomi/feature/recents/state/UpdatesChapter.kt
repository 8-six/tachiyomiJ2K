package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** A fetched chapter as an Updates row shows it. */
@Immutable
data class UpdatesChapter(
    val path: String,
    val title: String,
    val number: Double?,
    val scanlator: String?,
    val isRead: Boolean,
    val isBookmarked: Boolean,
    val dateFetch: Long,
    val dateUpload: Long,
)
