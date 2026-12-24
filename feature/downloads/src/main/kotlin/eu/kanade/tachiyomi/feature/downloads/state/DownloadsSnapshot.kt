package eu.kanade.tachiyomi.feature.downloads.state

import androidx.compose.runtime.Immutable

/** The queue in its download order and whether the user paused it. */
@Immutable
data class DownloadsSnapshot(
    val items: List<DownloadItem> = emptyList(),
    val isPaused: Boolean = false,
    /** Downloads are limited to Wi-Fi and there is none. */
    val isWaitingForWifi: Boolean = false,
)
