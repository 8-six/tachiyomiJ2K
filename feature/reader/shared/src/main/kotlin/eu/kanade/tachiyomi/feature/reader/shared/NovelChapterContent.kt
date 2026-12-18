package eu.kanade.tachiyomi.feature.reader.shared

/**
 * A novel chapter as its flat [text] and, when the loader has it, the [html] it was flattened from. Relative links
 * and images in [html] resolve against [baseUrl].
 */
data class NovelChapterContent(
    val text: String,
    val html: String? = null,
    val baseUrl: String? = null,
)
