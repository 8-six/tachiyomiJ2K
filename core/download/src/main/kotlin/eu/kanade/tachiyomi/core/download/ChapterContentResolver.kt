package eu.kanade.tachiyomi.core.download

fun interface ChapterContentResolver {
    fun resolve(target: DownloadTarget): ChapterContentSource?
}
