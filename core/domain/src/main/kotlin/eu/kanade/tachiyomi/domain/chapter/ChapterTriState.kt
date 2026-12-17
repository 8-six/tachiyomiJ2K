package eu.kanade.tachiyomi.domain.chapter

/**
 * One of J2K's three-way chapter filter checkboxes. For the read filter [INCLUDE] keeps unread chapters, as J2K's
 * "Unread" box does; for the others it keeps downloaded or bookmarked ones.
 */
enum class ChapterTriState {
    ANY,
    INCLUDE,
    EXCLUDE,
}
