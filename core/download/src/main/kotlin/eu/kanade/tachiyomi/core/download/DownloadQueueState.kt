package eu.kanade.tachiyomi.core.download

data class DownloadQueueState(
    val tasks: List<DownloadTask> = emptyList(),
    val isPaused: Boolean = false,
)

fun DownloadQueueState.hasPending(): Boolean =
    tasks.any { task -> task.status == DownloadStatus.QUEUED || task.status == DownloadStatus.DOWNLOADING }
