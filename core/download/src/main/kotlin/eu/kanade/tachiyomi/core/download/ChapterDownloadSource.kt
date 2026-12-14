package eu.kanade.tachiyomi.core.download

interface ChapterDownloadSource : RemoteFileLoader {
    fun resolve(target: DownloadTarget): ChapterContentSource?
}
