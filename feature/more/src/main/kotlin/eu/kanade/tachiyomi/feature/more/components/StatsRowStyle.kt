package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** The row's place in the list: rank, share of the totals and bar scale. */
@Immutable
internal data class StatsRowStyle(
    val index: Int,
    val totalCount: Int,
    val totalChaptersRead: Int,
    val largest: Long,
    val color: Color,
    val isByDuration: Boolean,
)
