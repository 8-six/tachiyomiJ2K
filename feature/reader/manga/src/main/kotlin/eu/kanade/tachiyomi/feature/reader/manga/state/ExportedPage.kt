package eu.kanade.tachiyomi.feature.reader.manga.state

/**
 * A page, or two pages joined side by side, leaving the reader. [first] is read first; [second], when set, is joined
 * to it on the side [isFirstOnLeft] says, over [background] (an ARGB colour) where the two heights differ.
 */
data class ExportedPage(
    val workTitle: String,
    val chapterTitle: String,
    val first: PageImage,
    val second: PageImage? = null,
    val isFirstOnLeft: Boolean = true,
    val background: Int = WHITE,
) {
    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
