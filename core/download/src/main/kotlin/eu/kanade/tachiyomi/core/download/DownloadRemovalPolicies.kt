package eu.kanade.tachiyomi.core.download

fun <T> chapterToRemoveAfterRead(
    readingOrder: List<T>,
    currentIndex: Int,
    slots: Int,
): T? {
    if (slots < 0) return null

    return readingOrder.getOrNull(currentIndex - slots)
}

@Suppress("LongParameterList") // Mirrors the independent J2K removal preferences read by the caller.
fun shouldRemoveAfterReading(
    removeAfterReadSlots: Int,
    hasTarget: Boolean,
    workCategoryIds: Set<Long>,
    excludedCategoryIds: Set<Long>,
    isBookmarked: Boolean,
    removeBookmarkedChapters: Boolean,
): Boolean {
    val categories = workCategoryIds.ifEmpty { setOf(DEFAULT_CATEGORY_ID) }
    val isExcluded = categories.any { categoryId -> categoryId in excludedCategoryIds }

    return removeAfterReadSlots >= 0 &&
        hasTarget &&
        !isExcluded &&
        canRemoveDownloadedChapter(
            isBookmarked = isBookmarked,
            removeBookmarkedChapters = removeBookmarkedChapters,
        )
}

fun shouldRemoveAfterMarkedAsRead(
    isMarkedRead: Boolean,
    removeAfterMarkedAsRead: Boolean,
    isBookmarked: Boolean,
    removeBookmarkedChapters: Boolean,
): Boolean {
    if (!isMarkedRead || !removeAfterMarkedAsRead) return false

    return canRemoveDownloadedChapter(
        isBookmarked = isBookmarked,
        removeBookmarkedChapters = removeBookmarkedChapters,
    )
}

fun canRemoveDownloadedChapter(
    isBookmarked: Boolean,
    removeBookmarkedChapters: Boolean,
): Boolean = removeBookmarkedChapters || !isBookmarked

fun shouldRemoveWorkOnCleanup(
    isFavorite: Boolean,
    removeNonFavorites: Boolean,
): Boolean = removeNonFavorites && !isFavorite

fun shouldRemoveChapterOnCleanup(
    isRead: Boolean,
    removeRead: Boolean,
): Boolean = removeRead && isRead
