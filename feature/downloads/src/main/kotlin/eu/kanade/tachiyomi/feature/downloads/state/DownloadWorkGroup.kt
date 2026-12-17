package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

/** The chapters of one work inside a section, in queue order. */
@Immutable
data class DownloadWorkGroup(
    val key: DownloadGroupKey,
    val title: String,
    val sourceName: String,
    val items: List<DownloadItem>,
)
