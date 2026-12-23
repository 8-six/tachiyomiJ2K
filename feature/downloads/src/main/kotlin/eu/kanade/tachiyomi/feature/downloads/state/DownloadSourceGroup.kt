package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

/** The chapters of one source inside a section, in queue order. */
@Immutable
data class DownloadSourceGroup(
    val sourceId: Long,
    val name: String,
    val items: List<DownloadItem>,
)
