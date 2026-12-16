package eu.kanade.tachiyomi.core.download

interface ChapterDownloadSource : RemoteFileLoader {
    fun resolve(target: DownloadTarget): ChapterContentSource?

    /**
     * Suspend counterpart used by [Downloader.download]. Sources that call suspend extension APIs override this and
     * [loadContent]; the default keeps the synchronous contract for sources that only implement [resolve] and [load].
     */
    suspend fun resolveContent(target: DownloadTarget): ChapterContentSource? = resolve(target)

    suspend fun loadContent(
        url: String,
        target: DownloadTarget,
    ): ByteArray = load(url)
}
