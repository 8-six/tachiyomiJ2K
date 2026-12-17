package eu.kanade.tachiyomi.feature.downloads.state

/** The new queue orders behind the move and reorder actions; the queue applies them with one reorder call. */
object DownloadQueueOrder {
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
            val sorted =
                when (order) {
                    DownloadChapterOrder.OLDEST_FIRST -> chapters.sortedByDescending { item -> item.sourceOrder }
                    DownloadChapterOrder.NEWEST_FIRST -> chapters.sortedBy { item -> item.sourceOrder }
                }

            sorted.map { item -> item.key }
        }
}
