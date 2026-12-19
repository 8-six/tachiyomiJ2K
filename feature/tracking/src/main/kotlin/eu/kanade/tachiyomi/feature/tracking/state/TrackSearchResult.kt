package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

/** One search result, with what J2K's result row shows. */
@Immutable
data class TrackSearchResult(
    val title: String,
    val url: String,
    val coverUrl: String = "",
    val summary: String = "",
    val publishingStatus: String = "",
    val publishingType: String = "",
    val startDate: String = "",
)
