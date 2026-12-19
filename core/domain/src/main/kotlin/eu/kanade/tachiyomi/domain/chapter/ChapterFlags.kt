package eu.kanade.tachiyomi.domain.chapter

/**
 * J2K's per-work `chapter_flags` (Manga.CHAPTER_*), with the same bit values so backups and restored libraries keep
 * their settings. A work follows the global defaults until the user sorts or filters it; the two local bits say
 * which half it overrides, and a choice equal to the defaults goes back to following them.
 */
object ChapterFlags {
    private const val SORT_ASC = 0x1
    private const val SORT_MASK = 0x1
    private const val SORT_LOCAL = 0x1000
    private const val FILTER_LOCAL = 0x2000
    private const val SORTING_MASK = 0x300
    private const val DISPLAY_NUMBER = 0x100000

    fun isLocalSort(flags: Int): Boolean = flags and SORT_LOCAL != 0

    fun isLocalFilter(flags: Int): Boolean = flags and FILTER_LOCAL != 0

    /** What the list shows for a work with [flags] while the global defaults are [defaults]. */
    fun settings(
        flags: Int,
        defaults: ChapterListSettings,
    ): ChapterListSettings {
        val stored = stored(flags)
        val sorted =
            if (isLocalSort(flags)) {
                defaults.copy(sort = stored.sort, isDescending = stored.isDescending)
            } else {
                defaults
            }

        return if (isLocalFilter(flags)) {
            sorted.copy(
                unread = stored.unread,
                downloaded = stored.downloaded,
                bookmarked = stored.bookmarked,
                isTitleHidden = stored.isTitleHidden,
            )
        } else {
            sorted
        }
    }

    fun withSort(
        flags: Int,
        sort: ChapterSortOrder,
        isDescending: Boolean,
        defaults: ChapterListSettings,
    ): Int {
        val order = if (isDescending) 0 else SORT_ASC
        val written = flags.with(value = sort.flag, mask = SORTING_MASK).with(value = order, mask = SORT_MASK)
        val isDefault = sort == defaults.sort && isDescending == defaults.isDescending

        return written.with(value = if (isDefault) 0 else SORT_LOCAL, mask = SORT_LOCAL)
    }

    fun withFilters(
        flags: Int,
        unread: ChapterTriState,
        downloaded: ChapterTriState,
        bookmarked: ChapterTriState,
        defaults: ChapterListSettings,
    ): Int {
        val current = settings(flags = flags, defaults = defaults)

        return withFilterHalf(
            flags = flags,
            filters = current.copy(unread = unread, downloaded = downloaded, bookmarked = bookmarked),
            defaults = defaults,
        )
    }

    fun withTitleHidden(
        flags: Int,
        isHidden: Boolean,
        defaults: ChapterListSettings,
    ): Int {
        val current = settings(flags = flags, defaults = defaults)

        return withFilterHalf(flags = flags, filters = current.copy(isTitleHidden = isHidden), defaults = defaults)
    }

    fun withGlobalSort(flags: Int): Int = flags and SORT_LOCAL.inv()

    fun withGlobalFilters(flags: Int): Int = flags and FILTER_LOCAL.inv()

    // J2K keeps the display mode with the filters, so it switches between local and global with them. A half that
    // turns local starts from what the list showed, so hiding titles does not also drop the global filters.
    private fun withFilterHalf(
        flags: Int,
        filters: ChapterListSettings,
        defaults: ChapterListSettings,
    ): Int {
        val read =
            flags.with(value = ChapterFilterFlags.unreadFlag(filters.unread), mask = ChapterFilterFlags.READ_MASK)
        val downloaded =
            read.with(
                value = ChapterFilterFlags.downloadedFlag(filters.downloaded),
                mask = ChapterFilterFlags.DOWNLOADED_MASK,
            )
        val bookmarked =
            downloaded.with(
                value = ChapterFilterFlags.bookmarkedFlag(filters.bookmarked),
                mask = ChapterFilterFlags.BOOKMARKED_MASK,
            )
        val written = bookmarked.with(value = if (filters.isTitleHidden) DISPLAY_NUMBER else 0, mask = DISPLAY_NUMBER)
        val isDefault =
            filters.unread == defaults.unread &&
                filters.downloaded == defaults.downloaded &&
                filters.bookmarked == defaults.bookmarked &&
                filters.isTitleHidden == defaults.isTitleHidden

        return written.with(value = if (isDefault) 0 else FILTER_LOCAL, mask = FILTER_LOCAL)
    }

    private fun stored(flags: Int): ChapterListSettings =
        ChapterListSettings(
            sort = ChapterSortOrder.fromFlag(flags and SORTING_MASK),
            isDescending = flags and SORT_MASK == 0,
            unread = ChapterFilterFlags.unread(flags),
            downloaded = ChapterFilterFlags.downloaded(flags),
            bookmarked = ChapterFilterFlags.bookmarked(flags),
            isTitleHidden = flags and DISPLAY_NUMBER != 0,
        )
}

private fun Int.with(
    value: Int,
    mask: Int,
): Int = this and mask.inv() or (value and mask)
