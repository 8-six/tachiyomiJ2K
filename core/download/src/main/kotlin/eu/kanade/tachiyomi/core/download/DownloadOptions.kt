package eu.kanade.tachiyomi.core.download

data class DownloadOptions(
    val format: DownloadFormat = DownloadFormat.DIRECTORY,
    val minFreeBytes: Long = MIN_FREE_BYTES,
    val tallImageSplitter: TallImageSplitter? = null,
) {
    companion object {
        const val MIN_FREE_BYTES = 200L * 1024L * 1024L
    }
}
