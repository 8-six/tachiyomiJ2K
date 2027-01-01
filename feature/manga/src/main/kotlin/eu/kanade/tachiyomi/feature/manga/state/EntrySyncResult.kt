package eu.kanade.tachiyomi.feature.manga.state

enum class EntrySyncResult {
    SYNCED,

    /** The other details are as the trackers say, but none of the covers they offer could be loaded. */
    SYNCED_WITHOUT_COVER,
    UNCHANGED,
    NO_SOURCES,
    FAILED,
}
