package eu.kanade.tachiyomi.core.download

fun shouldDownloadNewChapters(
    isFavorite: Boolean,
    downloadNewChapters: Boolean,
    includedCategoryIds: Set<Long>,
    excludedCategoryIds: Set<Long>,
    workCategoryIds: Set<Long>,
): Boolean {
    val categories = workCategoryIds.ifEmpty { setOf(DEFAULT_CATEGORY_ID) }
    val isExcluded = categories.any { categoryId -> categoryId in excludedCategoryIds }
    val isIncluded =
        includedCategoryIds.isEmpty() || categories.any { categoryId -> categoryId in includedCategoryIds }

    return isFavorite && downloadNewChapters && !isExcluded && isIncluded
}

fun <T> chaptersToDownloadWhileReading(
    isFavorite: Boolean,
    chaptersAhead: Int,
    isCurrentChapterDownloaded: Boolean,
    isNextChapterDownloaded: Boolean,
    upcomingUnreadChapters: List<T>,
): List<T> {
    val isEnabled = isFavorite && chaptersAhead > 0
    val isReady = isCurrentChapterDownloaded && isNextChapterDownloaded

    return if (isEnabled && isReady) upcomingUnreadChapters.take(chaptersAhead - 1) else emptyList()
}
