package eu.kanade.tachiyomi.domain.chapter

private const val SOURCE_FLAG = 0x0
private const val NUMBER_FLAG = 0x100
private const val UPLOAD_DATE_FLAG = 0x200

/** J2K's chapter sorting, with its `chapter_flags` bits (Manga.CHAPTER_SORTING_*). */
enum class ChapterSortOrder(
    val flag: Int,
) {
    SOURCE(SOURCE_FLAG),
    NUMBER(NUMBER_FLAG),
    UPLOAD_DATE(UPLOAD_DATE_FLAG),
    ;

    companion object {
        // J2K sorts an unknown value by source order.
        fun fromFlag(flag: Int): ChapterSortOrder = entries.find { order -> order.flag == flag } ?: SOURCE
    }
}
