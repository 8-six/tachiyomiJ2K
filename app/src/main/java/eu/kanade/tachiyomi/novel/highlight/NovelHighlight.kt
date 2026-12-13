package eu.kanade.tachiyomi.novel.highlight

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.R

// 8SIX -->

/**
 * A highlighted passage of a novel chapter, with an optional note. [start] and [end] are offsets into the chapter's
 * plain text (see NovelChapterContent); [text] is the passage as it was when saved.
 */
data class NovelHighlight(
    val id: Long? = null,
    val mangaId: Long,
    val chapterId: Long,
    val start: Int,
    val end: Int,
    val text: String,
    /** Index into [NovelHighlightColors]. */
    val color: Int = 0,
    val note: String? = null,
    val dateCreated: Long = System.currentTimeMillis(),
)

/** The highlight colors. A highlight stores the index, so the palette can change without touching saved data. */
enum class NovelHighlightColors(
    val argb: Int,
    @param:StringRes val nameRes: Int,
) {
    YELLOW(0xFFFFD54F.toInt(), R.string.novel_highlight_yellow),
    GREEN(0xFF81C784.toInt(), R.string.novel_highlight_green),
    BLUE(0xFF64B5F6.toInt(), R.string.novel_highlight_blue),
    PINK(0xFFF06292.toInt(), R.string.novel_highlight_pink),
    ;

    companion object {
        /** The color at [index], or the first one for an unknown index. */
        fun of(index: Int): NovelHighlightColors = entries.getOrElse(index) { YELLOW }
    }
}
// 8SIX <--
