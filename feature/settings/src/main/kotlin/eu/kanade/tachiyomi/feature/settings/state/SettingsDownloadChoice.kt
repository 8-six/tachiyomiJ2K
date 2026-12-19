package eu.kanade.tachiyomi.feature.settings.state

// J2K's choices of how many unread chapters to download ahead; 0 never.
private val DOWNLOAD_AHEAD_COUNTS = listOf(0, 2, 3, 5, 10)

// J2K's slider ranges, which the downloader also enforces.
private val SOURCE_COUNTS = (1..10).toList()
private val PAGE_COUNTS = (1..15).toList()
private const val DEFAULT_CONCURRENCY = 5

/** The number rows of Settings > Downloads, with the values J2K stores, in its order, and J2K's default. */
enum class SettingsDownloadChoice(
    val item: SettingsItem,
    val values: List<Int>,
    val default: Int,
) {
    /** A slider: how many sources download at the same time. */
    CONCURRENT_SOURCES(
        SettingsDownloadItems.concurrentSources,
        values = SOURCE_COUNTS,
        default = DEFAULT_CONCURRENCY,
    ),

    /** A slider: how many pages of one chapter download at the same time. */
    CONCURRENT_PAGES(SettingsDownloadItems.concurrentPages, values = PAGE_COUNTS, default = DEFAULT_CONCURRENCY),

    /** -1 never, 0 the last read chapter, up to 4 the fifth to last. */
    REMOVE_AFTER_READ(SettingsDownloadItems.removeAfterRead, values = (-1..4).toList(), default = -1),

    /** How many unread chapters past the current one to download; 0 never. */
    DOWNLOAD_AHEAD(SettingsDownloadItems.downloadAhead, values = DOWNLOAD_AHEAD_COUNTS, default = 0),

    /** 0 delete in global updates and ask on the chapters page, 1 always keep, 2 always delete. */
    DELETE_REMOVED(SettingsDownloadItems.deleteRemoved, values = (0..2).toList(), default = 0),
}
