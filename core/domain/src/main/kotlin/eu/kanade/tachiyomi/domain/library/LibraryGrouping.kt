package eu.kanade.tachiyomi.domain.library

enum class LibraryGrouping {
    CATEGORY,
    TAG,
    SOURCE,
    STATUS,
    TRACKING_STATUS,
    AUTHOR,
    LANGUAGE,
    MEDIA_KIND,
    UNGROUPED,
    ;

    fun grouped(entries: List<LibraryEntry>): List<LibraryGroup> = LibraryGrouper.group(entries, this)
}
