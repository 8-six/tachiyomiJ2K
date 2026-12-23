package eu.kanade.tachiyomi.feature.downloads.screens

import androidx.compose.runtime.Immutable

/** A row that can be dragged: its lazy [key] among the keys of the [siblings] it may trade places with. */
@Immutable
internal data class DownloadReorderRow(
    val key: String,
    val siblings: List<String>,
)
