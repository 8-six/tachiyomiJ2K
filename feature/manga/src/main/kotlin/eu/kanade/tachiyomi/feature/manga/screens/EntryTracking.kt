package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Immutable

/** J2K's tracking button of the details header: how many trackers link the work, and the tap that opens the sheet. */
@Immutable
data class EntryTracking(
    val linkedCount: Int = 0,
    val onClick: () -> Unit = {},
)
