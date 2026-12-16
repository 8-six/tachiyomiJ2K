package eu.kanade.tachiyomi.core.download

sealed interface DownloadQueueDecodeResult {
    data class Decoded(
        val tasks: List<DownloadTask>,
        val isPaused: Boolean,
    ) : DownloadQueueDecodeResult

    data class Corrupt(
        val reason: String,
    ) : DownloadQueueDecodeResult
}
