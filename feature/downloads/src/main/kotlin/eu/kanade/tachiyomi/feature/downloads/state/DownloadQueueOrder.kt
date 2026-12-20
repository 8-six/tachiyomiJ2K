package eu.kanade.tachiyomi.feature.downloads.state

/** The new queue orders behind the move and reorder actions; the queue applies them with one reorder call. */
object DownloadQueueOrder {
    // J2K stores an unrecognized chapter number as -1, so it sorts before numbered chapters.
    private const val UNRECOGNIZED_CHAPTER_NUMBER = -1.0

    fun moveToTop(
        items: List<DownloadItem>,
        moved: Set<DownloadItemKey>,
    ): List<DownloadItemKey> {
        val (picked, rest) = items.map { item -> item.key }.partition { key -> key in moved }

        return picked + rest
    }

    fun moveToBottom(
        items: List<DownloadItem>,
        moved: Set<DownloadItemKey>,
    ): List<DownloadItemKey> {
        val (picked, rest) = items.map { item -> item.key }.partition { key -> key in moved }

        return rest + picked
    }

    /** A higher source order is an older chapter, so oldest first sorts it descending. */
    fun sortChapters(
        items: List<DownloadItem>,
        order: DownloadChapterOrder,
    ): List<DownloadItemKey> =
        items.groupBy { item -> item.key.group }.values.flatMap { chapters ->
            sorted(chapters = chapters, order = order).map { item -> item.key }
        }

    private fun sorted(
        chapters: List<DownloadItem>,
        order: DownloadChapterOrder,
    ): List<DownloadItem> =
        when (order) {
            DownloadChapterOrder.OLDEST_FIRST -> {
                chapters.sortedByDescending { item -> item.sourceOrder }
            }

            DownloadChapterOrder.NEWEST_FIRST -> {
                chapters.sortedBy { item -> item.sourceOrder }
            }

            DownloadChapterOrder.UPLOAD_DATE_OLDEST -> {
                chapters.sortedBy { item -> item.dateUpload }
            }

            DownloadChapterOrder.UPLOAD_DATE_NEWEST -> {
                chapters.sortedByDescending { item -> item.dateUpload }
            }

            DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING -> {
                chapters.sortedBy { item -> chapterNumber(item) }
            }

            DownloadChapterOrder.CHAPTER_NUMBER_DESCENDING -> {
                chapters.sortedByDescending { item -> chapterNumber(item) }
            }
        }

    private fun chapterNumber(item: DownloadItem): Double = item.chapterNumber ?: UNRECOGNIZED_CHAPTER_NUMBER
}
