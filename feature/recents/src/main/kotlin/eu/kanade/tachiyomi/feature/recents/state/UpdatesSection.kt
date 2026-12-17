package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** The rows fetched on one day, under J2K's "Fetched today · 3 series" header. */
@Immutable
data class UpdatesSection(
    /** Start of the day, in epoch milliseconds of the user's zone. */
    val day: Long,
    val seriesCount: Int,
    val items: List<UpdatesItem>,
)
