package eu.kanade.tachiyomi.feature.manga.state

/** J2K's `auto_reread` as the read button meets it once the whole work is read. */
enum class EntryReread {
    NONE,

    /** The button asks whether to mark the chapters unread. */
    ASK,

    /** The button marks the chapters unread and opens the first one. */
    RESET,
}
