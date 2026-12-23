package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

@Immutable
data class DownloadSection(
    val kind: DownloadSectionKind,
    val sources: List<DownloadSourceGroup>,
) {
    val count: Int
        get() = sources.sumOf { source -> source.items.size }
}
