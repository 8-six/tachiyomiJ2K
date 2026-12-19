package eu.kanade.tachiyomi.domain.chapter

/**
 * The filter bits of J2K's `chapter_flags`, which its global `default_chapter_filter_by_*` preferences store with the
 * same values.
 */
object ChapterFilterFlags {
    internal const val READ_MASK = 0x6
    internal const val DOWNLOADED_MASK = 0x18
    internal const val BOOKMARKED_MASK = 0x60
    private const val SHOW_UNREAD = 0x2
    private const val SHOW_READ = 0x4
    private const val SHOW_DOWNLOADED = 0x8
    private const val SHOW_NOT_DOWNLOADED = 0x10
    private const val SHOW_BOOKMARKED = 0x20
    private const val SHOW_NOT_BOOKMARKED = 0x40

    fun unreadFlag(state: ChapterTriState): Int = state.flag(include = SHOW_UNREAD, exclude = SHOW_READ)

    fun downloadedFlag(state: ChapterTriState): Int =
        state.flag(include = SHOW_DOWNLOADED, exclude = SHOW_NOT_DOWNLOADED)

    fun bookmarkedFlag(state: ChapterTriState): Int =
        state.flag(include = SHOW_BOOKMARKED, exclude = SHOW_NOT_BOOKMARKED)

    fun unread(flags: Int): ChapterTriState =
        triState(value = flags and READ_MASK, include = SHOW_UNREAD, exclude = SHOW_READ)

    fun downloaded(flags: Int): ChapterTriState =
        triState(value = flags and DOWNLOADED_MASK, include = SHOW_DOWNLOADED, exclude = SHOW_NOT_DOWNLOADED)

    fun bookmarked(flags: Int): ChapterTriState =
        triState(value = flags and BOOKMARKED_MASK, include = SHOW_BOOKMARKED, exclude = SHOW_NOT_BOOKMARKED)

    private fun ChapterTriState.flag(
        include: Int,
        exclude: Int,
    ): Int =
        when (this) {
            ChapterTriState.ANY -> 0
            ChapterTriState.INCLUDE -> include
            ChapterTriState.EXCLUDE -> exclude
        }

    // J2K compares the whole masked value, so a value with both bits set filters nothing.
    private fun triState(
        value: Int,
        include: Int,
        exclude: Int,
    ): ChapterTriState =
        when (value) {
            include -> ChapterTriState.INCLUDE
            exclude -> ChapterTriState.EXCLUDE
            else -> ChapterTriState.ANY
        }
}
