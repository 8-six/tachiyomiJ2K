package eu.kanade.tachiyomi.core.download

data class DownloadTarget(
    val work: DownloadWork,
    val chapter: DownloadChapter,
) {
    val key: DownloadKey
        get() = DownloadKey.from(this)
}
