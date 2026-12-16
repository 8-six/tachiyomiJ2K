package eu.kanade.tachiyomi.core.download

data class DownloadProgress(
    val downloadedFiles: Int = 0,
    val totalFiles: Int = 0,
) {
    init {
        require(downloadedFiles >= 0) { "downloadedFiles must be >= 0, was $downloadedFiles" }
        require(totalFiles >= 0) { "totalFiles must be >= 0, was $totalFiles" }
        require(downloadedFiles <= totalFiles) {
            "downloadedFiles must not exceed totalFiles: $downloadedFiles > $totalFiles"
        }
    }

    val fraction: Float
        get() = if (totalFiles == 0) 0f else downloadedFiles.toFloat() / totalFiles
}
