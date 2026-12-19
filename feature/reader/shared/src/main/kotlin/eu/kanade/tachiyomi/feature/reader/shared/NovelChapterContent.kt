package eu.kanade.tachiyomi.feature.reader.shared

/**
 * A novel chapter as its flat [text] and, when the loader has it, the [html] it was flattened from. Relative links
 * and images in [html] resolve against [baseUrl]. [localImages] maps an image source exactly as [html] writes it to
 * the local file URI of a copy, for images of a downloaded chapter or an EPUB, so they show offline.
 */
data class NovelChapterContent(
    val text: String,
    val html: String? = null,
    val baseUrl: String? = null,
    val localImages: Map<String, String> = emptyMap(),
)
