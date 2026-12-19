package eu.kanade.tachiyomi.feature.manga.state

/**
 * The chapter J2K's start or continue reading button opens. [number] is the formatted chapter number, or null when
 * the source gives none; [isResume] means reading stopped partway into it, and [isFirst] that no chapter of the
 * work has been read or started yet, when J2K's button says "Start reading".
 */
data class EntryReadingTarget(
    val chapterPath: String,
    val number: String?,
    val isResume: Boolean,
    val isFirst: Boolean = false,
    /** Every chapter is read, so the button starts the work over; how it does is J2K's `auto_reread`. */
    val reread: EntryReread = EntryReread.NONE,
)
