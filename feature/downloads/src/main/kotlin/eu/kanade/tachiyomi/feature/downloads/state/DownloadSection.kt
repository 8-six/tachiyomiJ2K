package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

@Immutable
data class DownloadSection(
    val kind: DownloadSectionKind,
    val groups: List<DownloadWorkGroup>,
) {
    val count: Int
        get() = groups.sumOf { group -> group.items.size }
}
