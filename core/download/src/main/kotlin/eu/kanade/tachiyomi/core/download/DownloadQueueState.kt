package eu.kanade.tachiyomi.core.download

data class DownloadQueueState(
    val tasks: List<DownloadTask> = emptyList(),
    val isPaused: Boolean = false,
)
