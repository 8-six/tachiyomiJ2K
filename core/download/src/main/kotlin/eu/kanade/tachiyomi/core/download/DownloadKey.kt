package eu.kanade.tachiyomi.core.download

data class DownloadKey(
    val sourceId: Long,
    val workPath: String,
    val chapterPath: String,
) {
    companion object {
        fun from(target: DownloadTarget): DownloadKey =
            DownloadKey(
                sourceId = target.work.source.id,
                workPath = target.work.path,
                chapterPath = target.chapter.path,
            )
    }
}
