package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

/** The chapters of one source inside a section, in queue order. */
@Immutable
data class DownloadSourceGroup(
    val sourceId: Long,
    val name: String,
    val items: List<DownloadItem>,
) {
    /** What stopped every chapter of the group, said once for all of them; null when they differ. */
    val sharedError: String? = items.map(DownloadItem::error).distinct().singleOrNull()

    val isFolderMissing: Boolean = items.isNotEmpty() && items.all(DownloadItem::isFolderMissing)
}
