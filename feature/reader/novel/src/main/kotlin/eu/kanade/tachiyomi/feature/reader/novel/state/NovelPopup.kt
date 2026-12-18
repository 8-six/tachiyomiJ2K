package eu.kanade.tachiyomi.feature.reader.novel.state

/** What a tap on the chapter's rich content opened over the reader. */
sealed interface NovelPopup {
    /** The text of the footnote a note link points to. */
    data class Footnote(
        val text: String,
    ) : NovelPopup

    /** A link out of the book, opened in the browser only after the reader confirms it. */
    data class ExternalLink(
        val url: String,
    ) : NovelPopup

    /** An illustration shown full screen. */
    data class Image(
        val source: String,
        val description: String?,
    ) : NovelPopup
}
